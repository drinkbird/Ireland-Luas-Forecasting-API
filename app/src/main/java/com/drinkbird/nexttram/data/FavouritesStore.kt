package com.drinkbird.nexttram.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.drinkbird.nexttram.domain.Direction
import com.drinkbird.nexttram.domain.Favourite
import com.drinkbird.nexttram.domain.TimeOfDay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("favourites")

class FavouritesStore(private val context: Context) {

    val favourites: Flow<List<Favourite>> =
        context.dataStore.data.map { decodeFavourites(it[KEY].orEmpty()) }

    suspend fun update(change: (List<Favourite>) -> List<Favourite>) {
        context.dataStore.edit {
            it[KEY] = encodeFavourites(change(decodeFavourites(it[KEY].orEmpty())).distinct())
        }
    }

    private companion object {
        val KEY = stringPreferencesKey("favourites")
    }
}

/** One favourite a line: "PHI OUTBOUND MORNING". */
internal fun encodeFavourites(favourites: List<Favourite>): String =
    favourites.joinToString("\n") { "${it.stopCode} ${it.direction} ${it.time}" }

internal fun decodeFavourites(text: String): List<Favourite> = text.lines().mapNotNull { line ->
    val parts = line.split(' ')
    if (parts.size != 3) return@mapNotNull null
    Favourite(
        stopCode = parts[0],
        direction = Direction.entries.find { it.name == parts[1] } ?: return@mapNotNull null,
        time = TimeOfDay.entries.find { it.name == parts[2] } ?: return@mapNotNull null,
    )
}
