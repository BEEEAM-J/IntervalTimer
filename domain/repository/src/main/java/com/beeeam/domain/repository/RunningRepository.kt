package com.beeeam.domain.repository

import com.beeeam.domain.model.RunningSession
import com.beeeam.domain.model.RunningSummary
import kotlinx.coroutines.flow.Flow

/**
 * 러닝 기록을 기기에 저장하고 불러온다.
 *
 * 기록을 시작할 때 [create] 로 진행 중인 기록을 만들고, 기록하는 동안과 마칠 때 [update] 로 갱신한다.
 * 앱이 강제 종료돼 끝나지 않고 남은 기록은 [unfinishedSession] 으로 읽어 이어서 기록할 수 있다.
 */
interface RunningRepository {

    /** 기록을 경로와 함께 새로 저장하고, 저장소가 정한 id 를 돌려준다. */
    suspend fun create(session: RunningSession): Long

    /**
     * [create] 로 저장한 기록(같은 id)을 [session] 의 내용으로 바꾼다.
     *
     * 경로는 기록하는 동안 뒤에 지점이 붙기만 하므로, 아직 저장하지 않은 지점만 추가한다.
     */
    suspend fun update(session: RunningSession)

    /** 마친 기록의 목록용 요약(경로 제외)을 최신순으로. 진행 중인 기록은 빠진다. 저장하거나 지우면 새 목록이 다시 온다. */
    fun summaries(): Flow<List<RunningSummary>>

    /** 경로를 포함한 기록 하나. 없으면 null. */
    suspend fun session(id: Long): RunningSession?

    /** 끝나지 않은 기록(`endedAt == null`) 중 가장 최근 것을 경로와 함께. 없으면 null. */
    suspend fun unfinishedSession(): RunningSession?

    suspend fun delete(id: Long)
}
