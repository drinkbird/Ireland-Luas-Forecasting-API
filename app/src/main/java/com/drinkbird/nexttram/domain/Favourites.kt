package com.drinkbird.nexttram.domain

import java.time.LocalTime
import java.time.ZoneId

/** The trams' time zone, whatever the watch's is. */
val DUBLIN: ZoneId = ZoneId.of("Europe/Dublin")

/** The part of the day a favourite is for. */
enum class TimeOfDay {
    ANY, MORNING, AFTERNOON;

    fun includes(time: LocalTime): Boolean = when (this) {
        ANY -> true
        MORNING -> time >= DAY_START && time < NOON
        // Up to the last trams, after midnight.
        AFTERNOON -> time >= NOON || time < DAY_START
    }

    private companion object {
        // Between the last trams and the first.
        val DAY_START: LocalTime = LocalTime.of(4, 0)
        val NOON: LocalTime = LocalTime.NOON
    }
}

data class Favourite(
    val stopCode: String,
    val direction: Direction,
    val time: TimeOfDay = TimeOfDay.ANY,
)

/**
 * The favourite for this time of day: one set for this part of it before one for any time, then the
 * first in the list. If none is for now, the first.
 */
fun List<Favourite>.forTime(time: LocalTime): Favourite? =
    firstOrNull { it.time != TimeOfDay.ANY && it.time.includes(time) }
        ?: firstOrNull { it.time == TimeOfDay.ANY }
        ?: firstOrNull()
