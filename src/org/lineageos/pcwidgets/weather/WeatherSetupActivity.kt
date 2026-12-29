package org.lineageos.pcwidgets.weather

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.location.Location
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import java.util.concurrent.Executors
import org.lineageos.pcwidgets.R
import org.lineageos.pcwidgets.WidgetsUpdater
import org.lineageos.pcwidgets.ui.PcWidgetsTheme

/**
 * Picks a weather widget's place: the PC's location or a city found by name. This is where the person agrees to the
 * widget going online; leaving without a choice cancels the new widget.
 */
class WeatherSetupActivity : ComponentActivity() {
    private val executor = Executors.newSingleThreadExecutor()
    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    private var status by mutableStateOf<Int?>(null)
    private var isBusy by mutableStateOf(false)
    private var results by mutableStateOf<List<Place>>(emptyList())

    private val requestLocation = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onLocationPermission(granted)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        setResult(RESULT_CANCELED, buildResult())
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return finish()
        setContent {
            PcWidgetsTheme {
                WeatherSetupScreen(status, isBusy, results, ::onUseLocation, ::onSearch, ::choosePlace)
            }
        }
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }

    private fun buildResult() = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)

    private fun onUseLocation() {
        if (SystemLocation.hasPermission(this)) return locate()
        requestLocation.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    private fun onLocationPermission(isGranted: Boolean) {
        if (isGranted) return locate()
        status = R.string.weather_location_denied
    }

    private fun locate() {
        isBusy = true
        status = R.string.weather_locating
        SystemLocation.readLast(this)?.let { return onLocated(it) }
        SystemLocation.requestCurrent(this, ::onLocated)
    }

    private fun onLocated(location: Location?) {
        if (location == null) return showError(R.string.weather_no_location)
        executor.execute {
            val name = SystemLocation.findName(this, location).orEmpty()
            runOnUiThread { choosePlace(Place(name, location.latitude, location.longitude, isHere = true)) }
        }
    }

    private fun onSearch(query: String) {
        val city = query.trim().takeIf { it.isNotEmpty() } ?: return
        isBusy = true
        status = R.string.weather_searching
        results = emptyList()
        val locale = resources.configuration.locales[0]
        executor.execute {
            val found = WeatherClient.searchCities(city, locale)
            runOnUiThread { onFound(found) }
        }
    }

    private fun onFound(found: List<Place>?) {
        found ?: return showError(R.string.weather_offline)
        if (found.isEmpty()) return showError(R.string.weather_no_city)
        isBusy = false
        status = null
        results = found
    }

    private fun showError(message: Int) {
        isBusy = false
        status = message
    }

    /** Keeps the place, forgets the old place's forecast and downloads the new one at once. */
    private fun choosePlace(place: Place) {
        PlaceStore(this).apply {
            save(widgetId, place)
            deleteForecast(widgetId)
        }
        WidgetsUpdater.refreshAsync(this, null, widgetId)
        setResult(RESULT_OK, buildResult())
        finish()
    }
}

@Composable
private fun WeatherSetupScreen(
    status: Int?,
    isBusy: Boolean,
    results: List<Place>,
    onUseLocation: () -> Unit,
    onSearch: (String) -> Unit,
    onPick: (Place) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.weather_title), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.weather_setup_body), style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onUseLocation, enabled = !isBusy) {
                Text(stringResource(R.string.weather_use_location))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.weather_city_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
                    modifier = Modifier.weight(1f),
                )
                FilledTonalButton(onClick = { onSearch(query) }, enabled = !isBusy) {
                    Text(stringResource(R.string.weather_search))
                }
            }
            status?.let {
                Text(stringResource(it), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(results) { place ->
                    ListItem(
                        headlineContent = { Text(place.name) },
                        supportingContent = { Text(place.region) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { onPick(place) },
                    )
                }
            }
        }
    }
}
