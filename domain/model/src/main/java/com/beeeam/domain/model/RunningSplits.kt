package com.beeeam.domain.model

import kotlin.math.floor

/** 러닝 음성 안내 간격(미터). 이 거리를 지날 때마다 누적 거리·시간·평균 페이스를 안내한다. */
const val RUNNING_SPLIT_METERS = 500.0

/**
 * [distanceMeters] 까지 지난 안내 지점의 수. 0.5km 간격이면 1.2km 에서 2 다.
 *
 * 안내할 때는 이 값이 늘었는지만 본다. 위치가 띄엄띄엄 들어와 한 번에 두 지점을 지나도 한 번만 안내하게 된다.
 */
fun completedSplits(distanceMeters: Double, splitMeters: Double = RUNNING_SPLIT_METERS): Int =
    floor(distanceMeters / splitMeters).toInt().coerceAtLeast(0)
