package com.drinkbird.nexttram.data

import com.drinkbird.nexttram.domain.Direction
import com.drinkbird.nexttram.domain.DirectionForecast
import com.drinkbird.nexttram.domain.Forecast
import com.drinkbird.nexttram.domain.Line
import com.drinkbird.nexttram.domain.Stop
import com.drinkbird.nexttram.domain.Tram
import org.w3c.dom.Element
import java.io.IOException
import java.io.InputStream
import java.time.Instant
import javax.xml.parsers.DocumentBuilderFactory

/** Reads the Luas forecasting API's XML (data.gov.ie, "Luas Forecasting API"). */
object LuasXml {

    /** @throws IOException when it isn't a forecast */
    fun forecast(xml: String, fetchedAt: Instant): Forecast {
        val root = parse(xml.byteInputStream(), "stopInfo")
        val directions = root.children("direction").associateBy { it.getAttribute("name") }
        return Forecast(
            inbound = direction(directions["Inbound"], fetchedAt),
            outbound = direction(directions["Outbound"], fetchedAt),
            disruption = root.children("message").firstOrNull()?.textContent?.trim()
                ?.takeUnless { it.isEmpty() || it.contains("operating normally", ignoreCase = true) },
            fetchedAt = fetchedAt,
        )
    }

    fun stops(xml: InputStream): List<Stop> =
        parse(xml, "stops").children("line").flatMap { line ->
            val colour = if (line.getAttribute("name").contains("Red")) Line.RED else Line.GREEN
            line.children("stop").map {
                Stop(
                    code = it.getAttribute("abrev"),
                    // "O'Connell - GPO", "Mayor Square - NCI": shorter without the dash.
                    name = it.textContent.trim().replace(" - ", " "),
                    line = colour,
                    latitude = it.getAttribute("lat").toDouble(),
                    longitude = it.getAttribute("long").toDouble(),
                )
            }
        }

    private fun direction(element: Element?, fetchedAt: Instant): DirectionForecast {
        val entries = element?.children("tram").orEmpty()
        val trams = entries.mapNotNull { entry ->
            // Without minutes it isn't a tram, but a note in the destination's place: "No trams
            // forecast", "No Northbound Service".
            val minutes = when (val due = entry.getAttribute("dueMins").trim()) {
                "DUE" -> 0L
                else -> due.toLongOrNull()
            }
            minutes?.let {
                Tram(entry.getAttribute("destination").trim(), fetchedAt.plusSeconds(it * 60))
            }
        }
        return when {
            trams.isNotEmpty() -> DirectionForecast.Trams(trams.sortedBy { it.dueAt })
            entries.any { it.getAttribute("destination").endsWith("bound Service") } ->
                DirectionForecast.NotServed
            else -> DirectionForecast.NoneForecast
        }
    }

    private fun parse(xml: InputStream, rootName: String): Element {
        val root = try {
            DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xml).documentElement
        } catch (e: Exception) {
            throw IOException("Not XML", e)
        }
        if (root.tagName != rootName) throw IOException("Expected $rootName, got ${root.tagName}")
        return root
    }

    private fun Element.children(name: String): List<Element> =
        (0 until childNodes.length).map { childNodes.item(it) }
            .filterIsInstance<Element>().filter { it.tagName == name }
}
