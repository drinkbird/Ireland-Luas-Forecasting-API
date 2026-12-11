package com.drinkbird.nexttram.complication

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationText
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.CountDownTimeReference
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.MonochromaticImage
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.data.TimeDifferenceComplicationText
import androidx.wear.watchface.complications.data.TimeDifferenceStyle
import androidx.wear.watchface.complications.datasource.ComplicationDataTimeline
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingTimelineComplicationDataSourceService
import androidx.wear.watchface.complications.datasource.TimeInterval
import androidx.wear.watchface.complications.datasource.TimelineEntry
import com.drinkbird.nexttram.R
import com.drinkbird.nexttram.domain.DUBLIN
import com.drinkbird.nexttram.domain.Favourite
import com.drinkbird.nexttram.domain.Forecast
import com.drinkbird.nexttram.domain.Tram
import com.drinkbird.nexttram.domain.forTime
import com.drinkbird.nexttram.nextTram
import com.drinkbird.nexttram.ui.MainActivity
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

private val MAX_AGE = Duration.ofMinutes(1)
private val TIMEOUT = Duration.ofSeconds(10)

// No trams, so nothing to fetch.
private val NIGHT = LocalTime.of(2, 0)..LocalTime.of(5, 0)

/**
 * The wait for the next tram of the favourite for this time of day, on the watch face.
 *
 * The watch face counts down by itself, and goes on to the following tram when one has left: the
 * data has an entry for each.
 */
class NextTramComplicationService : SuspendingTimelineComplicationDataSourceService() {

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationDataTimeline? {
        val type = request.complicationType
        val time = LocalTime.now(DUBLIN)
        val favourite = nextTram.favourites.favourites.first().forTime(time)
        val stop = nextTram.stop(favourite?.stopCode)
        if (favourite == null || stop == null) {
            return ComplicationDataTimeline(
                empty(type, getString(R.string.choose_stop), null) ?: return null, emptyList(),
            )
        }
        val forecast = if (time in NIGHT) {
            nextTram.forecasts.cached(stop.code)
        } else {
            nextTram.forecasts.forecast(stop.code, MAX_AGE, TIMEOUT)
        }
        val entries = forecast?.let { entries(type, it, favourite, stop.name) }.orEmpty()
        return ComplicationDataTimeline(empty(type, stop.name, favourite) ?: return null, entries)
    }

    private fun entries(
        type: ComplicationType, forecast: Forecast, favourite: Favourite, stopName: String,
    ): List<TimelineEntry> {
        val end = forecast.fetchedAt + Forecast.COUNT_DOWN_FOR
        var from = forecast.fetchedAt
        return forecast.upcoming(favourite.direction, from).mapNotNull { tram ->
            val until = minOf(tram.goneAt, end)
            if (until <= from) return@mapNotNull null
            val data = data(type, wait(tram), stopName, tram.destination, favourite) ?: return@mapNotNull null
            TimelineEntry(TimeInterval(from, until), data).also { from = until }
        }
    }

    /** "6m", counting down to "Now". */
    private fun wait(tram: Tram): TimeDifferenceComplicationText.Builder {
        // Watch faces redraw it when the clock's minute changes, so that's when it has to change.
        val dueAt = tram.dueAt.truncatedTo(ChronoUnit.MINUTES)
        return TimeDifferenceComplicationText.Builder(
            TimeDifferenceStyle.SHORT_DUAL_UNIT, CountDownTimeReference(dueAt),
        ).setDisplayAsNow(true).setMinimumTimeUnit(TimeUnit.MINUTES)
    }

    private fun data(
        type: ComplicationType,
        wait: TimeDifferenceComplicationText.Builder,
        stopName: String,
        destination: String,
        favourite: Favourite,
    ): ComplicationData? {
        val description = getString(R.string.complication_description, destination)
        return when (type) {
            ComplicationType.SHORT_TEXT -> shortText(wait.build(), description, favourite)
            ComplicationType.LONG_TEXT ->
                longText(wait.setText("^1 · $destination").build(), stopName, description, favourite)
            else -> null
        }
    }

    /** When there's no tram to show. */
    private fun empty(type: ComplicationType, title: String, favourite: Favourite?): ComplicationData? {
        val description = getString(R.string.no_trams)
        return when (type) {
            ComplicationType.SHORT_TEXT -> shortText(plain("--"), description, favourite)
            ComplicationType.LONG_TEXT ->
                longText(plain(if (favourite == null) title else description), title, description, favourite)
            else -> null
        }
    }

    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        val description = getString(R.string.complication_description, "Broombridge")
        return when (type) {
            ComplicationType.SHORT_TEXT -> shortText(plain("6m"), description, null)
            ComplicationType.LONG_TEXT ->
                longText(plain("6m · Broombridge"), "Phibsborough", description, null)
            else -> null
        }
    }

    private fun shortText(text: ComplicationText, description: String, favourite: Favourite?) =
        ShortTextComplicationData.Builder(text, plain(description))
            .setMonochromaticImage(icon())
            .setTapAction(open(favourite))
            .build()

    private fun longText(text: ComplicationText, title: String, description: String, favourite: Favourite?) =
        LongTextComplicationData.Builder(text, plain(description))
            .setTitle(plain(title))
            .setMonochromaticImage(icon())
            .setTapAction(open(favourite))
            .build()

    private fun plain(text: String) = PlainComplicationText.Builder(text).build()

    private fun icon() =
        MonochromaticImage.Builder(Icon.createWithResource(this, R.drawable.ic_tram)).build()

    private fun open(favourite: Favourite?): PendingIntent {
        val intent = if (favourite == null) {
            Intent(this, MainActivity::class.java)
        } else {
            MainActivity.intent(this, favourite.stopCode, favourite.direction)
        }
        // The extras alone don't tell two pending intents apart; the request code does.
        return PendingIntent.getActivity(
            this, favourite.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
