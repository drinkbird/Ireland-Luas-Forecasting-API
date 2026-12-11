package com.drinkbird.nexttram.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.Text
import com.drinkbird.nexttram.R
import com.drinkbird.nexttram.domain.Line
import com.drinkbird.nexttram.domain.Stop
import com.drinkbird.nexttram.nextTram

private val Line.label get() = if (this == Line.RED) R.string.red_line else R.string.green_line

@Composable
fun LinesScreen(onLine: (Line) -> Unit) {
    ListScreen {
        item { ListHeader { Text(stringResource(R.string.all_stops)) } }
        for (line in Line.entries) {
            item {
                ListButton(
                    stringResource(line.label),
                    onClick = { onLine(line) },
                    textColor = line.color,
                )
            }
        }
    }
}

/** A line's stops, in the order the trams pass them. */
@Composable
fun StopsScreen(line: Line, onStop: (Stop) -> Unit) {
    val stops = LocalContext.current.nextTram.stops.filter { it.line == line }
    ListScreen {
        item { ListHeader { Text(stringResource(line.label), color = line.color) } }
        items(stops.size, key = { stops[it].code }) { index ->
            ListButton(stops[index].name, onClick = { onStop(stops[index]) })
        }
    }
}
