package com.beeeam.feature.history.component

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.res.stringResource
import com.beeeam.feature.R

/**
 * 기록 삭제에 실패했을 때 스낵바로 알린다.
 *
 * 안내를 다 보여 준 뒤 [onShown] 을 부른다. 먼저 부르면 [isDeleteFailed] 가 바로 false 가 되어
 * 이 효과가 다시 시작되면서 보여 주던 스낵바가 취소되기 때문이다.
 */
@Composable
internal fun DeleteFailureSnackbarEffect(
    isDeleteFailed: Boolean,
    snackbarHostState: SnackbarHostState,
    onShown: () -> Unit,
) {
    val message = stringResource(R.string.history_delete_failed)
    LaunchedEffect(isDeleteFailed) {
        if (!isDeleteFailed) return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onShown()
    }
}
