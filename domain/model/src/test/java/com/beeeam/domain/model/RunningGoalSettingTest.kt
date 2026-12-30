package com.beeeam.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.minutes

class RunningGoalSettingTest {

    @Test
    fun `처음에는 목표 없음이고 거리 5km, 시간 30분이 골라져 있다`() {
        val setting = RunningGoalSetting()
        assertEquals(RunningGoal.None, setting.goal)
        assertEquals(5_000, setting.distanceMeters)
        assertEquals(30.minutes, setting.duration)
    }

    @Test
    fun `고른 탭의 목표를 쓴다`() {
        val setting = RunningGoalSetting(distanceMeters = 3_000, duration = 45.minutes)
        assertEquals(RunningGoal.Distance(3_000), setting.copy(type = RunningGoalType.DISTANCE).goal)
        assertEquals(RunningGoal.Time(45.minutes), setting.copy(type = RunningGoalType.TIME).goal)
    }

    @Test
    fun `거리는 0_5km 단위로 바뀌고 범위를 벗어나지 않는다`() {
        val setting = RunningGoalSetting(type = RunningGoalType.DISTANCE)
        assertEquals(5_500, setting.increased().distanceMeters)
        assertEquals(4_500, setting.decreased().distanceMeters)
        assertEquals(500, setting.withDistance(500).decreased().distanceMeters)
        assertEquals(100_000, setting.withDistance(100_000).increased().distanceMeters)
        // 거리 탭에서 바꿔도 시간 목표는 그대로다.
        assertEquals(30.minutes, setting.increased().duration)
    }

    @Test
    fun `시간은 5분 단위로 바뀌고 범위를 벗어나지 않는다`() {
        val setting = RunningGoalSetting(type = RunningGoalType.TIME)
        assertEquals(35.minutes, setting.increased().duration)
        assertEquals(25.minutes, setting.decreased().duration)
        assertEquals(5.minutes, setting.withDuration(5.minutes).decreased().duration)
        assertEquals(300.minutes, setting.withDuration(300.minutes).increased().duration)
        assertEquals(5_000, setting.increased().distanceMeters)
    }

    @Test
    fun `끝 값에서는 더 바꿀 수 없다`() {
        val distance = RunningGoalSetting(type = RunningGoalType.DISTANCE)
        assertEquals(false, distance.withDistance(500).canDecrease)
        assertEquals(true, distance.withDistance(500).canIncrease)
        assertEquals(false, distance.withDistance(100_000).canIncrease)
        val time = RunningGoalSetting(type = RunningGoalType.TIME)
        assertEquals(false, time.withDuration(5.minutes).canDecrease)
        assertEquals(false, time.withDuration(300.minutes).canIncrease)
        assertEquals(false, RunningGoalSetting().canIncrease)
    }

    @Test
    fun `목표 없음에서는 값을 바꾸지 않는다`() {
        val setting = RunningGoalSetting()
        assertEquals(setting, setting.increased())
        assertEquals(setting, setting.decreased())
    }
}
