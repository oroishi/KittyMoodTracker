package com.example.kittymoodtracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.kittymoodtracker.presentation.navigation.AppNavGraph
import com.example.kittymoodtracker.ui.theme.KittyMoodTrackerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as KittyApp).container
        setContent {
            val settings by container.settingsRepository.settings.collectAsState(
                initial = com.example.kittymoodtracker.domain.repository.AppSettings()
            )
            KittyMoodTrackerTheme(themeOverride = settings.darkTheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavGraph(container)
                }
            }
        }
    }
}
