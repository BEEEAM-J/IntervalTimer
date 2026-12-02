package com.beeeam.intervaltimer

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
        val circuit = (application as IntervalTimerApplication).appGraph.circuit
        enableEdgeToEdge()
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
