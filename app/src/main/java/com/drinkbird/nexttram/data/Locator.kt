package com.drinkbird.nexttram.data

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.location.Location
import com.drinkbird.nexttram.domain.Position
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** Where the watch is, to open the app on the nearest stop. Only used while the app is open. */
class Locator(private val context: Context) {

    val isAllowed: Boolean
        get() = context.checkSelfPermission(ACCESS_FINE_LOCATION) == PERMISSION_GRANTED

    /** Null without precise location, or when it takes too long. */
    @SuppressLint("MissingPermission") // isAllowed
    suspend fun position(): Position? {
        if (!isAllowed) return null
        val location = withTimeoutOrNull(TIMEOUT_MILLIS) { currentLocation() } ?: return null
        // Stops in the city centre are a few hundred metres apart.
        if (location.hasAccuracy() && location.accuracy > MAX_ERROR_METRES) return null
        return Position(location.latitude, location.longitude)
    }

    @SuppressLint("MissingPermission")
    private suspend fun currentLocation(): Location? = suspendCancellableCoroutine { continuation ->
        val cancellation = CancellationTokenSource()
        continuation.invokeOnCancellation { cancellation.cancel() }
        val request = CurrentLocationRequest.Builder()
            .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
            .setMaxUpdateAgeMillis(MAX_AGE_MILLIS)
            .build()
        LocationServices.getFusedLocationProviderClient(context)
            .getCurrentLocation(request, cancellation.token)
            .addOnCompleteListener {
                if (continuation.isActive) {
                    continuation.resume(if (it.isSuccessful) it.result else null)
                }
            }
    }

    companion object {
        /** Android asks for both: the user can choose to share the approximate one alone. */
        val PERMISSIONS = arrayOf(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)

        private const val TIMEOUT_MILLIS = 5_000L
        private const val MAX_AGE_MILLIS = 60_000L
        private const val MAX_ERROR_METRES = 300f
    }
}
