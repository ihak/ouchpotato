package com.hassan.livetv.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hassan.livetv.ui.home.HomeScreen
import com.hassan.livetv.ui.moviedetail.MovieDetailScreen
import com.hassan.livetv.ui.movies.MoviesScreen
import com.hassan.livetv.ui.player.PlayerScreen
import com.hassan.livetv.ui.settings.SettingsScreen
import com.hassan.livetv.ui.splash.SplashScreen

sealed class Screen(val route: String) {
    data object Splash : Screen("splash")
    data object Home : Screen("home")
    data object Player : Screen("player/{channelId}") {
        fun createRoute(channelId: String) = "player/$channelId"
    }
    data object Settings : Screen("settings")
    data object Movies : Screen("movies")
    data object MovieDetail : Screen("movie/{movieId}") {
        fun createRoute(movieId: String) = "movie/$movieId"
    }
    data object MoviePlayer : Screen("movieplayer/{videoId}") {
        fun createRoute(videoId: String) = "movieplayer/$videoId"
    }
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Screen.Splash.route) {
        composable(Screen.Splash.route) {
            SplashScreen(
                onReady = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Home.route) {
            HomeScreen(
                onChannelSelected = { channel ->
                    navController.navigate(Screen.Player.createRoute(channel.id))
                },
                onSettingsClicked = {
                    navController.navigate(Screen.Settings.route)
                },
                onMoviesClicked = {
                    navController.navigate(Screen.Movies.route)
                },
            )
        }

        composable(
            route = Screen.Player.route,
            arguments = listOf(navArgument("channelId") { type = NavType.StringType })
        ) { backStackEntry ->
            val channelId = backStackEntry.arguments?.getString("channelId") ?: return@composable
            PlayerScreen(
                channelId = channelId,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }

        composable(Screen.Movies.route) {
            MoviesScreen(
                onMovieSelected = { movie ->
                    navController.navigate(Screen.MovieDetail.createRoute(movie.id))
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = Screen.MovieDetail.route,
            arguments = listOf(navArgument("movieId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val movieId = backStackEntry.arguments?.getString("movieId") ?: return@composable
            MovieDetailScreen(
                movieId = movieId,
                onBack = { navController.popBackStack() },
                onPlayVideo = { videoId ->
                    navController.navigate(Screen.MoviePlayer.createRoute(videoId))
                },
            )
        }

        composable(
            route = Screen.MoviePlayer.route,
            arguments = listOf(navArgument("videoId") { type = NavType.StringType }),
        ) { backStackEntry ->
            val videoId = backStackEntry.arguments?.getString("videoId") ?: return@composable
            MoviePlayerScreen(
                videoId = videoId,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
