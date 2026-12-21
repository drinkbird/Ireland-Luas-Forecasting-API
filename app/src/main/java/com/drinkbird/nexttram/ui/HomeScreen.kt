package com.drinkbird.nexttram.ui

import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.content.Intent
import android.os.SystemClock
import android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import com.drinkbird.nexttram.NextTramApplication
import com.drinkbird.nexttram.R
import com.drinkbird.nexttram.data.Locator
import com.drinkbird.nexttram.domain.DUBLIN
import com.drinkbird.nexttram.domain.Favourite
import com.drinkbird.nexttram.domain.Position
import com.drinkbird.nexttram.domain.StartingStop
import com.drinkbird.nexttram.domain.startingStop
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Which stop the app opens on. Outlives the home screen, so going back to it doesn't look again. */
class HomeState(private val app: NextTramApplication) {
    private val locator = Locator(app)
    private var foundAt: Instant? = null
    private var position: Position? = null
    private var favourites = emptyList<Favourite>()

    var isSearching by mutableStateOf(true)
        private set
    var start by mutableStateOf<StartingStop?>(null)
        private set
    var canAskForLocation by mutableStateOf(false)
        private set

    /**
     * Looks again when the last answer is a few minutes old, as you may have moved, or when the
     * favourites have changed.
     */
    suspend fun refresh(force: Boolean = false) {
        val now = Instant.now()
        val isRecent = foundAt?.let { Duration.between(it, now) in Duration.ZERO..LOOK_AGAIN_AFTER } == true
        val oldFavourites = favourites
        favourites = app.favourites.favourites.first()
        val isNewlyAllowed = canAskForLocation && locator.isAllowed
        if (start != null && isRecent && !force && !isNewlyAllowed) {
            if (favourites != oldFavourites) choose()
            return
        }
        isSearching = true
        try {
            position = locator.position()
            choose()
            foundAt = now
        } finally {
            canAskForLocation = !locator.isAllowed
            isSearching = false
        }
    }

    private fun choose() {
        start = startingStop(position, favourites, app.stops, LocalTime.now(DUBLIN))
    }

    private companion object {
        val LOOK_AGAIN_AFTER: Duration = Duration.ofMinutes(3)
    }
}

@Composable
fun HomeScreen(
    state: HomeState,
    actions: DeparturesActions,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var askedAt by remember { mutableLongStateOf(0) }
    val askForLocation = rememberLauncherForActivityResult(RequestMultiplePermissions()) { granted ->
        val isAllowed = granted[ACCESS_FINE_LOCATION] == true
        // After it has been refused twice, Android answers no at once, without asking.
        if (!isAllowed && SystemClock.elapsedRealtime() - askedAt < 500) {
            context.startActivity(
                Intent(ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()),
            )
        }
        scope.launch { state.refresh(force = isAllowed) }
    }
    LaunchedEffect(state) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { state.refresh() }
    }

    val start = state.start
    val onUseLocation = {
        askedAt = SystemClock.elapsedRealtime()
        askForLocation.launch(Locator.PERMISSIONS)
    }
    when {
        state.isSearching -> Waiting(stringResource(R.string.locating))
        start != null -> DeparturesScreen(
            stop = start.stop,
            firstDirection = start.direction,
            actions = actions,
            onUseLocation = onUseLocation.takeIf { state.canAskForLocation },
        )
        else -> WelcomeScreen(onUseLocation.takeIf { state.canAskForLocation }, actions)
    }
}

@Composable
private fun WelcomeScreen(onUseLocation: (() -> Unit)?, actions: DeparturesActions) {
    ListScreen {
        item { ListHeader { Text(stringResource(R.string.welcome_title)) } }
        if (onUseLocation != null) {
            item {
                Text(
                    stringResource(R.string.welcome_text),
                    Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            item {
                ListButton(stringResource(R.string.use_location), onClick = onUseLocation, isMain = true)
            }
        }
        item {
            ListButton(stringResource(R.string.choose_stop), onClick = actions.openLines)
        }
        item {
            ListButton(stringResource(R.string.privacy), onClick = actions.openPrivacy)
        }
    }
}

@Composable
fun Waiting(text: String) {
    ScreenScaffold {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator()
                Text(text, textAlign = TextAlign.Center)
            }
        }
    }
}
