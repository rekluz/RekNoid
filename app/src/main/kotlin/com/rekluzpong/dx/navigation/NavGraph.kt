package com.rekluzpong.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.rekluzpong.data.ScoreRepository
import com.rekluzpong.ui.game.GameScreen
import com.rekluzpong.ui.menu.MenuScreen
import com.rekluzpong.ui.scores.ScoresScreen

object Destinations {
    const val MENU   = "menu"
    const val GAME   = "game"
    const val SCORES = "scores"
}

@Composable
fun rekluzpongNavGraph(
    navController: NavHostController,
    scoreRepository: ScoreRepository
) {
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
