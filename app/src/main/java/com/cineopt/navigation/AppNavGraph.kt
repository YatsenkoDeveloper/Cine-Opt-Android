package com.cineopt.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cineopt.presentation.auth.LoginScreen
import com.cineopt.presentation.group.GroupScreen
import com.cineopt.presentation.group.GroupResultScreen
import com.cineopt.presentation.home.HomeScreen
import com.cineopt.presentation.movie_detail.MovieDetailScreen
import com.cineopt.presentation.onboarding.RateMoviesScreen
import com.cineopt.presentation.profile.ProfileScreen
import com.cineopt.presentation.recommendations.RecommendationsScreen
import com.cineopt.presentation.watchlist.WatchlistScreen

sealed class Screen(val route: String) {
    object Login           : Screen("login")
    object Onboarding      : Screen("onboarding")
    object Home            : Screen("home")
    object Recommendations : Screen("recommendations")
    object Watchlist       : Screen("watchlist")
    object Group           : Screen("group")
    object GroupResult     : Screen("group_result/{sessionCode}") {
        fun createRoute(code: String) = "group_result/$code"
    }
    object Profile         : Screen("profile")
    // Phase 3A: окремий екран деталей фільму
    object MovieDetail     : Screen("movie_detail/{movieId}") {
        fun createRoute(movieId: Int) = "movie_detail/$movieId"
    }
}

@Composable
fun AppNavGraph(
    navController    : NavHostController = rememberNavController(),
    startDestination : String            = Screen.Login.route
) {
    NavHost(
        navController    = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess      = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNeedsOnboarding   = {
                    navController.navigate(Screen.Onboarding.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Onboarding.route) {
            RateMoviesScreen(
                onComplete = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToRecommendations = {
                    navController.navigate(Screen.Recommendations.route)
                },
                onNavigateToGroup     = {
                    navController.navigate(Screen.Group.route)
                },
                onNavigateToProfile   = {
                    navController.navigate(Screen.Profile.route)
                },
                onNavigateToWatchlist = {
                    navController.navigate(Screen.Watchlist.route)
                },
                onMovieClick = { movieId ->
                    navController.navigate(Screen.MovieDetail.createRoute(movieId))
                }
            )
        }

        composable(Screen.Recommendations.route) {
            RecommendationsScreen(
                onBack       = { navController.popBackStack() },
                onMovieClick = { movieId ->
                    navController.navigate(Screen.MovieDetail.createRoute(movieId))
                }
            )
        }

        composable(Screen.Watchlist.route) {
            WatchlistScreen(
                onBack       = { navController.popBackStack() },
                onMovieClick = { movieId ->
                    navController.navigate(Screen.MovieDetail.createRoute(movieId))
                }
            )
        }

        composable(Screen.Group.route) {
            GroupScreen(
                onSessionReady = { sessionCode ->
                    navController.navigate(Screen.GroupResult.createRoute(sessionCode))
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route     = Screen.GroupResult.route,
            arguments = listOf(navArgument("sessionCode") { type = NavType.StringType })
        ) { backStackEntry ->
            val code = backStackEntry.arguments?.getString("sessionCode") ?: ""
            GroupResultScreen(
                sessionCode = code,
                onBack      = { navController.popBackStack() }
            )
        }

        composable(Screen.Profile.route) {
            ProfileScreen(
                onSignOut = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        // Phase 3A: екран деталей фільму
        composable(
            route     = Screen.MovieDetail.route,
            arguments = listOf(navArgument("movieId") { type = NavType.IntType })
        ) {
            MovieDetailScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
