package com.drinkbird.nexttram.domain

import java.time.Duration
import java.time.Instant

/** A tram on its way, with when it's due as a clock time, so it counts down between fetches. */
data class Tram(val destination: String, val dueAt: Instant) {

    /**
     * Whole minutes until the tram, 0 when it's due. Rounded up, so a tram the feed just said is 6
     * minutes away doesn't read 5 a second later.
     */
    fun minutesUntil(now: Instant): Int {
        val seconds = Duration.between(now, dueAt).seconds
        return if (seconds <= 0) 0 else ((seconds + 59) / 60).toInt()
    }

    /** When to stop showing the tram: a little after it's due, while it's at the stop. */
    val goneAt: Instant get() = dueAt + DUE_FOR

    companion object {
        val DUE_FOR: Duration = Duration.ofSeconds(45)
    }
}

sealed interface DirectionForecast {
    data class Trams(val trams: List<Tram>) : DirectionForecast

    /** The stop has trams this way, but none is forecast: late at night, for one. */
    data object NoneForecast : DirectionForecast

    /** Trams never stop here this way. */
    data object NotServed : DirectionForecast
}

data class Forecast(
    val inbound: DirectionForecast,
    val outbound: DirectionForecast,
    /** What's wrong with the line, or null when it runs normally. */
    val disruption: String?,
    val fetchedAt: Instant,
) {
    operator fun get(direction: Direction): DirectionForecast =
        if (direction == Direction.INBOUND) inbound else outbound

    /** The trams this way that haven't left by [now]. */
    fun upcoming(direction: Direction, now: Instant): List<Tram> =
        (get(direction) as? DirectionForecast.Trams)?.trams.orEmpty().filter { it.goneAt > now }

    /** Too old to trust without saying how old it is. */
    fun isStale(now: Instant): Boolean = Duration.between(fetchedAt, now) > STALE_AFTER

    companion object {
        val STALE_AFTER: Duration = Duration.ofMinutes(10)

        /** How long the tile and the watch face go on counting down without a newer forecast. */
        val COUNT_DOWN_FOR: Duration = Duration.ofMinutes(30)
    }
}
