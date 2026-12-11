package com.drinkbird.nexttram.data

import com.drinkbird.nexttram.domain.Forecast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

/**
 * Each stop's latest forecast, shared by the app, the tile and the complication. Kept in files, as
 * the system stops the app's process between them.
 */
class ForecastRepository(
    private val directory: File,
    private val fetchXml: suspend (stopCode: String) -> String,
    private val now: () -> Instant = Instant::now,
) {
    private val locks = ConcurrentHashMap<String, Mutex>()

    /**
     * The stop's forecast, fetched if the one kept is older than [maxAge]. If that fails or takes
     * longer than [timeout], the one kept, however old: check [Forecast.isStale]. Null when there's
     * none.
     */
    suspend fun forecast(stopCode: String, maxAge: Duration, timeout: Duration): Forecast? =
        locks.getOrPut(stopCode) { Mutex() }.withLock {
            val kept = cached(stopCode)
            // A kept forecast from the future means that the watch's clock was put back.
            if (kept != null && Duration.between(kept.fetchedAt, now()) in Duration.ZERO..maxAge) {
                return kept
            }
            withTimeoutOrNull(timeout.toMillis()) { fetch(stopCode) } ?: kept
        }

    suspend fun cached(stopCode: String): Forecast? = withContext(Dispatchers.IO) {
        try {
            val (time, xml) = file(stopCode).readText().split('\n', limit = 2)
            LuasXml.forecast(xml, Instant.ofEpochMilli(time.toLong()))
        } catch (_: IOException) {
            null
        } catch (_: RuntimeException) {
            // Cut short, or from another version of the app.
            null
        }
    }

    private suspend fun fetch(stopCode: String): Forecast? = try {
        val xml = fetchXml(stopCode)
        val fetchedAt = now()
        val forecast = LuasXml.forecast(xml, fetchedAt)
        withContext(Dispatchers.IO) {
            directory.mkdirs()
            file(stopCode).writeText("${fetchedAt.toEpochMilli()}\n$xml")
        }
        forecast
    } catch (_: IOException) {
        null
    }

    private fun file(stopCode: String) = File(directory, "forecast-$stopCode.xml")
}
