package com.rekluzpong

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.rememberNavController
import com.rekluzpong.data.ScoreRepository
import com.rekluzpong.navigation.rekluzpongNavGraph
import com.rekluzpong.ui.theme.rekluzpongTheme

class MainActivity : ComponentActivity() {

    private val scoreRepository by lazy { ScoreRepository(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            rekluzpongTheme {
                val navController = rememberNavController()
                rekluzpongNavGraph(
                    navController   = navController,
                    scoreRepository = scoreRepository
                )
            }
        }
    }
}
