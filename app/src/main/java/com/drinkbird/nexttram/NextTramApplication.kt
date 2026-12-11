package com.drinkbird.nexttram

import android.app.Application
import android.content.ComponentName
import android.content.Context
import androidx.wear.tiles.TileService
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import com.drinkbird.nexttram.complication.NextTramComplicationService
import com.drinkbird.nexttram.data.FavouritesStore
import com.drinkbird.nexttram.data.ForecastRepository
import com.drinkbird.nexttram.data.LuasApi
import com.drinkbird.nexttram.data.LuasXml
import com.drinkbird.nexttram.domain.Stop
import com.drinkbird.nexttram.tile.NextTramTileService
import java.io.File

/** What the app, the tile and the complication share. */
class NextTramApplication : Application() {
    val stops: List<Stop> by lazy { resources.openRawResource(R.raw.stops).use(LuasXml::stops) }
    val favourites by lazy { FavouritesStore(this) }
    val forecasts by lazy {
        ForecastRepository(File(cacheDir, "forecasts"), LuasApi()::forecastXml)
    }

    fun stop(code: String?): Stop? = stops.find { it.code == code }

    /** Has the tile and the watch face show the favourites as they are now. */
    fun onFavouritesChanged() {
        TileService.getUpdater(this).requestUpdate(NextTramTileService::class.java)
        ComplicationDataSourceUpdateRequester
            .create(this, ComponentName(this, NextTramComplicationService::class.java))
            .requestUpdateAll()
    }
}

val Context.nextTram get() = applicationContext as NextTramApplication
