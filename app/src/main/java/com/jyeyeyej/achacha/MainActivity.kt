package com.jyeyeyej.achacha

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.jyeyeyej.achacha.feature.home.HomeRoute
import com.jyeyeyej.achacha.ui.theme.AchachaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as AchachaApplication).container
        setContent {
            AchachaTheme {
                HomeRoute(container)
            }
        }
    }
}
