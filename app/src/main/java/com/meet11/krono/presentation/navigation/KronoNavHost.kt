package com.meet11.krono.presentation.navigation

import android.app.Activity
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.meet11.krono.widget.WidgetUpdater
import com.meet11.krono.core.designsystem.LocalBottomSpace
import com.meet11.krono.core.theme.Krono
import com.meet11.krono.core.theme.KronoShape
import com.meet11.krono.core.ui.LocalSnackbarHost
import com.meet11.krono.presentation.contests.ContestsScreen
import com.meet11.krono.presentation.home.HomeScreen
import com.meet11.krono.presentation.person.PersonScreen
import com.meet11.krono.presentation.settings.SettingsScreen
import com.meet11.krono.presentation.standings.StandingsScreen
import com.meet11.krono.presentation.standings.toPerson

private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

@Composable
fun KronoApp(target: String? = null, onOpened: () -> Unit = {}) {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: Tab.HOME.route
    val tab = Tab.of(route)
    val snackbars = remember { SnackbarHostState() }
    val c = Krono.colors
    val wide = LocalConfiguration.current.screenWidthDp >= 600

    // Profiles run colour up behind the status bar, so its icons follow that screen, not just the theme.
    var profileDarkIcons by remember { mutableStateOf(false) }
    val darkIcons = if (route == Routes.PERSON) profileDarkIcons else !c.isDark
    val view = LocalView.current
    LaunchedEffect(darkIcons, c.isDark) {
        (view.context as? Activity)?.window?.let { window ->
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = darkIcons
                isAppearanceLightNavigationBars = !c.isDark
            }
        }
    }

    // Declared before the NavHost but run after it, once there is somewhere to go.
    LaunchedEffect(target) {
        if (target == null) return@LaunchedEffect
        nav.popBackStack(Tab.HOME.route, inclusive = false)
        when (target) {
            WidgetUpdater.HOME -> nav.toTab(Tab.HOME)
            WidgetUpdater.CONTESTS -> nav.toTab(Tab.CONTESTS)
            else -> nav.toPerson(target)
        }
        onOpened()
    }

    CompositionLocalProvider(LocalSnackbarHost provides snackbars) {
        Scaffold(
            containerColor = c.background,
            contentWindowInsets = WindowInsets(0.dp),
            snackbarHost = { SnackbarHost(snackbars) { Snackbar(it, shape = KronoShape.control) } },
            bottomBar = { if (tab != null && !wide) BottomBar(tab, nav::toTab) }
        ) { padding ->
            // Screens draw under the bar and leave this much room at their end.
            val below = padding.calculateBottomPadding().coerceAtLeast(WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
            CompositionLocalProvider(LocalBottomSpace provides below) { Row(Modifier.fillMaxSize()) {
                if (wide && tab != null) SideRail(tab, nav::toTab)
                NavHost(
                    modifier = Modifier.weight(1f),
                    navController = nav,
                    startDestination = Tab.HOME.route,
                    enterTransition = { fadeIn(tween(180, delayMillis = 40)) },
                    exitTransition = { fadeOut(tween(90)) },
                    popEnterTransition = { fadeIn(tween(180, delayMillis = 40)) },
                    popExitTransition = { fadeOut(tween(140)) }
                ) {
                    composable(Tab.HOME.route) {
                        HomeScreen(
                            viewModel = hiltViewModel(),
                            onOpenSettings = { nav.navigate(Routes.SETTINGS) { launchSingleTop = true } },
                            onOpenContests = { nav.toTab(Tab.CONTESTS) },
                            onOpenPerson = nav::toPerson
                        )
                    }
                    composable(Tab.CONTESTS.route) { ContestsScreen(hiltViewModel()) }
                    composable(Tab.STANDINGS.route) { StandingsScreen(hiltViewModel(), onOpenPerson = nav::toPerson) }
                    composable(
                        Routes.PERSON,
                        enterTransition = { scaleIn(tween(320, easing = Emphasized), initialScale = 0.94f) + fadeIn(tween(160)) },
                        popExitTransition = { scaleOut(tween(220, easing = Emphasized), targetScale = 0.94f) + fadeOut(tween(160)) }
                    ) {
                        PersonScreen(
                            viewModel = hiltViewModel(),
                            onBack = { if (nav.currentDestination?.route == Routes.PERSON) nav.popBackStack() },
                            onStatusIcons = { profileDarkIcons = it }
                        )
                    }
                    composable(
                        Routes.SETTINGS,
                        enterTransition = { slideInHorizontally(tween(340, easing = Emphasized)) { it / 5 } + fadeIn(tween(200)) },
                        popExitTransition = { slideOutHorizontally(tween(260, easing = Emphasized)) { it / 5 } + fadeOut(tween(160)) }
                    ) { SettingsScreen(hiltViewModel(), onBack = { if (nav.currentDestination?.route == Routes.SETTINGS) nav.popBackStack() }) }
                }
            } }
        }
    }
}

private fun NavHostController.toPerson(id: String) = navigate(Routes.person(id)) { launchSingleTop = true }

private fun NavHostController.toTab(tab: Tab) = navigate(tab.route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}
