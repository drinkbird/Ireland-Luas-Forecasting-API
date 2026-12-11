package com.drinkbird.nexttram.domain

import java.time.LocalTime
import kotlin.math.cos
import kotlin.math.hypot

data class Position(val latitude: Double, val longitude: Double)

/** Metres from here to the stop. Flat-earth distance, which is plenty within Dublin. */
fun Position.distanceTo(stop: Stop): Double {
    val metresPerDegree = 111_320.0
    val north = (stop.latitude - latitude) * metresPerDegree
    val east = (stop.longitude - longitude) * metresPerDegree * cos(Math.toRadians(latitude))
    return hypot(north, east)
}

/** The stop to open the app on, and the direction to show first, if one is preferred. */
data class StartingStop(val stop: Stop, val direction: Direction?)

private const val FAVOURITE_WITHIN_METRES = 800.0
private const val NEAREST_WITHIN_METRES = 5_000.0

/**
 * The nearest favourite within a walk; otherwise the nearest stop, if you're around the Luas at
 * all; otherwise the favourite for this time of day. Null when there's nothing to go on.
 */
fun startingStop(
    position: Position?,
    favourites: List<Favourite>,
    stops: List<Stop>,
    time: LocalTime,
): StartingStop? {
    val byCode = stops.associateBy { it.code }
    if (position != null) {
        val nearestFavourite = favourites.mapNotNull { byCode[it.stopCode] }
            .minByOrNull { position.distanceTo(it) }
            ?.takeIf { position.distanceTo(it) <= FAVOURITE_WITHIN_METRES }
        if (nearestFavourite != null) {
            return StartingStop(
                nearestFavourite,
                favourites.filter { it.stopCode == nearestFavourite.code }.forTime(time)?.direction,
            )
        }
        stops.minByOrNull { position.distanceTo(it) }
            ?.takeIf { position.distanceTo(it) <= NEAREST_WITHIN_METRES }
            ?.let { return StartingStop(it, null) }
    }
    return favourites.forTime(time)?.let { favourite ->
        byCode[favourite.stopCode]?.let { StartingStop(it, favourite.direction) }
    }
}
