package com.drinkbird.nexttram

import android.app.Application
import android.content.Context
import com.drinkbird.nexttram.data.FavouritesStore
import com.drinkbird.nexttram.data.ForecastRepository
import com.drinkbird.nexttram.data.LuasApi
import com.drinkbird.nexttram.data.LuasXml
import com.drinkbird.nexttram.domain.Stop
import java.io.File

/** What the app, the tile and the complication share. */
class NextTramApplication : Application() {
    val stops: List<Stop> by lazy { resources.openRawResource(R.raw.stops).use(LuasXml::stops) }
    val favourites by lazy { FavouritesStore(this) }
    val forecasts by lazy {
        ForecastRepository(File(cacheDir, "forecasts"), LuasApi()::forecastXml)
    }

    fun stop(code: String?): Stop? = stops.find { it.code == code }
}

val Context.nextTram get() = applicationContext as NextTramApplication
