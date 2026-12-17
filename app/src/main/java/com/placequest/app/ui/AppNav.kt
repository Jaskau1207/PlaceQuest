package com.placequest.app.ui

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

@Composable
fun AppNav() {
    val nav = rememberNavController()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    val showBar = route in setOf("home", "cheatsheet", "profile")

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBar) {
                NavigationBar {
                    NavigationBarItem(
                        selected = route == "home",
                        onClick = { nav.goTab("home") },
                        icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                        label = { Text("Topics") }
                    )
                    NavigationBarItem(
                        selected = route == "cheatsheet",
                        onClick = { nav.goTab("cheatsheet") },
                        icon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        label = { Text("Cheat sheet") }
                    )
                    NavigationBarItem(
                        selected = route == "profile",
                        onClick = { nav.goTab("profile") },
                        icon = { Icon(Icons.Filled.Person, contentDescription = null) },
                        label = { Text("Profile") }
                    )
                }
            }
        }
    ) { outer ->
        val bottom = PaddingValues(bottom = outer.calculateBottomPadding())
        NavHost(
            navController = nav,
            startDestination = "home",
            modifier = Modifier.padding(bottom).consumeWindowInsets(bottom),
            enterTransition = { fadeIn(tween(250)) + slideInHorizontally(tween(250)) { it / 10 } },
            exitTransition = { fadeOut(tween(150)) },
            popEnterTransition = { fadeIn(tween(250)) },
            popExitTransition = { fadeOut(tween(150)) + slideOutHorizontally(tween(250)) { it / 10 } }
        ) {
            composable("home") {
                HomeScreen(onTopic = { nav.navigate("intro/$it") }, onDaily = { nav.navigate("quiz/daily") },
                    onMock = { nav.navigate("quiz/mock") }
                )
            }
            composable("cheatsheet") { CheatSheetScreen(onTopic = { nav.navigate("intro/$it") }) }
            composable("profile") { ProfileScreen(onTopic = { nav.navigate("intro/$it") }) }
            composable("intro/{id}") { e ->
                val id = e.arguments?.getString("id").orEmpty()
                IntroScreen(
                    id, onBack = { nav.popBackStack() },
                    onQuiz = { nav.navigate("quiz/$id") },
                    onCards = { nav.navigate("cards/$id") }
                )
            }
            composable("quiz/{id}") { e ->
                val id = e.arguments?.getString("id").orEmpty()
                QuizScreen(id, onExit = { nav.popBackStack() }, onHome = { nav.popBackStack("home", inclusive = false) })
            }
            composable("cards/{id}") { e ->
                FlashcardScreen(e.arguments?.getString("id").orEmpty(), onBack = { nav.popBackStack() })
            }
        }
    }
}

private fun androidx.navigation.NavController.goTab(route: String) {
    navigate(route) {
        popUpTo("home") { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
