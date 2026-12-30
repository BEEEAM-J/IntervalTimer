package com.beeeam.feature.util

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat

/** 화면이 보이는 동안 상태바 아이콘을 어두운 배경에 맞게 밝은 색으로 바꾼다. 화면이 사라지면 원래대로 되돌린다. */
@Composable
internal fun LightStatusBarIconsEffect() = SystemBarAppearanceEffect(StatusBarAppearance, lightBackground = false)

/**
 * 화면이 보이는 동안 상태바 아이콘을 밝은 배경에 맞게 어두운 색으로 바꾼다. 화면이 사라지면 원래대로 되돌린다.
 *
 * 밝은 지도가 상태바 뒤까지 깔리는 화면에서 쓴다.
 */
@Composable
internal fun DarkStatusBarIconsEffect() = SystemBarAppearanceEffect(StatusBarAppearance, lightBackground = true)

/** 화면이 보이는 동안 내비게이션 바 아이콘을 어두운 배경에 맞게 밝은 색으로 바꾼다. 화면이 사라지면 원래대로 되돌린다. */
@Composable
internal fun LightNavigationBarIconsEffect() = SystemBarAppearanceEffect(NavigationBarAppearance, lightBackground = false)

/** 화면이 보이는 동안 내비게이션 바 아이콘을 밝은 배경(지도 등)에 맞게 어두운 색으로 바꾼다. 화면이 사라지면 원래대로 되돌린다. */
@Composable
internal fun DarkNavigationBarIconsEffect() = SystemBarAppearanceEffect(NavigationBarAppearance, lightBackground = true)

@Composable
private fun SystemBarAppearanceEffect(appearance: SystemBarAppearance, lightBackground: Boolean) {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current
    DisposableEffect(window, view, lightBackground) {
        val controller = WindowCompat.getInsetsController(window, view)
        val request = appearance.request(controller, lightBackground)
        onDispose { appearance.release(controller, request) }
    }
}

/**
 * 여러 화면이 시스템 바 아이콘 색을 정할 때 가장 나중에 나타난 화면의 요청을 따른다.
 *
 * 상세 화면으로 넘어가면 새 화면이 먼저 나타나고 이전 화면은 전환이 끝난 뒤에 사라진다.
 * 사라지는 화면이 자기가 바꾸기 전 값으로 되돌리면 새 화면이 정한 색을 덮어쓰므로,
 * 요청을 쌓아 두고 사라진 화면의 요청만 빼서 남은 요청 중 가장 나중 것을 다시 적용한다.
 */
private class SystemBarAppearance(
    private val read: WindowInsetsControllerCompat.() -> Boolean,
    private val write: WindowInsetsControllerCompat.(Boolean) -> Unit,
) {
    private class Request(val lightBackground: Boolean)

    private val requests = mutableListOf<Request>()

    /** 아무 화면도 요청하지 않을 때의 값. 첫 요청 때 읽어 두고 마지막 요청이 빠지면 되돌린다. */
    private var original: Boolean? = null

    fun request(controller: WindowInsetsControllerCompat, lightBackground: Boolean): Any {
        if (requests.isEmpty()) original = controller.read()
        val request = Request(lightBackground)
        requests += request
        controller.write(lightBackground)
        return request
    }

    fun release(controller: WindowInsetsControllerCompat, request: Any) {
        requests.remove(request)
        val value = requests.lastOrNull()?.lightBackground ?: original ?: return
        controller.write(value)
        if (requests.isEmpty()) original = null
    }
}

private val StatusBarAppearance = SystemBarAppearance(
    read = { isAppearanceLightStatusBars },
    write = { isAppearanceLightStatusBars = it },
)

private val NavigationBarAppearance = SystemBarAppearance(
    read = { isAppearanceLightNavigationBars },
    write = { isAppearanceLightNavigationBars = it },
)
