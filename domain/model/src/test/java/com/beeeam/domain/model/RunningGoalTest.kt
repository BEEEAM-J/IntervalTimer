package com.beeeam.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class RunningGoalTest {

    @Test
    fun `목표가 없으면 진행률이 없고 달성하지 않는다`() {
        assertNull(RunningGoal.None.progress(session(duration = 10.minutes, meters = 3_000.0)))
        assertFalse(RunningGoal.None.isReached(session(duration = 10.minutes, meters = 3_000.0)))
    }

    @Test
    fun `거리 목표는 달린 거리로 본다`() {
        val goal = RunningGoal.Distance(5_000)
        assertEquals(0.5, goal.progress(session(meters = 2_500.0))!!, 0.001)
        assertFalse(goal.isReached(session(meters = 4_990.0)))
        assertTrue(goal.isReached(session(meters = 5_010.0)))
    }

    @Test
    fun `시간 목표는 일시정지를 뺀 운동 시간으로 본다`() {
        val goal = RunningGoal.Time(30.minutes)
        assertFalse(goal.isReached(session(duration = 29.minutes, paused = 10.minutes)))
        assertTrue(goal.isReached(session(duration = 30.minutes)))
    }

    @Test
    fun `절반을 지날 때 한 번만 알린다`() {
        val detector = GoalMilestoneDetector()
        val goal = RunningGoal.Time(30.minutes)
        assertNull(detector.next(running(goal, 0.seconds)))
        assertNull(detector.next(running(goal, 14.minutes)))
        assertEquals(GoalMilestone.HALF, detector.next(running(goal, 15.minutes)))
        assertNull(detector.next(running(goal, 16.minutes)))
        assertNull(detector.next(paused(goal, 16.minutes)))
        assertNull(detector.next(running(goal, 17.minutes)))
    }

    @Test
    fun `목표를 달성해 마치면 한 번만 알린다`() {
        val detector = GoalMilestoneDetector()
        val goal = RunningGoal.Time(30.minutes)
        detector.next(running(goal, 0.seconds))
        detector.next(running(goal, 15.minutes))
        // 목표에 닿은 기록 중 상태를 먼저 받고, 이어서 마친 상태를 받는다.
        assertNull(detector.next(running(goal, 30.minutes)))
        assertEquals(GoalMilestone.REACHED, detector.next(finished(goal, 30.minutes)))
        assertNull(detector.next(finished(goal, 30.minutes)))
    }

    @Test
    fun `목표 전에 직접 마치면 달성을 알리지 않는다`() {
        val detector = GoalMilestoneDetector()
        val goal = RunningGoal.Distance(5_000)
        detector.next(TrackingState.Running(session(meters = 0.0), goal))
        assertNull(detector.next(TrackingState.Finished(session(meters = 4_000.0), goal)))
    }

    @Test
    fun `절반과 목표를 한 번에 지나면 달성만 알린다`() {
        val detector = GoalMilestoneDetector()
        val goal = RunningGoal.Distance(1_000)
        detector.next(TrackingState.Running(session(meters = 400.0), goal))
        assertNull(detector.next(TrackingState.Running(session(meters = 1_050.0), goal)))
        assertEquals(GoalMilestone.REACHED, detector.next(TrackingState.Finished(session(meters = 1_050.0), goal)))
    }

    @Test
    fun `되살린 기록이 이미 절반을 지났으면 다시 알리지 않는다`() {
        val detector = GoalMilestoneDetector()
        val goal = RunningGoal.Time(30.minutes)
        assertNull(detector.next(paused(goal, 20.minutes)))
        assertNull(detector.next(running(goal, 21.minutes)))
        assertEquals(GoalMilestone.REACHED, detector.next(finished(goal, 30.minutes)))
    }

    @Test
    fun `목표가 없으면 아무것도 알리지 않는다`() {
        val detector = GoalMilestoneDetector()
        assertNull(detector.next(running(RunningGoal.None, 0.seconds)))
        assertNull(detector.next(running(RunningGoal.None, 60.minutes)))
        assertNull(detector.next(finished(RunningGoal.None, 60.minutes)))
    }

    private fun running(goal: RunningGoal, duration: Duration) = TrackingState.Running(session(duration = duration), goal)
    private fun paused(goal: RunningGoal, duration: Duration) = TrackingState.Paused(session(duration = duration), goal)
    private fun finished(goal: RunningGoal, duration: Duration) = TrackingState.Finished(session(duration = duration), goal)

    /** 북쪽으로 [meters] 만큼 곧게 달린 기록. */
    private fun session(duration: Duration = Duration.ZERO, paused: Duration = Duration.ZERO, meters: Double = 0.0): RunningSession {
        val start = Instant.fromEpochMilliseconds(0)
        val segment = if (meters == 0.0) {
            emptyList()
        } else {
            listOf(
                LocationPoint(GeoPoint(37.0, 127.0), start, 5f),
                LocationPoint(GeoPoint(37.0 + meters / METERS_PER_LATITUDE_DEGREE, 127.0), start + duration, 5f),
            )
        }
        return RunningSession(
            id = 1,
            startedAt = start,
            endedAt = null,
            segments = listOf(segment),
            duration = duration,
            pausedDuration = paused,
        )
    }

    private companion object {
        const val METERS_PER_LATITUDE_DEGREE = 111_195.0
    }
}
