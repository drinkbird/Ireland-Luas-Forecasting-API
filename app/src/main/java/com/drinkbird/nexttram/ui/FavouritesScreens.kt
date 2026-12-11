package com.drinkbird.nexttram.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.RadioButton
import androidx.wear.compose.material3.Text
import com.drinkbird.nexttram.R
import com.drinkbird.nexttram.domain.Direction
import com.drinkbird.nexttram.domain.Favourite
import com.drinkbird.nexttram.domain.Stop
import com.drinkbird.nexttram.domain.TimeOfDay
import com.drinkbird.nexttram.domain.directions
import com.drinkbird.nexttram.domain.terminus
import com.drinkbird.nexttram.nextTram
import kotlinx.coroutines.launch

private val TimeOfDay.label
    get() = when (this) {
        TimeOfDay.ANY -> R.string.any_time
        TimeOfDay.MORNING -> R.string.mornings
        TimeOfDay.AFTERNOON -> R.string.afternoons
    }

/** "to Broombridge · Mornings" */
@Composable
fun Favourite.description(stop: Stop): String {
    val to = stringResource(R.string.to_terminus, stop.terminus(direction))
    return if (time == TimeOfDay.ANY) to else "$to · ${stringResource(time.label)}"
}

fun favouriteOf(stop: Stop, direction: String?, time: String?): Favourite? {
    return Favourite(
        stop.code,
        Direction.entries.find { it.name == direction } ?: return null,
        TimeOfDay.entries.find { it.name == time } ?: return null,
    )
}

@Composable
fun FavouritesScreen(onFavourite: (Favourite) -> Unit, onAllStops: () -> Unit) {
    val app = LocalContext.current.nextTram
    val favourites by app.favourites.favourites.collectAsStateWithLifecycle(initialValue = null)
    val shown = favourites ?: return
    ListScreen {
        item { ListHeader { Text(stringResource(R.string.favourites)) } }
        if (shown.isEmpty()) item { Note(stringResource(R.string.no_favourites)) }
        for (favourite in shown) {
            val stop = app.stop(favourite.stopCode) ?: continue
            item {
                ListButton(
                    stop.name,
                    onClick = { onFavourite(favourite) },
                    secondaryText = favourite.description(stop),
                )
            }
        }
        item {
            ListButton(stringResource(R.string.choose_stop), onClick = onAllStops, isMain = true)
        }
    }
}

/** Adds a favourite for the stop, or changes [editing]. */
@Composable
fun EditFavouriteScreen(stop: Stop, editing: Favourite?, onDone: () -> Unit) {
    val app = LocalContext.current.nextTram
    val scope = rememberCoroutineScope()
    var direction by rememberSaveable { mutableStateOf(editing?.direction ?: stop.directions.first()) }
    var time by rememberSaveable { mutableStateOf(editing?.time ?: TimeOfDay.ANY) }
    var isDone by remember { mutableStateOf(false) }
    fun finish(change: (List<Favourite>) -> List<Favourite>) {
        if (isDone) return
        isDone = true
        scope.launch {
            app.favourites.update(change)
            app.onFavouritesChanged()
            onDone()
        }
    }

    ListScreen {
        item { ListHeader { Text(stop.name) } }
        // At a one-way stop there's nothing to choose.
        if (stop.directions.size > 1) {
            for (option in stop.directions) {
                item {
                    RadioButton(
                        selected = direction == option,
                        onSelect = { direction = option },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.to_terminus, stop.terminus(option))) },
                    )
                }
            }
        }
        item { ListHeader { Text(stringResource(R.string.when_to_show)) } }
        for (option in TimeOfDay.entries) {
            item {
                RadioButton(
                    selected = time == option,
                    onSelect = { time = option },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(option.label)) },
                    secondaryLabel = if (option == TimeOfDay.AFTERNOON) {
                        { Text(stringResource(R.string.afternoons_detail)) }
                    } else {
                        null
                    },
                )
            }
        }
        item {
            ListButton(
                stringResource(R.string.save),
                onClick = {
                    val saved = Favourite(stop.code, direction, time)
                    finish { all ->
                        if (editing == null) all + saved
                        else all.map { if (it == editing) saved else it }
                    }
                },
                isMain = true,
            )
        }
        if (editing != null) {
            item {
                ListButton(
                    stringResource(R.string.show_first),
                    onClick = { finish { all -> listOf(editing) + (all - editing) } },
                )
            }
            item {
                ListButton(stringResource(R.string.remove), onClick = { finish { it - editing } })
            }
        }
    }
}
