package com.drinkbird.nexttram.data

import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.time.Duration
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Transport Infrastructure Ireland's live forecasts, as XML for [LuasXml]. */
class LuasApi {

    private val client = OkHttpClient.Builder()
        .callTimeout(Duration.ofSeconds(10))
        // For a stop it doesn't know, the API redirects to an error page.
        .followRedirects(false)
        .build()

    suspend fun forecastXml(stopCode: String): String = suspendCancellableCoroutine { continuation ->
        val url = URL.newBuilder().addQueryParameter("stop", stopCode).build()
        val call = client.newCall(Request.Builder().url(url).build())
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) =
                continuation.resumeWithException(e)

            override fun onResponse(call: Call, response: Response) {
                val xml = try {
                    response.use {
                        if (it.code != 200) throw IOException("HTTP ${it.code}")
                        it.body.string()
                    }
                } catch (e: IOException) {
                    continuation.resumeWithException(e)
                    return
                }
                continuation.resume(xml)
            }
        })
    }

    private companion object {
        val URL = "https://luasforecasts.rpa.ie/xml/get.ashx?action=forecast&encrypt=false".toHttpUrl()
    }
}
