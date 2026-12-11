package com.drinkbird.nexttram

import com.drinkbird.nexttram.data.LuasXml
import com.drinkbird.nexttram.data.decodeFavourites
import com.drinkbird.nexttram.data.encodeFavourites
import com.drinkbird.nexttram.domain.DUBLIN
import com.drinkbird.nexttram.domain.Direction.INBOUND
import com.drinkbird.nexttram.domain.Direction.OUTBOUND
import com.drinkbird.nexttram.domain.DirectionForecast
import com.drinkbird.nexttram.domain.Favourite
import com.drinkbird.nexttram.domain.Forecast
import com.drinkbird.nexttram.domain.Position
import com.drinkbird.nexttram.domain.TimeOfDay.AFTERNOON
import com.drinkbird.nexttram.domain.TimeOfDay.ANY
import com.drinkbird.nexttram.domain.TimeOfDay.MORNING
import com.drinkbird.nexttram.domain.Tram
import com.drinkbird.nexttram.domain.forTime
import com.drinkbird.nexttram.domain.startingStop
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime

class DomainTest {
    private val fetched = Instant.parse("2026-12-11T08:00:00Z")
    private val stops = LuasXml.stops(File("src/main/res/raw/stops.xml").inputStream())

    private val toWork = Favourite("PHI", OUTBOUND, MORNING)
    private val toHome = Favourite("DAW", INBOUND, AFTERNOON)

    @Test fun `minutes round up and stop at 0`() {
        val tram = Tram("Broombridge", fetched.plusSeconds(360))
        assertEquals(6, tram.minutesUntil(fetched))
        assertEquals(6, tram.minutesUntil(fetched.plusSeconds(1)))
        assertEquals(6, tram.minutesUntil(fetched.plusSeconds(59)))
        assertEquals(5, tram.minutesUntil(fetched.plusSeconds(60)))
        assertEquals(1, tram.minutesUntil(fetched.plusSeconds(359)))
        assertEquals(0, tram.minutesUntil(fetched.plusSeconds(360)))
        assertEquals(0, tram.minutesUntil(fetched.plusSeconds(400)))
    }

    @Test fun `trams go once they have been due a while`() {
        val first = Tram("Broombridge", fetched)
        val second = Tram("Broombridge", fetched.plusSeconds(600))
        val forecast = Forecast(
            DirectionForecast.Trams(listOf(first, second)), DirectionForecast.NoneForecast, null, fetched,
        )
        assertEquals(listOf(first, second), forecast.upcoming(INBOUND, fetched.plusSeconds(30)))
        assertEquals(listOf(second), forecast.upcoming(INBOUND, fetched.plusSeconds(45)))
        assertEquals(emptyList<Tram>(), forecast.upcoming(INBOUND, fetched.plusSeconds(645)))
        assertEquals(emptyList<Tram>(), forecast.upcoming(OUTBOUND, fetched))
        assertFalse(forecast.isStale(fetched.plusSeconds(600)))
        assertTrue(forecast.isStale(fetched.plusSeconds(601)))
    }

    @Test fun `the favourite follows the time of day`() {
        val favourites = listOf(toHome, toWork)
        assertEquals(toWork, favourites.forTime(LocalTime.of(4, 0)))
        assertEquals(toWork, favourites.forTime(LocalTime.of(11, 59)))
        assertEquals(toHome, favourites.forTime(LocalTime.NOON))
        // The last trams are after midnight.
        assertEquals(toHome, favourites.forTime(LocalTime.of(0, 30)))
        assertNull(emptyList<Favourite>().forTime(LocalTime.NOON))
    }

    @Test fun `a favourite for now comes before one for any time, and something before nothing`() {
        val any = Favourite("STS", INBOUND, ANY)
        assertEquals(toWork, listOf(any, toWork).forTime(LocalTime.of(8, 0)))
        assertEquals(any, listOf(toWork, any).forTime(LocalTime.of(18, 0)))
        assertEquals(toWork, listOf(toWork).forTime(LocalTime.of(18, 0)))
    }

    @Test fun `Dublin's local time follows summer time`() {
        // 11:30 UTC is still the morning in winter, but 12:30 in summer.
        fun at(instant: String) = LocalDateTime.ofInstant(Instant.parse(instant), DUBLIN).toLocalTime()
        assertEquals(toWork, listOf(toWork, toHome).forTime(at("2026-12-11T11:30:00Z")))
        assertEquals(toHome, listOf(toWork, toHome).forTime(at("2026-07-11T11:30:00Z")))
    }

    @Test fun `opens on a favourite within a walk, with its direction`() {
        val nearPhibsborough = Position(53.3610, -6.2780)
        val start = startingStop(nearPhibsborough, listOf(toHome, toWork), stops, LocalTime.of(18, 0))!!
        assertEquals("PHI", start.stop.code)
        assertEquals(OUTBOUND, start.direction)
    }

    @Test fun `opens on the nearest stop when no favourite is near`() {
        val start = startingStop(Position(53.2875, -6.3745), listOf(toWork), stops, LocalTime.of(8, 0))!!
        assertEquals("TAL", start.stop.code)
        assertNull(start.direction)
    }

    @Test fun `away from the Luas, or without a position, opens on the favourite for now`() {
        val cork = Position(51.8985, -8.4756)
        for (position in listOf(cork, null)) {
            val start = startingStop(position, listOf(toWork, toHome), stops, LocalTime.of(18, 0))!!
            assertEquals("DAW", start.stop.code)
            assertNull(startingStop(position, emptyList(), stops, LocalTime.of(18, 0)))
        }
    }

    @Test fun `favourites survive being stored`() {
        val favourites = listOf(toWork, toHome, Favourite("STS", INBOUND))
        assertEquals(favourites, decodeFavourites(encodeFavourites(favourites)))
        assertEquals(listOf(toWork), decodeFavourites("PHI OUTBOUND MORNING\nPHI SIDEWAYS ANY\n\njunk"))
    }
}
