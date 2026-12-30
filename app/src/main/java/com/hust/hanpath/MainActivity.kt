package com.hust.hanpath

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hust.hanpath.data.prefs.ThemeMode
import com.hust.hanpath.ui.AppViewModelProvider
import com.hust.hanpath.ui.HanPathApp
import com.hust.hanpath.ui.RootViewModel
import com.hust.hanpath.ui.SeedState
import com.hust.hanpath.ui.SeedingScreen
import com.hust.hanpath.ui.components.LocalSpeechPlayer
import com.hust.hanpath.ui.theme.HanPathTheme

/**
 * Activity duy nhất của app (Compose: một Activity, mỗi màn hình là một composable — Bài 7).
 * Các callback vòng đời được ghi log để quan sát khi xoay màn hình / bấm Home / Back.
 */
class MainActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Log.d(TAG, "onCreate")
        val speechPlayer = (application as HanPathApplication).container.speechPlayer

        setContent {
            val rootViewModel: RootViewModel = viewModel(factory = AppViewModelProvider.Factory)
            val preferences by rootViewModel.preferences.collectAsStateWithLifecycle()
            val seedState by rootViewModel.seedState.collectAsStateWithLifecycle()
            val dark = when (preferences.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // Tính lớp kích thước cửa sổ: Compact / Medium / Expanded (Bài 7 – Adaptive UI).
            val windowSize = calculateWindowSizeClass(this)

            HanPathTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalSpeechPlayer provides speechPlayer) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        if (seedState is SeedState.Ready) {
                            HanPathApp(windowWidth = windowSize.widthSizeClass, preferences = preferences)
                        } else {
                            SeedingScreen(seedState, onRetry = rootViewModel::seed)
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        Log.d(TAG, "onStart")
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "onResume")
    }

    override fun onPause() {
        Log.d(TAG, "onPause")
        super.onPause()
    }

    override fun onStop() {
        Log.d(TAG, "onStop")
        // Rời màn hình thì dừng đọc để không phát tiếng khi app chạy nền.
        (application as HanPathApplication).container.speechPlayer.stop()
        super.onStop()
    }

    override fun onRestart() {
        super.onRestart()
        Log.d(TAG, "onRestart")
    }

    override fun onDestroy() {
        Log.d(TAG, "onDestroy")
        super.onDestroy()
    }

    private companion object {
        const val TAG = "HanPathLifecycle"
    }
}
