package com.beeeam.runpot

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import com.beeeam.feature.main.MainScreen
import com.slack.circuit.backstack.rememberSaveableBackStack
import com.slack.circuit.foundation.CircuitCompositionLocals
import com.slack.circuit.foundation.NavigableCircuitContent
import com.slack.circuit.foundation.rememberCircuitNavigator

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val circuit = (application as RunpotApplication).appGraph.circuit
        enableEdgeToEdge()
        // 러닝 탭은 지도가 내비게이션 바 뒤까지 이어진다. 시스템이 그 위에 덧씌우는 반투명 막을 끈다.
        // 다른 탭은 바텀바가 어두운 배경을 직접 깔아 두므로 막이 없어도 아이콘이 잘 보인다.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
        setContent {
            MaterialTheme {
                CircuitCompositionLocals(circuit) {
                    // 탭 화면 위에 상세 화면 등을 쌓을 수 있도록 루트에 백스택을 둔다.
                    // 시스템 뒤로 가기는 navigator 가 처리하고, 메인 화면에서 누르면 앱을 닫는다.
                    val backStack = rememberSaveableBackStack(root = MainScreen)
                    val navigator = rememberCircuitNavigator(backStack)
                    NavigableCircuitContent(navigator, backStack)
                }
            }
        }
    }
}
