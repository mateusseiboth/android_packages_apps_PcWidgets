package org.lineageos.pcwidgets.weather

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import java.util.Locale

/** The PC's coarse location, for "Use my location". Asked only after the person taps it. */
object SystemLocation {
    private val PROVIDERS = listOf(LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)

    fun hasPermission(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /** The newest location any provider already has, without asking for a new one. */
    fun readLast(context: Context): Location? {
        if (!hasPermission(context)) return null
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        return PROVIDERS
            .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.elapsedRealtimeNanos }
    }

    /** A fresh location from the first provider that is on; [onResult] gets null when there is none. */
    fun requestCurrent(context: Context, onResult: (Location?) -> Unit) {
        val manager = context.getSystemService(LocationManager::class.java) ?: return onResult(null)
        val provider = PROVIDERS.firstOrNull { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
            ?: return onResult(null)
        runCatching {
            manager.getCurrentLocation(provider, CancellationSignal(), context.mainExecutor) { onResult(it) }
        }.onFailure { onResult(null) }
    }

    /** The town's name, where the system has a geocoder (microG or Google's services); null otherwise. */
    @Suppress("DEPRECATION")
    fun findName(context: Context, location: Location): String? {
        if (!Geocoder.isPresent()) return null
        val address = runCatching {
            Geocoder(context, Locale.getDefault()).getFromLocation(location.latitude, location.longitude, 1)?.firstOrNull()
        }.getOrNull() ?: return null
        return address.locality ?: address.subAdminArea ?: address.adminArea
    }
}
