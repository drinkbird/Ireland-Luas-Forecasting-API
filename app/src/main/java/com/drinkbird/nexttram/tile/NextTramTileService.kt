package com.drinkbird.nexttram.tile

import android.content.ComponentName
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.LayoutElementBuilders.Column
import androidx.wear.protolayout.LayoutElementBuilders.Layout
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.LayoutElementBuilders.TEXT_OVERFLOW_ELLIPSIZE
import androidx.wear.protolayout.ModifiersBuilders.Clickable
import androidx.wear.protolayout.TimelineBuilders.TimeInterval
import androidx.wear.protolayout.TimelineBuilders.Timeline
import androidx.wear.protolayout.TimelineBuilders.TimelineEntry
import androidx.wear.protolayout.material3.ColorScheme
import androidx.wear.protolayout.material3.MaterialScope
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.material3.textEdgeButton
import androidx.wear.protolayout.modifiers.LayoutModifier
import androidx.wear.protolayout.modifiers.clickable
import androidx.wear.protolayout.modifiers.contentDescription
import androidx.wear.protolayout.modifiers.loadAction
import androidx.wear.protolayout.modifiers.padding
import androidx.wear.protolayout.types.LayoutColor
import androidx.wear.protolayout.types.argb
import androidx.wear.protolayout.types.layoutString
import androidx.wear.tiles.Material3TileService
import androidx.wear.tiles.RequestBuilders.TileRequest
import androidx.wear.tiles.TileBuilders.Tile
import com.drinkbird.nexttram.R
import com.drinkbird.nexttram.domain.DUBLIN
import com.drinkbird.nexttram.domain.Favourite
import com.drinkbird.nexttram.domain.Forecast
import com.drinkbird.nexttram.domain.Stop
import com.drinkbird.nexttram.domain.forTime
import com.drinkbird.nexttram.domain.terminus
import com.drinkbird.nexttram.nextTram
import com.drinkbird.nexttram.ui.DepartureTexts
import com.drinkbird.nexttram.ui.MAX_TRAMS
import com.drinkbird.nexttram.ui.MainActivity
import com.drinkbird.nexttram.ui.clockTime
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.Instant
import java.time.LocalTime

private val MAX_AGE = Duration.ofSeconds(30)
private val TIMEOUT = Duration.ofSeconds(3)
private val FRESHNESS = Duration.ofMinutes(1)

/**
 * The next trams of the favourite for this time of day.
 *
 * The tile is a timeline with a layout for each minute, so it counts down by itself: every tram of
 * a forecast is a whole number of minutes from when it was fetched.
 */
