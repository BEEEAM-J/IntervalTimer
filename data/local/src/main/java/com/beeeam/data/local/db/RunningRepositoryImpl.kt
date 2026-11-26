package com.beeeam.data.local.db

import com.beeeam.domain.model.GeoPoint
import com.beeeam.domain.model.LocationPoint
import com.beeeam.domain.model.RunningSession
import com.beeeam.domain.model.RunningSummary
import com.beeeam.domain.repository.RunningRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/**
 * Room 에 러닝 기록을 저장하는 [RunningRepository] 구현체.
 *
 * 도메인의 구간 목록은 지점마다 구간 번호와 순서를 붙여 펼쳐서 저장하고, 읽을 때 다시 구간 목록으로 묶는다.
 * 갱신할 때는 DB 에 마지막으로 저장된 (구간 번호, 순서) 뒤의 지점만 추가해, 기록이 길어져도 한 번에 쓰는 양이 늘지 않게 한다.
 */
@ContributesBinding(AppScope::class)
@Inject
class RunningRepositoryImpl(
    private val dao: RunningSessionDao,
) : RunningRepository {

    override suspend fun create(session: RunningSession): Long =
        dao.insert(session.toEntity()) { sessionId -> session.segments.toEntities(sessionId) }

    override suspend fun update(session: RunningSession) {
        require(session.id != 0L) { "Only a created session can be updated" }
        dao.update(session.toEntity()) { lastSaved ->
            session.segments.toEntities(session.id).filter { point ->
                lastSaved == null ||
                    point.segmentIndex > lastSaved.segmentIndex ||
                    (point.segmentIndex == lastSaved.segmentIndex && point.pointIndex > lastSaved.pointIndex)
            }
        }
    }

    override fun summaries(): Flow<List<RunningSummary>> =
        dao.finishedSessions().map { list -> list.map { it.toSummary() } }

    override suspend fun session(id: Long): RunningSession? = dao.sessionWithPoints(id)?.toDomain()

    override suspend fun unfinishedSession(): RunningSession? = dao.unfinishedSessionWithPoints()?.toDomain()

    override suspend fun delete(id: Long) = dao.delete(id)

    /** 거리는 목록에서 경로를 읽지 않도록 저장할 때 계산한 값을 함께 둔다. */
    private fun RunningSession.toEntity() = RunningSessionEntity(
        id = id,
        startedAtEpochMillis = startedAt.toEpochMilliseconds(),
        endedAtEpochMillis = endedAt?.toEpochMilliseconds(),
        durationMillis = duration.inWholeMilliseconds,
        pausedDurationMillis = pausedDuration.inWholeMilliseconds,
        distanceMeters = distanceMeters,
    )

    private fun List<List<LocationPoint>>.toEntities(sessionId: Long): List<LocationPointEntity> =
        flatMapIndexed { segmentIndex, segment ->
            segment.mapIndexed { pointIndex, point ->
                LocationPointEntity(
                    sessionId = sessionId,
                    segmentIndex = segmentIndex,
                    pointIndex = pointIndex,
                    latitude = point.point.latitude,
                    longitude = point.point.longitude,
                    timestampEpochMillis = point.timestamp.toEpochMilliseconds(),
                    accuracy = point.accuracy,
                )
            }
        }

    /** 목록은 마친 기록만 읽으므로 종료 시각이 항상 있다. */
    private fun RunningSessionEntity.toSummary() = RunningSummary(
        id = id,
        startedAt = Instant.fromEpochMilliseconds(startedAtEpochMillis),
        endedAt = Instant.fromEpochMilliseconds(checkNotNull(endedAtEpochMillis)),
        duration = durationMillis.milliseconds,
        pausedDuration = pausedDurationMillis.milliseconds,
        distanceMeters = distanceMeters,
    )

    private fun RunningSessionWithPoints.toDomain(): RunningSession = RunningSession(
        id = session.id,
        startedAt = Instant.fromEpochMilliseconds(session.startedAtEpochMillis),
        endedAt = session.endedAtEpochMillis?.let { Instant.fromEpochMilliseconds(it) },
        // Room 은 관계로 읽은 지점의 순서를 보장하지 않으므로 구간 번호와 순서로 다시 정렬해 묶는다.
        segments = points
            .groupBy { it.segmentIndex }
            .toSortedMap()
            .values
            .map { segment -> segment.sortedBy { it.pointIndex }.map { it.toDomain() } },
        duration = session.durationMillis.milliseconds,
        pausedDuration = session.pausedDurationMillis.milliseconds,
    )

    private fun LocationPointEntity.toDomain() = LocationPoint(
        point = GeoPoint(latitude = latitude, longitude = longitude),
        timestamp = Instant.fromEpochMilliseconds(timestampEpochMillis),
        accuracy = accuracy,
    )
}
