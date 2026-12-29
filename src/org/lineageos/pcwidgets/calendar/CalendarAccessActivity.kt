package org.lineageos.pcwidgets.calendar

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import org.lineageos.pcwidgets.WidgetsUpdater

/**
 * Asks for the calendar permission when the agenda widget is tapped. Once the system stops showing the question (it
 * was refused before), the app's settings open instead, where the permission can be turned on.
 */
class CalendarAccessActivity : ComponentActivity() {
    private val requestCalendar = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        onAnswer(isGranted)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return
        requestCalendar.launch(Manifest.permission.READ_CALENDAR)
    }

    private fun onAnswer(isGranted: Boolean) {
        WidgetsUpdater.refreshAsync(this, null)
        if (!isGranted && !shouldShowRequestPermissionRationale(Manifest.permission.READ_CALENDAR)) openAppSettings()
        finish()
    }

    private fun openAppSettings() {
        val settings = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
        runCatching { startActivity(settings.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}
