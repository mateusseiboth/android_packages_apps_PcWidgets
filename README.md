# PcWidgets

Weather and agenda widgets for the desktop of LineageOS for PCs. The system widgets (CPU, memory, disk, network,
battery, temperatures) live in PcTaskManager, next to the readers they share.

## What it shows

Long press on the desktop, **Widgets**, then **Weather and agenda**.

- **Weather**: the place and the temperature now, the sky with its icon, today's high and low, and the next three days.
  When the widget is added a window asks for the place: **Use my location** (the PC's coarse location, asked for at
  that moment) or a city found by name. Choosing a place is what turns on the download: until then the widget makes no
  network request. A click on the widget opens the same window to change the place. Celsius, or Fahrenheit where
  people use it (US and a few other countries, from the system language's region).
- **Agenda**: today's date and the events of the next seven days from the visible calendars on the PC (any account
  synced into the calendar provider), each day named above its first event ("Today", "Tomorrow", then the date),
  with the calendar's color, the start time ("All day" for all-day events) and the title. A click on an event opens
  it in the calendar app, a click elsewhere opens the calendar app. The first time it shows "Tap to show your
  calendar": the tap asks for the calendar permission (and, once the system no longer asks, opens the app's settings).

Both are resizable. From about 100 dp high they show everything; below that the weather keeps the place, the
temperature and the sky, and the agenda only the next event. Colors come from the wallpaper and follow the light or
dark theme at once.

## Where the data comes from

- Weather: [Open-Meteo](https://open-meteo.com), free and with no account or key. The forecast request sends the
  place's coordinates rounded to two decimals (about a kilometer); the city search sends the typed name and the
  language. Nothing else leaves the PC. The forecast is kept per widget and downloaded again once it is about an
  hour old, only while the screen is on; with the screen off or offline the widget shows the last forecast.
  "Use my location" takes the newest location a provider already has (fused, network, GPS) or asks for a fresh one,
  and names it with the system's geocoder where there is one (microG or Google's services). Afterwards the widget
  follows the PC's last known location on each refresh.
- Agenda: `CalendarContract.Instances` (visible calendars only), all-day events moved from UTC midnight to the PC's
  own midnight. It is redrawn when the calendar provider reports a change (`PROVIDER_CHANGED`), when the clock, time
  zone or language change, and with the timer below.

Both widgets share one timer (`WidgetTicker`): an inexact alarm every 15 minutes that does not wake the PC, cancelled
when no widget is left. Defaults: nothing runs and nothing goes online until a widget is placed, and the weather only
after a place is chosen.

## Code

- `WidgetsUpdater`, `WidgetTicker`: one background thread and one timer for both widgets.
- `weather/`: `WeatherWidgetProvider`, `WeatherSetupActivity` (Compose, the place picker), `WeatherClient`
  (Open-Meteo requests and JSON), `WeatherCondition` (WMO weather codes to names and icons), `PlaceStore` (place and
  last forecast per widget), `SystemLocation`, `WeatherRefresher`, `WeatherRenderer`.
- `calendar/`: `CalendarWidgetProvider`, `CalendarReader`, `CalendarRenderer` (the list is a
  `RemoteViews.RemoteCollectionItems`, no service), `CalendarAccessActivity` (permission), `EventOpenActivity` (opens
  a tapped event).
- The weather icons are drawn for this app (`res/drawable/ic_weather_*.xml`).

## Build integration

- local manifest: `<project path="packages/apps/PcWidgets" name="android_packages_apps_PcWidgets" remote="pc" revision="lineage-24.0" />`
- `device.mk`: `PRODUCT_PACKAGES += PcWidgets` (a plain system_ext app, not privileged: it asks for its permissions
  at run time).

## Not done yet

- Not built or run on a device yet.
- No weather alerts, hourly forecast or wind; no unit switch (the unit follows the region).

## License

Apache License 2.0, see [LICENSE](LICENSE). Copyright 2026 Mateus Seiboth.
