package com.beeeam.runpot.tracking

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.beeeam.domain.model.LocationNoiseFilter
import com.beeeam.domain.model.LocationPoint
import com.beeeam.domain.model.RunningGoal
import com.beeeam.domain.model.RunningSession
import com.beeeam.domain.model.TrackingState
import com.beeeam.domain.repository.LocationRepository
import com.beeeam.domain.repository.RunningRepository
import com.beeeam.domain.repository.RunningTracker
import com.beeeam.domain.repository.SettingsRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * 위치를 받아 러닝 경로를 기록하는 [RunningTracker] 구현체.
 *
 * 앱 전체에서 하나만 있어서([SingleIn]) 화면과 위치 추적 Service 가 같은 기록 상태를 본다.
 * 기록을 시작하면 [LocationTrackingService] 를 띄워, 화면이 꺼져도 위치를 계속 받게 한다.
 * 기록은 화면과 상관없이 [RunningRepository] 에 자동으로 저장한다. 시작할 때 만들고, 기록하는 동안 1분마다와 일시정지할 때,
 * 마칠 때 갱신해서 앱이 강제 종료돼도 마지막 저장까지는 남게 한다.
 * 강제 종료로 끝나지 않고 남은 기록은 다음에 만들어질 때 일시정지 상태로 되살려, 사용자가 재개하거나 종료할 수 있게 한다.
 * 시작할 때 받은 목표([RunningGoal])에 닿으면 스스로 기록을 마친다. 화면이 꺼져 있어도 위치와 시간 갱신은 여기서 하므로 그대로 동작한다.
 * 기록 규칙(노이즈 필터, 구간, 시간 계산, 목표)은 `docs/running-record-logic.md` 를 따른다.
 *
 * @param context 그래프에서 주입되는 Application Context. 권한 확인과 Service 시작에 쓴다.
 * @param runningRepository 기록을 저장하는 저장소.
 * @param settingsRepository 되살린 기록의 목표를 읽는다. 기록 중에는 목표를 바꿀 수 없어서, 저장된 목표가 그 기록의 목표다.
 * @param timeSource 운동 시간을 재는 시계. 기기 시간이 바뀌어도 영향을 받지 않는 단조 시계를 쓴다.
 * @param clock 시작·종료 시각(기록에 남길 실제 시각)을 얻는 시계.
 */
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
@Inject
class RunningTrackerImpl(
    private val context: Context,
    private val locationRepository: LocationRepository,
    private val runningRepository: RunningRepository,
    private val settingsRepository: SettingsRepository,
    private val timeSource: TimeSource = TimeSource.Monotonic,
    private val clock: Clock = Clock.System,
) : RunningTracker {

    // 위치 수신, 1초 시간 갱신, 시작·일시정지 등의 조작이 동시에 일어나도 상태가 꼬이지 않도록
    // 모든 상태 변경을 한 스레드에서 순서대로 처리한다.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1))

    private val _state = MutableStateFlow<TrackingState>(TrackingState.Idle)
    override val state: StateFlow<TrackingState> = _state.asStateFlow()

    private val noiseFilter = LocationNoiseFilter()

    // 노이즈 필터 기준값을 야외 기록으로 조정할 수 있도록, 디버그 빌드에서만 받은 위치를 모두 로그로 남긴다.
    // 버린 위치는 저장하지 않으므로 로그가 아니면 왜 기록이 비었는지 알 수 없다.
    private val logLocations = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    /** 기록 중에만 돌아가는 작업. 위치 수집과 1초 시간 갱신을 함께 담는다. */
    private var recordingJob: Job? = null

    private var startedMark: TimeMark? = null
    private var pausedMark: TimeMark? = null
    private var pausedTotal = Duration.ZERO

    /** 목표에 닿아 종료를 요청했는지. 종료가 처리되기 전에 시간이 또 갱신돼도 한 번만 요청한다. */
    private var goalStopRequested = false

    // 저장하는 동안(일시 중단) 다른 작업이 실행될 수 있으므로, 저장은 하나씩 순서대로 한다.
    // 그래야 기록을 만드는 중에 일시정지가 격쳐도 같은 기록을 두 번 만들지 않는다.
    private val saveMutex = Mutex()

    // 끝나지 않은 기록을 되살리는 작업. DB 를 읽는 동안 새 기록이 시작되면 두 기록이 섞이므로,
    // start() 는 이 작업이 끝난 뒤에 실행한다.
    private val restoreJob = scope.launch { restoreUnfinished() }

    override fun start(goal: RunningGoal) {
        scope.launch {
            restoreJob.join()
            val current = _state.value
            if (current is TrackingState.Running || current is TrackingState.Paused) return@launch
            // Android 14 부터 위치 권한 없이 위치 타입 포그라운드 Service 를 시작하면 앱이 종료된다.
            // 권한 확인과 요청은 화면의 책임이므로, 여기서는 권한이 없으면 시작하지 않는다.
            if (!hasLocationPermission()) return@launch

            startedMark = timeSource.markNow()
            pausedMark = null
            pausedTotal = Duration.ZERO
            goalStopRequested = false
            noiseFilter.reset()
            _state.value = TrackingState.Running(
                RunningSession(
                    // 아직 저장하지 않은 기록이라 id 가 없다. 아래에서 처음 저장할 때 저장소가 정한다.
                    id = 0,
                    startedAt = clock.now(),
                    endedAt = null,
                    segments = listOf(emptyList()),
                    duration = Duration.ZERO,
                    pausedDuration = Duration.ZERO,
                ),
                goal,
            )
            startRecording()
            // 화면이 꺼지거나 앱이 백그라운드로 가도 위치를 계속 받도록 포그라운드 Service 를 띄운다.
            // Service 는 기록이 끝나면(Finished) 스스로 종료한다.
            ContextCompat.startForegroundService(context, Intent(context, LocationTrackingService::class.java))
            saveProgress()
        }
    }

    override fun pause() {
        scope.launch {
            val current = _state.value as? TrackingState.Running ?: return@launch
            // 위치 수집을 멈추면 위치 요청도 해제되어 일시정지 중에는 GPS 를 쓰지 않는다.
            stopRecording()
            pausedMark = timeSource.markNow()
            _state.value = TrackingState.Paused(current.session.withCurrentTimes(), current.goal)
            // 일시정지한 채 오래 두다 앱이 종료되는 경우가 많으므로 바로 저장한다.
            saveProgress()
        }
    }

    override fun resume() {
        scope.launch {
            val current = _state.value as? TrackingState.Paused ?: return@launch
            // 되살린 기록은 Service 가 없으므로 재개할 때 띄운다. 권한이 없으면 Service 를 띄울 수 없으므로 재개하지 않는다.
            if (!hasLocationPermission()) return@launch
            pausedMark?.let { pausedTotal += it.elapsedNow() }
            pausedMark = null
            // 재개하면 새 구간을 시작한다. 필터도 초기화해서 재개 후 첫 지점을 일시정지 전 지점과 비교하지 않게 한다.
            noiseFilter.reset()
            val session = current.session
            // 마지막 구간에 지점이 없으면 그 구간을 이어 쓴다. 빈 구간이 중간에 남으면 저장된 구간 번호에 빈칸이 생겨,
            // 저장소가 새 지점을 구간 번호로 가려낼 수 없기 때문이다.
            val segments = if (session.segments.lastOrNull()?.isEmpty() == true) session.segments else session.segments + listOf(emptyList())
            _state.value = TrackingState.Running(session.copy(segments = segments).withCurrentTimes(), current.goal)
            startRecording()
            // 이미 떠 있으면 다시 시작 요청만 받고 상태 관찰은 한 번만 한다.
            ContextCompat.startForegroundService(context, Intent(context, LocationTrackingService::class.java))
        }
    }

    override fun stop() {
        scope.launch {
            val current = _state.value
            val (session, goal) = when (current) {
                is TrackingState.Running -> current.session to current.goal
                is TrackingState.Paused -> current.session to current.goal
                TrackingState.Idle, is TrackingState.Finished -> return@launch
            }
            stopRecording()
            // 일시정지 중에 마쳤다면 그 일시정지 시간까지 반영한 뒤 시계를 정리한다.
            val ended = session.withCurrentTimes().copy(endedAt = clock.now())
            startedMark = null
            pausedMark = null
            pausedTotal = Duration.ZERO
            // Service 는 Finished 가 되면 종료되므로, 백그라운드에서 프로세스가 먼저 종료되지 않도록 저장을 마친 뒤 상태를 바꾼다.
            val saved = saveFinished(ended)
            _state.value = TrackingState.Finished(
                // 지점이 하나도 없는 구간(재개 직후 바로 종료 등)은 경로에 의미가 없으므로 뻔다.
                saved.copy(segments = saved.segments.filter { it.isNotEmpty() }),
                goal,
            )
        }
    }

    override fun reset() {
        scope.launch {
            // 시계와 수집 작업은 stop() 에서 이미 정리했으므로 상태만 되돌린다.
            if (_state.value is TrackingState.Finished) _state.value = TrackingState.Idle
        }
    }

    /**
     * 진행 중인 기록을 지금 상태로 저장한다. 처음이면 새로 만들고, 이후에는 같은 기록을 갱신한다.
     *
     * 저장에 실패해도 기록은 계속해야 하므로 예외를 남기기만 한다. 다음 저장 때 다시 시도된다.
     */
    private suspend fun saveProgress() = saveMutex.withLock {
        // 잠금을 기다리는 동안 상태가 바뀔 수 있으므로(앞선 저장이 정한 id 등) 여기서 다시 읽는다.
        val session = currentSession()?.withCurrentTimes() ?: return@withLock
        try {
            if (session.id == 0L) {
                setSessionId(runningRepository.create(session))
            } else {
                runningRepository.update(session)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save the running record in progress", e)
        }
    }

    /**
     * 마친 기록을 저장하고, 저장소가 정한 id 를 넣어 돌려준다.
     *
     * 지점이 하나도 없는 기록(시작하자마자 종료, GPS 를 한 번도 못 잡음)은 남길 것이 없으므로 지운다.
     * 저장에 실패해도 기록 종료는 진행해야 하므로, 예외를 남기고 기록을 그대로 돌려준다.
     */
    private suspend fun saveFinished(ended: RunningSession): RunningSession = saveMutex.withLock {
        // 기록을 만드는 중에 종료했다면 [ended] 에는 아직 id 가 없으므로, 잠금을 얻은 뒤 상태에서 다시 읽는다.
        val session = ended.copy(id = currentSession()?.id ?: ended.id)
        try {
            when {
                session.segments.all { it.isEmpty() } -> {
                    if (session.id != 0L) runningRepository.delete(session.id)
                    session.copy(id = 0)
                }
                session.id == 0L -> session.copy(id = runningRepository.create(session))
                else -> session.also { runningRepository.update(it) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save the running record", e)
            session
        }
    }

    /**
     * 앱이 강제 종료돼 끝나지 않고 남은 기록을 일시정지 상태로 되살린다.
     *
     * 앱이 꺼져 있던 시간은 운동하지 않은 시간이므로 일시정지 시간으로 친다. 운동 시간은 마지막으로 저장한 값이다.
     * 단조 시계는 프로세스가 끝나면 사라지므로, 시작 시각과 지금 시각(실제 시각)으로 일시정지 시간을 구해 시계를 다시 맞춘다.
     */
    private suspend fun restoreUnfinished() {
        val session = try {
            runningRepository.unfinishedSession()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read the unfinished running record", e)
            null
        } ?: return
        if (_state.value != TrackingState.Idle) return
        val goal = try {
            settingsRepository.runningGoal.first().goal
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read the running goal", e)
            RunningGoal.None
        }

        val paused = ((clock.now() - session.startedAt) - session.duration).coerceAtLeast(session.pausedDuration)
        val now = timeSource.markNow()
        // 시작 후 흐른 시간(운동 + 일시정지)이 지금에 맞도록 시작 시점을 되돌리고, 지금부터 일시정지 중으로 둔다.
        startedMark = now - (session.duration + paused)
        pausedTotal = paused
        pausedMark = now
        goalStopRequested = false
        _state.value = TrackingState.Paused(session.withCurrentTimes(), goal)
    }

    /** 기록 중이거나 일시정지한 기록. 없으면 null. */
    private fun currentSession(): RunningSession? = when (val current = _state.value) {
        is TrackingState.Running -> current.session
        is TrackingState.Paused -> current.session
        TrackingState.Idle, is TrackingState.Finished -> null
    }

    /** 저장소가 정한 id 를 지금 기록에 넣는다. */
    private fun setSessionId(id: Long) {
        _state.value = when (val current = _state.value) {
            is TrackingState.Running -> current.copy(session = current.session.copy(id = id))
            is TrackingState.Paused -> current.copy(session = current.session.copy(id = id))
            TrackingState.Idle, is TrackingState.Finished -> return
        }
    }

    private fun startRecording() {
        recordingJob = scope.launch {
            launch {
                locationRepository.locationUpdates(LOCATION_INTERVAL, MIN_LOCATION_INTERVAL).collect { point ->
                    val accepted = noiseFilter.accept(point)
                    if (logLocations) {
                        Log.d(LOCATION_TAG, "time=${point.timestamp} accuracy=${point.accuracy} accepted=$accepted")
                    }
                    if (accepted) addToCurrentSegment(point)
                }
            }
            // 앱이 강제 종료돼도 잃는 기록이 1분을 넘지 않도록 주기적으로 저장한다.
            launch {
                while (isActive) {
                    delay(SAVE_INTERVAL)
                    saveProgress()
                }
            }
            // 위치가 들어오지 않는 동안에도 화면의 운동 시간이 흐르도록 주기적으로 갱신한다.
            while (isActive) {
                delay(TIME_UPDATE_INTERVAL)
                updateRunning { it }
            }
        }
    }

    private fun hasLocationPermission(): Boolean =
        listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION).any {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }

    private fun stopRecording() {
        recordingJob?.cancel()
        recordingJob = null
    }

    private fun addToCurrentSegment(point: LocationPoint) {
        updateRunning { session ->
            session.copy(segments = session.segments.dropLast(1) + listOf(session.segments.last() + point))
        }
    }

    /**
     * 기록 중일 때만 [change] 를 적용하고, 운동 시간도 지금 기준으로 맞춘다.
     *
     * 목표에 닿았으면 기록을 마친다. 닿은 상태를 먼저 내보내므로, 화면과 알림은 목표에 닿은 값을 본 뒤 마친 상태를 받는다.
     */
    private inline fun updateRunning(change: (RunningSession) -> RunningSession) {
        val current = _state.value as? TrackingState.Running ?: return
        val session = change(current.session).withCurrentTimes()
        _state.value = current.copy(session = session)
        if (!goalStopRequested && current.goal.isReached(session)) {
            goalStopRequested = true
            stop()
        }
    }

    /**
     * 지금 기준의 운동 시간과 일시정지 시간을 반영한다.
     *
     * 운동 시간 = 시작 후 흐른 시간 - 일시정지 시간. 일시정지 중이면 진행 중인 일시정지 시간도 포함해서 뺀다.
     */
    private fun RunningSession.withCurrentTimes(): RunningSession {
        val started = startedMark ?: return this
        val paused = pausedTotal + (pausedMark?.elapsedNow() ?: Duration.ZERO)
        return copy(
            duration = (started.elapsedNow() - paused).coerceAtLeast(Duration.ZERO),
            pausedDuration = paused,
        )
    }

    private companion object {
        const val TAG = "RunningTracker"
        const val LOCATION_TAG = "RunningTrackerLocation"

        /** 위치를 받고 싶은 간격. 경로가 충분히 매끄러우면서 배터리를 덜 쓰도록 2초로 시작한다. */
        val LOCATION_INTERVAL = 2.seconds

        /** 다른 앱의 요청 등으로 위치가 더 자주 들어와도 이보다 빠르게는 받지 않는다. */
        val MIN_LOCATION_INTERVAL = 1.seconds

        /** 기록 중 운동 시간을 갱신하는 간격. */
        val TIME_UPDATE_INTERVAL = 1.seconds

        /** 기록 중 저장 간격. 강제 종료돼도 잃는 기록을 이 시간 안으로 줄인다. */
        val SAVE_INTERVAL = 1.minutes
    }
}
