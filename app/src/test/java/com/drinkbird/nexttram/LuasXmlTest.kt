package com.drinkbird.nexttram

import com.drinkbird.nexttram.data.LuasXml
import com.drinkbird.nexttram.domain.Direction
import com.drinkbird.nexttram.domain.Direction.INBOUND
import com.drinkbird.nexttram.domain.Direction.OUTBOUND
import com.drinkbird.nexttram.domain.DirectionForecast
import com.drinkbird.nexttram.domain.DirectionForecast.NoneForecast
import com.drinkbird.nexttram.domain.DirectionForecast.NotServed
import com.drinkbird.nexttram.domain.Line
import com.drinkbird.nexttram.domain.directions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.time.Instant

/** The XML files are the API's own answers, saved on 11 December 2026. */
class LuasXmlTest {
    private val now = Instant.parse("2026-12-11T00:42:00Z")

    private fun forecast(stop: String) =
        LuasXml.forecast(javaClass.getResource("/$stop.xml")!!.readText(), now)

    private fun minutes(forecast: DirectionForecast) =
        (forecast as DirectionForecast.Trams).trams.map { it.destination to it.minutesUntil(now) }

    @Test fun `trams keep their minutes and destinations`() {
        assertEquals(
            listOf("Tallaght" to 5, "Tallaght" to 16, "Saggart" to 25, "Tallaght" to 34),
            minutes(forecast("BEL").outbound),
        )
    }

    @Test fun `DUE is 0 minutes`() {
        assertEquals(
            listOf("Broombridge" to 0, "Broombridge" to 18), minutes(forecast("PHI").inbound),
        )
    }

    @Test fun `no trams forecast is not a tram`() {
        assertEquals(NoneForecast, forecast("TAL").inbound)
        assertEquals(NoneForecast, forecast("PHI").outbound)
    }

    @Test fun `one-way stops say which way isn't served`() {
        assertEquals(NotServed, forecast("PAR").inbound)
        assertEquals(NoneForecast, forecast("PAR").outbound)
        for (stop in listOf("OUP", "WES", "OGP")) assertEquals(stop, NotServed, forecast(stop).outbound)
    }

    @Test fun `only a message about a problem is a disruption`() {
        assertNull(forecast("PHI").disruption)
        val xml = javaClass.getResource("/PHI.xml")!!.readText()
            .replace("Green Line services operating normally", "No service Broombridge - Parnell")
        assertEquals("No service Broombridge - Parnell", LuasXml.forecast(xml, now).disruption)
    }

    @Test fun `anything else is an IOException`() {
        for (answer in listOf("", "<html><body>Object moved</body></html>", "<stopInfo><dir")) {
            assertThrows(answer, IOException::class.java) { LuasXml.forecast(answer, now) }
        }
    }

    @Test fun `the bundled stops are complete`() {
        val stops = LuasXml.stops(File("src/main/res/raw/stops.xml").inputStream())
        assertEquals(67, stops.size)
        assertEquals(67, stops.map { it.code }.toSet().size)
        assertEquals(32, stops.count { it.line == Line.RED })
        assertEquals("Busáras", stops.single { it.code == "BUS" }.name)
        assertEquals("O'Connell GPO", stops.single { it.code == "OGP" }.name)
        assertTrue(stops.all { it.latitude in 53.2..53.4 && it.longitude in -6.5..-6.1 })
    }

    @Test fun `stops know their directions as the API does`() {
        val stops = LuasXml.stops(File("src/main/res/raw/stops.xml").inputStream())
        fun directions(code: String): List<Direction> = stops.single { it.code == code }.directions
        for (stop in listOf("PAR", "OUP", "WES", "OGP", "PHI", "DOM", "DAW")) {
            val served = Direction.entries.filter { forecast(stop)[it] != NotServed }
            assertEquals(stop, served, directions(stop))
        }
        assertEquals(listOf(OUTBOUND), directions("BRO"))
        assertEquals(listOf(INBOUND), directions("SAG"))
    }
}
