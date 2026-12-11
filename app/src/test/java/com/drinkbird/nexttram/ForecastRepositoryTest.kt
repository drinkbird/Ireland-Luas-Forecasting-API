package com.drinkbird.nexttram

import com.drinkbird.nexttram.data.ForecastRepository
import com.drinkbird.nexttram.domain.Direction.INBOUND
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException
import java.time.Duration
import java.time.Instant

class ForecastRepositoryTest {
    @get:Rule val folder = TemporaryFolder()

    private var now = Instant.parse("2026-12-11T00:42:00Z")
    private var fetches = 0
    private var answer: suspend () -> String = { javaClass.getResource("/SAN.xml")!!.readText() }

    private fun repository() =
        ForecastRepository(folder.root, { fetches++; answer() }, { now })

    private fun ForecastRepository.get() =
        runBlocking { forecast("SAN", maxAge = Duration.ofSeconds(30), timeout = Duration.ofMillis(200)) }

    @Test fun `a recent forecast isn't fetched again, even by a new process`() {
        repository().get()
        now += Duration.ofSeconds(30)
        assertEquals(1, repository().get()!!.upcoming(INBOUND, now).size)
        assertEquals(1, fetches)
        now += Duration.ofSeconds(1)
        repository().get()
        assertEquals(2, fetches)
    }

    @Test fun `when fetching fails or hangs, the old forecast counts down`() {
        repository().get()
        now += Duration.ofMinutes(5)
        val failures = listOf<suspend () -> String>(
            { throw IOException("offline") }, { "<html/>" }, { awaitCancellation() },
        )
        for (failure in failures) {
            answer = failure
            assertEquals(10, repository().get()!!.upcoming(INBOUND, now).single().minutesUntil(now))
        }
        assertEquals(4, fetches)
    }

    @Test fun `nothing when there never was one`() {
        answer = { throw IOException("offline") }
        assertNull(repository().get())
    }

    @Test fun `a damaged file is fetched again`() {
        folder.newFile("forecast-SAN.xml").writeText("12")
        assertEquals(1, repository().get()!!.upcoming(INBOUND, now).size)
    }

    @Test fun `putting the clock back fetches again`() {
        repository().get()
        now -= Duration.ofHours(1)
        repository().get()
        assertEquals(2, fetches)
    }
}
