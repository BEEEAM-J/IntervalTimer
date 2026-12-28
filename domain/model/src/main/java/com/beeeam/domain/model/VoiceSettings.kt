package com.beeeam.domain.model

/**
 * 운동 중 음성 안내 설정. 처음 설치하면 모두 켜져 있다.
 *
 * 전체 스위치([enabled])를 끄면 종류별 스위치 값은 그대로 두고 안내만 멈춘다.
 * 다시 켰을 때 사용자가 골라 둔 종류별 설정이 되살아나도록, 실제로 안내할지는 [announcesIntervalTransitions],
 * [announcesRunningSplits] 로 판단한다.
 *
 * @property enabled 음성 안내 전체를 켤지 여부.
 * @property intervalTransitions 인터벌 운동에서 구간이 바뀔 때와 끝나기 직전 카운트다운을 안내할지 여부.
 * @property runningSplits 러닝에서 일정 거리마다 누적 거리·시간·평균 페이스를 안내할지 여부.
 */
data class VoiceSettings(
    val enabled: Boolean = true,
    val intervalTransitions: Boolean = true,
    val runningSplits: Boolean = true,
) {
    val announcesIntervalTransitions: Boolean get() = enabled && intervalTransitions
    val announcesRunningSplits: Boolean get() = enabled && runningSplits
}
