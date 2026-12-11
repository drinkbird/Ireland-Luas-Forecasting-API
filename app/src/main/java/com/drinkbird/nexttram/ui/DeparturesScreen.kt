package com.drinkbird.nexttram.ui

import android.content.res.Resources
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
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.drinkbird.nexttram.R
import com.drinkbird.nexttram.domain.DUBLIN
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
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val REFRESH_EVERY = Duration.ofSeconds(30)
private val TIMEOUT = Duration.ofSeconds(10)
private const val MAX_TRAMS = 3

/** Where the buttons below the departures go. */
class DeparturesActions(
    val addFavourite: (Stop) -> Unit,
    val editFavourite: (Favourite) -> Unit,
    val openFavourites: () -> Unit,
    val openLines: () -> Unit,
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
                item { DirectionBlock(stop.terminus(direction), shown.upcoming(direction, now), now) }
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
            Note(stringResource(R.string.about), MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StopHeader(stop: Stop) {
    ListHeader {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(Modifier.size(8.dp).background(stop.line.color, CircleShape))
            Text(stop.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** The trams one way: the wait for the next one, large, and the ones after it on a line. */
@Composable
private fun DirectionBlock(terminus: String, upcoming: List<Tram>, now: Instant) {
    val trams = upcoming.take(MAX_TRAMS)
    val resources = LocalResources.current
    val to = stringResource(R.string.to_terminus, terminus)
    val none = stringResource(R.string.no_trams)
    val description = trams
        .joinToString { tramDescription(resources, it.destination, it.minutesUntil(now)) }
        .ifEmpty { none }
    Column(
        Modifier.fillMaxWidth().padding(bottom = 8.dp)
            .clearAndSetSemantics { contentDescription = "$to: $description" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            to,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        val next = trams.firstOrNull()
        if (next == null) {
            Text(none, style = MaterialTheme.typography.bodyMedium)
            return@Column
        }
        Text(
            waitText(resources, next.minutesUntil(now)),
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
        )
        // Some trams stop short, and the Red Line has branches.
        val sameEnd = trams.all { it.destination == terminus }
        if (!sameEnd) Text(next.destination, style = MaterialTheme.typography.titleMedium)
        val later = trams.drop(1)
        if (later.isNotEmpty()) {
            Text(
                stringResource(R.string.then, laterText(resources, later, now, withEnds = !sameEnd)),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** "19, 31 min", or "16 min Tallaght" and "25 min Saggart" on lines of their own. */
private fun laterText(resources: Resources, trams: List<Tram>, now: Instant, withEnds: Boolean) =
    if (withEnds) {
        trams.joinToString("
") { "${waitText(resources, it.minutesUntil(now))} ${it.destination}" }
    } else {
        val minutes = trams.map { it.minutesUntil(now) }
        (minutes.dropLast(1).map(Int::toString) + waitText(resources, minutes.last())).joinToString()
    }

fun waitText(resources: Resources, minutes: Int): String =
    if (minutes == 0) resources.getString(R.string.due)
    else resources.getString(R.string.minutes_short, minutes)

/** For screen readers: "Broombridge, 6 minutes". */
fun tramDescription(resources: Resources, destination: String, minutes: Int): String =
    if (minutes == 0) resources.getString(R.string.tram_due_description, destination)
    else resources.getQuantityString(R.plurals.tram_description, minutes, minutes, destination)

fun clockTime(instant: Instant): String =
    DateTimeFormatter.ofPattern("HH:mm").withZone(DUBLIN).format(instant)
