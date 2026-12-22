package com.novaguard

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.novaguard.presentation.NovaViewModelFactory
import com.novaguard.presentation.navigation.NovaGuardRoot
import com.novaguard.ui.theme.NovaGuardTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        val container = (application as NovaGuardApp).container
        val factory = NovaViewModelFactory(container)
        setContent {
            NovaGuardTheme {
                NovaGuardRoot(factory)
            }
        }
    }
}
