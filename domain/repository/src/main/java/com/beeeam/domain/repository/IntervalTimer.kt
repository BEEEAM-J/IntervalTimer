package com.beeeam.domain.repository

import com.beeeam.domain.model.IntervalConfig
import com.beeeam.domain.model.IntervalTimerState
import kotlinx.coroutines.flow.StateFlow

/**
 * 인터벌 타이머를 시작·일시정지·재개·종료하고, 진행 상태를 알려 준다.
 *
 * 타이머는 화면 밖에서 돌아서, 다른 탭에 있거나 화면이 꺼져도 시간이 흐르고 기록이 저장된다.
 * 화면(feature)은 이 인터페이스만 알고, 백그라운드에서 어떻게 유지하는지(Service 등)는 구현체가 맡는다.
 * 상태가 맞지 않는 호출(예: 운동 중이 아닐 때 pause)은 무시한다.
 */
interface IntervalTimer {

    /** 현재 타이머 상태. 진행 중에는 짧은 간격으로 갱신된다. */
    val state: StateFlow<IntervalTimerState>

    /** [config] 로 준비 카운트다운을 시작한다. 진행 중인 타이머가 없을 때만 동작한다. */
    fun start(config: IntervalConfig)

    /** 준비 카운트다운을 건너뛰고 바로 운동을 시작한다. */
    fun skipPreparation()

    fun pause()

    fun resume()

    /** 타이머를 끝내고 설정 상태([IntervalTimerState.Idle])로 돌아간다. 운동 중이었다면 마친 세트까지 기록을 마무리한다. */
    fun stop()
}
