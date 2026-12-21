package com.drinkbird.nexttram.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.drinkbird.nexttram.domain.Direction
import com.drinkbird.nexttram.domain.Line
import com.drinkbird.nexttram.domain.StartingStop
import com.drinkbird.nexttram.nextTram

private const val HOME = "home"
private const val LINES = "lines"
private const val FAVOURITES = "favourites"
private const val PRIVACY = "privacy"

private fun stopRoute(code: String, direction: Direction?) = "stop/$code/${direction ?: "-"}"

/** The app's screens. [requested] is a stop to go straight to. */
@Composable
fun NextTramApp(requested: StartingStop?, onRequestShown: () -> Unit) {
    val app = LocalContext.current.nextTram
    val nav = rememberSwipeDismissableNavController()
    val home = remember { HomeState(app) }

    LaunchedEffect(requested) {
        if (requested != null) {
            nav.popBackStack(HOME, inclusive = false)
            nav.navigate(stopRoute(requested.stop.code, requested.direction))
            onRequestShown()
        }
    }

    val actions = remember(nav) {
        DeparturesActions(
            addFavourite = { nav.navigate("favourite/${it.code}") },
            editFavourite = { nav.navigate("favourite/${it.stopCode}/${it.direction}/${it.time}") },
            openFavourites = { nav.navigate(FAVOURITES) },
            openLines = { nav.navigate(LINES) },
            openPrivacy = { nav.navigate(PRIVACY) },
        )
    }

    AppScaffold {
        SwipeDismissableNavHost(nav, startDestination = HOME) {
            composable(HOME) {
                HomeScreen(home, actions)
            }
            composable("stop/{code}/{direction}") { entry ->
                val stop = app.stop(entry.arguments?.getString("code")) ?: return@composable
                val direction = entry.arguments?.getString("direction")
                DeparturesScreen(
                    stop = stop,
                    firstDirection = Direction.entries.find { it.name == direction },
                    actions = actions,
                )
            }
            composable(PRIVACY) {
                PrivacyScreen()
            }
            composable(LINES) {
                LinesScreen(onLine = { nav.navigate("line/$it") })
            }
            composable("line/{line}") { entry ->
                val line = Line.entries.find { it.name == entry.arguments?.getString("line") }
                    ?: return@composable
                StopsScreen(line, onStop = { nav.navigate(stopRoute(it.code, null)) })
            }
            composable(FAVOURITES) {
                FavouritesScreen(
                    onFavourite = { nav.navigate(stopRoute(it.stopCode, it.direction)) },
                    onAllStops = actions.openLines,
                )
            }
            composable("favourite/{code}") { entry ->
                val stop = app.stop(entry.arguments?.getString("code")) ?: return@composable
                EditFavouriteScreen(stop, editing = null, onDone = { nav.popBackStack() })
            }
            composable("favourite/{code}/{direction}/{time}") { entry ->
                val stop = app.stop(entry.arguments?.getString("code")) ?: return@composable
                val favourite = favouriteOf(
                    stop,
                    entry.arguments?.getString("direction"),
                    entry.arguments?.getString("time"),
                ) ?: return@composable
                EditFavouriteScreen(stop, editing = favourite, onDone = { nav.popBackStack() })
            }
        }
    }
}
