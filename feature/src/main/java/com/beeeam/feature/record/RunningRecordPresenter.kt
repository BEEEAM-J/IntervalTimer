package com.beeeam.feature.record

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.beeeam.domain.model.RunningGoalSetting
import com.beeeam.domain.repository.LocationRepository
import com.beeeam.domain.repository.RunningTracker
import com.beeeam.domain.repository.SettingsRepository
import com.beeeam.feature.record.RunningRecordScreen.Event
import com.beeeam.feature.record.RunningRecordScreen.State
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.retained.collectAsRetainedState
import com.slack.circuit.retained.rememberRetained
import com.slack.circuit.runtime.presenter.Presenter
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

@CircuitInject(RunningRecordScreen::class, AppScope::class)
@Inject
class RunningRecordPresenter(
    private val locationRepository: LocationRepository,
    private val runningTracker: RunningTracker,
    private val settingsRepository: SettingsRepository,
) : Presenter<State> {

    @Composable
    override fun present(): State {
        // 탭을 이동했다 돌아와도 권한 확인 결과와 마지막 위치를 유지한다.
        var permission by rememberRetained { mutableStateOf(LocationPermission.UNKNOWN) }
        var location by rememberRetained { mutableStateOf<CurrentLocation>(CurrentLocation.Idle) }
        var isVisible by remember { mutableStateOf(false) }
        // 화면을 벗어나면 진행 중인 위치 조회도 함께 취소된다.
        val scope = rememberCoroutineScope()
        // 기록은 RunningTracker 가 화면과 상관없이 이어가고, 화면은 그 상태를 보기만 한다.
        val tracking by runningTracker.state.collectAsState()
        // 시작 전에 마지막으로 고른 목표. 탭을 이동했다 돌아와도 저장된 값을 다시 읽는 동안 기본값이 비치지 않게 유지한다.
        val goal by settingsRepository.runningGoal.collectAsRetainedState(initial = RunningGoalSetting())

        // 목표 변경은 저장된 값을 읽어 바꾸는 과정이 한 번에 처리되므로, 길게 눌러 빠르게 바꿔도 단계를 건너뛰지 않는다.
        fun updateGoal(transform: (RunningGoalSetting) -> RunningGoalSetting) {
            scope.launch { settingsRepository.updateRunningGoal(transform) }
        }

        // 지도의 현재 위치 표시용. 앱이 백그라운드에 있을 때는 배터리를 쓰지 않도록 멈춘다. (러닝 기록은 RunningTracker 가 따로 받는다)
        LaunchedEffect(isVisible, permission) {
            if (!isVisible || permission != LocationPermission.GRANTED) return@LaunchedEffect
            locationRepository.locationUpdates(LOCATION_INTERVAL, MIN_LOCATION_INTERVAL).collect {
                location = CurrentLocation.Found(it.point)
            }
        }

        fun refreshLocation() {
            if (location == CurrentLocation.Loading) return
            location = CurrentLocation.Loading
            scope.launch {
                try {
                    val point = locationRepository.getCurrentLocation()
                    // 조회하는 동안 위의 갱신으로 위치를 먼저 찾았다면 그 위치가 더 새것이므로 그대로 둔다.
                    if (location == CurrentLocation.Loading) {
                        location = point?.let { CurrentLocation.Found(it) } ?: CurrentLocation.Unavailable
                    }
                } catch (e: CancellationException) {
                    // 조회 중에 화면을 벗어나면 다시 들어왔을 때 처음부터 조회하도록 되돌린다.
                    if (location == CurrentLocation.Loading) location = CurrentLocation.Idle
                    throw e
                }
            }
        }

        return State(
            permission = permission,
            location = location,
            tracking = tracking,
            goal = goal,
        ) { event ->
            when (event) {
                is Event.PermissionUpdated -> {
                    permission = event.permission
                    when {
                        event.permission != LocationPermission.GRANTED -> location = CurrentLocation.Idle
                        // Ui 는 화면에 들어올 때마다 권한을 다시 알려주므로, 이미 찾은 위치가 있으면 다시 조회하지 않는다.
                        location !is CurrentLocation.Found -> refreshLocation()
                    }
                }
                is Event.VisibilityChanged -> isVisible = event.isVisible
                Event.RefreshLocation -> {
                    if (permission == LocationPermission.GRANTED) refreshLocation()
                }
                is Event.SelectGoalType -> updateGoal { it.copy(type = event.type) }
                Event.IncreaseGoal -> updateGoal { it.increased() }
                Event.DecreaseGoal -> updateGoal { it.decreased() }
                is Event.SelectGoalDistance -> updateGoal { it.withDistance(event.meters) }
                is Event.SelectGoalDuration -> updateGoal { it.withDuration(event.duration) }
                // 화면에 보이는 값은 저장이 반영되기 전일 수 있으므로, 시작할 때 저장된 목표를 다시 읽는다.
                Event.StartTracking -> scope.launch { runningTracker.start(settingsRepository.runningGoal.first().goal) }
                Event.PauseTracking -> runningTracker.pause()
                Event.ResumeTracking -> runningTracker.resume()
                Event.StopTracking -> runningTracker.stop()
                Event.ConfirmFinished -> runningTracker.reset()
            }
        }
    }

    private companion object {
        val LOCATION_INTERVAL = 2.seconds
        val MIN_LOCATION_INTERVAL = 1.seconds
    }
}
