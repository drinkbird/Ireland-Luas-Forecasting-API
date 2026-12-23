package com.drinkbird.nexttram.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.drinkbird.nexttram.domain.Direction
import com.drinkbird.nexttram.domain.StartingStop
import com.drinkbird.nexttram.nextTram

class MainActivity : ComponentActivity() {

    /** The stop that the tile or the watch face asked for, until the app shows it. */
    private var requested by mutableStateOf<StartingStop?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // When the system recreates the activity, the screen that was open comes back instead.
        if (savedInstanceState == null) requested = requestedStop(intent)
        setContent {
            WatchTheme {
                NextTramApp(requested, onRequestShown = { requested = null })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requested = requestedStop(intent)
    }

    private fun requestedStop(intent: Intent): StartingStop? {
        val stop = nextTram.stop(intent.getStringExtra(EXTRA_STOP)) ?: return null
        val direction = intent.getStringExtra(EXTRA_DIRECTION)
        return StartingStop(stop, Direction.entries.find { it.name == direction })
    }

    companion object {
        const val EXTRA_STOP = "stop"
        const val EXTRA_DIRECTION = "direction"

        fun intent(context: Context, stopCode: String, direction: Direction): Intent =
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_STOP, stopCode)
                .putExtra(EXTRA_DIRECTION, direction.name)
    }
}
