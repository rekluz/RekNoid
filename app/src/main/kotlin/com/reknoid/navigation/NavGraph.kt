package com.reknoid.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.reknoid.data.ScoreRepository
import com.reknoid.game.SoundManager
import com.reknoid.ui.game.GameScreen
import com.reknoid.ui.menu.MenuScreen
import com.reknoid.ui.scores.ScoresScreen

object Destinations {
    const val MENU   = "menu"
    const val GAME   = "game"
    const val SCORES = "scores"
}

@Composable
fun reknoidNavGraph(
    navController: NavHostController,
    scoreRepository: ScoreRepository
) {
    val context = LocalContext.current
    val soundManager = remember { SoundManager(context) }

    NavHost(
        navController = navController,
        startDestination = Destinations.MENU
    ) {
        composable(Destinations.MENU) {
            MenuScreen(
                onPlay   = { navController.navigate(Destinations.GAME) },
                onScores = { navController.navigate(Destinations.SCORES) }
            )
        }
        composable(Destinations.GAME) {
            GameScreen(
                soundManager = soundManager,
                scoreRepository = scoreRepository,
                onBack   = { navController.popBackStack() },
                onScores = {
                    navController.navigate(Destinations.SCORES) {
                        popUpTo(Destinations.MENU)
                    }
                }
            )
        }
        composable(Destinations.SCORES) {
            ScoresScreen(
                scoreRepository = scoreRepository,
                onBack = { navController.popBackStack() },
                onPlay = {
                    navController.navigate(Destinations.GAME) {
                        popUpTo(Destinations.MENU)
                    }
                }
            )
        }
    }
}
