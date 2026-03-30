// MainActivity.kt
package com.reknoid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.navigation.compose.rememberNavController
import com.reknoid.data.ScoreRepository
import com.reknoid.navigation.reknoidNavGraph
import com.reknoid.ui.theme.reknoidTheme

class MainActivity : ComponentActivity() {

    private val scoreRepository by lazy { ScoreRepository(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // --- HIDE SYSTEM BARS (Immersive Mode) ---
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        // This hides both Status and Navigation bars
        controller.hide(WindowInsetsCompat.Type.systemBars())
        // "Transient" means they only appear briefly if you swipe from the edge
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        enableEdgeToEdge()

        setContent {
            reknoidTheme {
                val navController = rememberNavController()
                reknoidNavGraph(
                    navController   = navController,
                    scoreRepository = scoreRepository
                )
            }
        }
    }
}