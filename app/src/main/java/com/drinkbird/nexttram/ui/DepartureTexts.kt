package com.drinkbird.nexttram.ui

import android.content.res.Resources
import com.drinkbird.nexttram.R
import com.drinkbird.nexttram.domain.DUBLIN
import com.drinkbird.nexttram.domain.Tram
import java.time.Instant
import java.time.format.DateTimeFormatter

/** How many trams to show in one direction, in the app and on the tile. */
const val MAX_TRAMS = 3

/** What the app and the tile say about the trams one way. */
class DepartureTexts(
    private val resources: Resources,
    private val trams: List<Tram>,
    private val terminus: String,
    private val now: Instant,
) {
    /** Some trams stop short, and the Red Line has branches. */
    private val hasOtherEnds = trams.any { it.destination != terminus }

    val to: String = resources.getString(R.string.to_terminus, terminus)

    /** "6 min", or null when there are no trams. */
    val wait: String? = trams.firstOrNull()?.let { wait(it) }

    /** Where the next tram goes, if [to] doesn't say it. */
    val destination: String? = trams.firstOrNull()?.destination?.takeIf { hasOtherEnds }

    /**
     * The trams after the next one: "then 19, 31 min", or "then 16 min Tallaght" and "25 min
     * Saggart" on lines of their own.
     */
    val later: String? = trams.drop(1).takeIf { it.isNotEmpty() }?.let { later ->
        val text = if (hasOtherEnds) {
            later.joinToString("\n") { "${wait(it)} ${it.destination}" }
        } else {
            val first = later.dropLast(1).map { it.minutesUntil(now).toString() }
            (first + wait(later.last())).joinToString()
        }
        resources.getString(R.string.then, text)
    }

    /** For screen readers: "to Broombridge: 6 minutes, 19 minutes", with destinations that differ. */
    val description: String = "$to: " + trams.joinToString {
        val minutes = it.minutesUntil(now)
        val wait = if (minutes == 0) resources.getString(R.string.due_description)
        else resources.getQuantityString(R.plurals.wait_description, minutes, minutes)
        if (hasOtherEnds) "$wait ${it.destination}" else wait
    }.ifEmpty { resources.getString(R.string.no_trams) }

    private fun wait(tram: Tram): String {
        val minutes = tram.minutesUntil(now)
        return if (minutes == 0) resources.getString(R.string.due)
        else resources.getString(R.string.minutes_short, minutes)
    }
}

fun clockTime(instant: Instant): String =
    DateTimeFormatter.ofPattern("HH:mm").withZone(DUBLIN).format(instant)