class NextTramTileService : Material3TileService(
    allowDynamicTheme = false,
    // As WatchTheme.
    defaultColorScheme = ColorScheme(
        primary = 0xFFFFB300.toInt().argb,
        onPrimary = 0xFF000000.toInt().argb,
        primaryContainer = 0xFF4A3500.toInt().argb,
        onPrimaryContainer = 0xFFFFDF9E.toInt().argb,
    ),
) {
    override suspend fun MaterialScope.tileResponse(requestParams: TileRequest): Tile {
        val app = nextTram
        val favourite = app.favourites.favourites.first().forTime(LocalTime.now(DUBLIN))
        val stop = app.stop(favourite?.stopCode)
        val timeline = Timeline.Builder()
        if (favourite == null || stop == null) {
            timeline.addTimelineEntry(entry(message(getString(R.string.tile_no_favourites), open(null))))
        } else {
            val forecast = app.forecasts.forecast(stop.code, MAX_AGE, TIMEOUT)
            if (forecast != null) {
                for (minute in 0 until Forecast.COUNT_DOWN_FOR.toMinutes()) {
                    val from = forecast.fetchedAt + Duration.ofMinutes(minute)
                    val until = from + Duration.ofMinutes(1)
                    timeline.addTimelineEntry(entry(departures(stop, favourite, forecast, from), from, until))
                }
            }
            // For when the timeline above has run out, or there's none.
            timeline.addTimelineEntry(entry(message(getString(R.string.no_times), open(favourite), stop)))
        }
        return Tile.Builder()
            .setTileTimeline(timeline.build())
            .setFreshnessIntervalMillis(FRESHNESS.toMillis())
            .build()
    }

    private fun MaterialScope.departures(
        stop: Stop, favourite: Favourite, forecast: Forecast, now: Instant,
    ): LayoutElement {
        val trams = forecast.upcoming(favourite.direction, now).take(MAX_TRAMS)
        val texts = DepartureTexts(resources, trams, stop.terminus(favourite.direction), now)
        val warning = forecast.disruption
            ?: getString(R.string.times_from, clockTime(forecast.fetchedAt)).takeIf { forecast.isStale(now) }
        return layout(stop.name, open(favourite)) {
            val lines = Column.Builder()
                .addContent(line(texts.to, Typography.BODY_MEDIUM, colorScheme.onSurfaceVariant))
            val wait = texts.wait
            if (wait == null) {
                lines.addContent(
                    line(getString(R.string.no_trams), Typography.TITLE_MEDIUM, description = texts.description),
                )
            } else {
                lines.addContent(
                    line(wait, Typography.NUMERAL_SMALL, colorScheme.primary, description = texts.description),
                )
            }
            texts.destination?.let { lines.addContent(line(it, Typography.TITLE_SMALL)) }
            if (warning != null) {
                lines.addContent(
                    line(warning, Typography.BODY_SMALL, colorScheme.error, maxLines = 2, description = warning),
                )
            } else if (texts.later != null) {
                // With a destination above, there's only room for one more tram.
                val later = if (texts.destination == null) texts.later else texts.later.lineSequence().first()
                lines.addContent(line(later, Typography.BODY_MEDIUM))
            }
            lines.build()
        }
    }

    private fun MaterialScope.message(message: String, onClick: Clickable, stop: Stop? = null) =
        layout(stop?.name ?: getString(R.string.app_name), onClick) {
            line(message, Typography.BODY_MEDIUM, maxLines = 4, description = message)
        }

    /** Screen readers only read text on a tile that has a [description]. */
    private fun MaterialScope.line(
        text: String,
        typography: Int,
        color: LayoutColor = colorScheme.onSurface,
        maxLines: Int = 1,
        description: String? = null,
    ) = text(
        text.layoutString,
        LayoutModifier.padding(horizontal = 8f, vertical = 0f)
            .let { if (description == null) it else it.contentDescription(description) },
        typography = typography,
        color = color,
        maxLines = maxLines,
        overflow = TEXT_OVERFLOW_ELLIPSIZE,
    )

    private fun MaterialScope.layout(
        title: String, onClick: Clickable, content: MaterialScope.() -> LayoutElement,
    ) = primaryLayout(
        titleSlot = { text(title.layoutString, maxLines = 1, overflow = TEXT_OVERFLOW_ELLIPSIZE) },
        mainSlot = content,
        bottomSlot = {
            textEdgeButton(onClick = clickable(loadAction(), id = "refresh")) {
                text(getString(R.string.refresh).layoutString)
            }
        },
        onClick = onClick,
    )

    /** Opens the app, on the favourite's stop if there's one. */
    private fun open(favourite: Favourite?): Clickable {
        val extras = favourite?.let {
            mapOf(
                MainActivity.EXTRA_STOP to ActionBuilders.stringExtra(it.stopCode),
                MainActivity.EXTRA_DIRECTION to ActionBuilders.stringExtra(it.direction.name),
            )
        }.orEmpty()
        val activity = ComponentName(this, MainActivity::class.java)
        return clickable(ActionBuilders.launchAction(activity, extras), id = "open")
    }

    private fun entry(layout: LayoutElement, from: Instant? = null, until: Instant? = null): TimelineEntry {
        val entry = TimelineEntry.Builder().setLayout(Layout.fromLayoutElement(layout))
        if (from != null && until != null) {
            entry.setValidity(
                TimeInterval.Builder()
                    .setStartMillis(from.toEpochMilli())
                    .setEndMillis(until.toEpochMilli())
                    .build(),
            )
        }
        return entry.build()
    }
}
