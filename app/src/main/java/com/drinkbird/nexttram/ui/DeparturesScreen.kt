package com.drinkbird.nexttram.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.drinkbird.nexttram.BuildConfig
import com.drinkbird.nexttram.R
import com.drinkbird.nexttram.domain.Direction
import com.drinkbird.nexttram.domain.Favourite
import com.drinkbird.nexttram.domain.Forecast
import com.drinkbird.nexttram.domain.Stop
import com.drinkbird.nexttram.domain.Tram
import com.drinkbird.nexttram.domain.directions
import com.drinkbird.nexttram.domain.terminus
import com.drinkbird.nexttram.nextTram
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val REFRESH_EVERY = Duration.ofSeconds(30)
private val TIMEOUT = Duration.ofSeconds(10)

/** Where Wear OS's large screens start. */
private const val LARGE_SCREEN_DP = 225

/** Where the buttons below the departures go. */
class DeparturesActions(
    val addFavourite: (Stop) -> Unit,
    val editFavourite: (Favourite) -> Unit,
    val openFavourites: () -> Unit,
    val openLines: () -> Unit,
    val openPrivacy: () -> Unit,
)

/** A stop's next trams, kept up to date while on screen. */
@Composable
fun DeparturesScreen(
    stop: Stop,
    firstDirection: Direction?,
    actions: DeparturesActions,
    onUseLocation: (() -> Unit)? = null,
) {
    val app = LocalContext.current.nextTram
    val repository = app.forecasts
    val favourites by app.favourites.favourites.collectAsStateWithLifecycle(emptyList())
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    var forecast by remember(stop) { mutableStateOf<Forecast?>(null) }
    var isLoading by remember(stop) { mutableStateOf(true) }
    suspend fun load() {
        forecast = repository.forecast(stop.code, REFRESH_EVERY.dividedBy(2), TIMEOUT) ?: forecast
        isLoading = false
    }
    LaunchedEffect(stop) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                load()
                delay(REFRESH_EVERY.toMillis())
            }
        }
    }
    // The trams count down between refreshes.
    val now by produceState(Instant.now(), lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                value = Instant.now()
                delay(1_000)
            }
        }
    }

    val resources = LocalResources.current
    val shown = forecast
    if (shown == null && isLoading) {
        Waiting(stringResource(R.string.loading))
        return
    }

    ListScreen {
        item { StopHeader(stop) }
        if (shown == null) {
            item { Note(stringResource(R.string.no_times)) }
            item {
                ListButton(
                    stringResource(R.string.try_again),
                    onClick = {
                        isLoading = true
                        scope.launch { load() }
                    },
                    isMain = true,
                )
            }
        } else {
            if (shown.isStale(now)) {
                item { Note(stringResource(R.string.times_from, clockTime(shown.fetchedAt))) }
            }
            shown.disruption?.let { item { Note(it, MaterialTheme.colorScheme.error) } }
            for (direction in stop.directions.sortedByDescending { it == firstDirection }) {
                val trams = shown.upcoming(direction, now).take(MAX_TRAMS)
                val texts = DepartureTexts(resources, trams, stop.terminus(direction), now)
                val laterLines = texts.later?.lines().orEmpty()
                item { NextTram(texts) }
                items(laterLines.size) { LaterTrams(laterLines[it], isLast = it == laterLines.lastIndex) }
            }
        }
        for (favourite in favourites.filter { it.stopCode == stop.code }) {
            item {
                ListButton(
                    stringResource(R.string.edit_favourite),
                    onClick = { actions.editFavourite(favourite) },
                    secondaryText = favourite.description(stop),
                )
            }
        }
        item {
            ListButton(
                stringResource(R.string.add_favourite),
                onClick = { actions.addFavourite(stop) },
            )
        }
        item {
            ListButton(stringResource(R.string.favourites), onClick = actions.openFavourites)
        }
        item {
            ListButton(stringResource(R.string.all_stops), onClick = actions.openLines)
        }
        if (onUseLocation != null) {
            item {
                ListButton(stringResource(R.string.use_location), onClick = onUseLocation)
            }
        }
        item {
            ListButton(stringResource(R.string.privacy), onClick = actions.openPrivacy)
        }
        item {
            Note(
                stringResource(R.string.about, BuildConfig.VERSION_NAME),
                MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TransformingLazyColumnItemScope.StopHeader(stop: Stop) {
    Header {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(8.dp).background(stop.line.color, CircleShape))
            Text(stop.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Where a direction's trams go, and the wait for the next one, large. */
@Composable
private fun TransformingLazyColumnItemScope.NextTram(texts: DepartureTexts) {
    Column(
        Modifier.shrinkAtEdges(this).fillMaxWidth()
            .padding(bottom = if (texts.later == null) 8.dp else 0.dp)
            .clearAndSetSemantics { contentDescription = texts.description },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            texts.to,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        val wait = texts.wait
        if (wait == null) {
            Text(stringResource(R.string.no_trams), style = MaterialTheme.typography.bodyMedium)
        } else {
            Text(
                wait,
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
        texts.destination?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
    }
}

/**
 * A line of the trams after the next one. Each is an item of its own, so that it shrinks to fit when
 * it's at the bottom of a small round screen. [NextTram]'s description includes them.
 */
@Composable
private fun TransformingLazyColumnItemScope.LaterTrams(text: String, isLast: Boolean) {
    Text(
        text,
        Modifier.shrinkAtEdges(this).fillMaxWidth()
            .padding(bottom = if (isLast) 8.dp else 0.dp)
            .clearAndSetSemantics {},
        style = if (LocalConfiguration.current.screenWidthDp < LARGE_SCREEN_DP) {
            MaterialTheme.typography.bodySmall
        } else {
            MaterialTheme.typography.bodyMedium
        },
        textAlign = TextAlign.Center,
    )
}
