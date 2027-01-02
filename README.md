<div align="center">

<img src="docs/icon.svg" width="128" alt="Expressive Weather icon" />

# Expressive Weather

**A beautiful, private, open weather app for Android, built with Material 3 Expressive.**
No ads, no tracking, no API keys, no Google Play Services.

[![Latest release](https://img.shields.io/github/v/release/visiuun/expressive-weather?style=flat-square&label=download&color=4f8ef7)](https://github.com/visiuun/expressive-weather/releases/latest)
[![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-3ddc84?style=flat-square&logo=android&logoColor=white)](#compatibility)
[![License: CC BY-NC 4.0](https://img.shields.io/badge/license-CC%20BY--NC%204.0-lightgrey?style=flat-square)](LICENSE)
[![Build](https://img.shields.io/github/actions/workflow/status/visiuun/expressive-weather/build.yml?style=flat-square)](https://github.com/visiuun/expressive-weather/actions)

<img src="docs/screenshots/hero.png" alt="Expressive Weather: weather screen, map, alerts, family & friends and appearance" width="100%" />

### [⬇ Download the latest APK](https://github.com/visiuun/expressive-weather/releases/latest)

</div>

---

## Widgets

Twelve home screen widgets with big, chunky numbers and rounded tiles nested inside each card. All of them resize, follow your wallpaper colours (Material You) and dark mode, with optional pure black backgrounds, and many are interactive right on the home screen.

<img src="docs/screenshots/widgets-1.png" alt="Clock and weather, Now, Air quality, Sun and moon, Rain, Details, Hourly and Weather shape widgets" width="100%" />
<img src="docs/screenshots/widgets-2.png" alt="Forecast hub, 16-day forecast, Now, Forecast stack and Data tile widgets (wind, UV, sunset, moon, pressure)" width="100%" />

| Widget | Size | What it does |
|---|---|---|
| **Now** | 2×1 to 5×5 | Current conditions. Shrinks to a slim pill, grows into a current-weather tile beside hourly tiles |
| **Clock & weather** | 4×2 | Big clock, a date pill, the current weather and the next hours. Tap the time for alarms, the date for your calendar |
| **Hourly** | 4×2 | The next 48 hours. Use the ‹ › arrows to page through them |
| **16-day forecast** | 4×3 | Scrollable daily list with temperature range bars. Tap a day to open it |
| **Forecast hub** | 4×4 | Switch between **Hourly**, **Daily** and **Details** tabs without opening the app |
| **Details** | 4×2 | Feels like, wind with a direction arrow, humidity, UV, air quality, rain, pressure, visibility… More tiles appear as you enlarge it |
| **Rain** | 4×2 | Plain-language nowcast ("Rain starting in ~30 min") and a chart of rain chance for the next 12 or 24 hours |
| **Sun & moon** | 4×2 | The sun's position between sunrise and sunset, and the moon phase |
| **Air quality** | 2×2 | Big AQI with its level, fine particles and the strongest pollen |
| **Weather shape** | 1×1 and up (2×2 default) | The temperature inside one of 28 Material 3 Expressive shapes (cookie, clover, sunny, gem, ghost…). Pick the shape, colours and transparency with a live preview |
| **Forecast stack** | 4×3 | Stacked panes: the sky and temperature in expressive shapes beside the place, then hourly tiles, then daily tiles |
| **Data tile** | 2×2 | One number, big: wind, UV index, air quality, feels like, humidity, pressure, rain chance, sunrise/sunset, moon or visibility. Choose it in the widget's settings |

## The app

<table>
  <tr>
    <td><img src="docs/screenshots/app-main.png" alt="Weather screen with the live sky" /></td>
    <td><img src="docs/screenshots/app-wardrobe.png" alt="What to wear and Family & friends cards" /></td>
    <td><img src="docs/screenshots/app-map.png" alt="Weather map with rain radar" /></td>
    <td><img src="docs/screenshots/app-alerts.png" alt="Alerts and notifications" /></td>
  </tr>
  <tr align="center">
    <td>Live sky & forecast</td>
    <td>What to wear & friends</td>
    <td>Radar & weather map</td>
    <td>Alerts</td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/app-friends.png" alt="Family & friends with an official warning" /></td>
    <td><img src="docs/screenshots/app-detail.png" alt="Humidity detail screen" /></td>
    <td><img src="docs/screenshots/app-appearance.png" alt="Appearance settings" /></td>
    <td><img src="docs/screenshots/app-settings.png" alt="Settings" /></td>
  </tr>
  <tr align="center">
    <td>Family & friends</td>
    <td>Detail screens</td>
    <td>Appearance</td>
    <td>Settings</td>
  </tr>
</table>

- **A sky that changes with the weather**: the theme shifts with the conditions (golden on a clear afternoon, slate under cloud, charcoal in a storm, deep blue at night), with **live effects** behind the forecast: rain angled by the wind, snow, hail, fog, lightning, sun rays and twinkling stars. Subtle **haptics** match the weather
- **Current conditions** with a plain-language summary, compared with yesterday, and a **"Locally verified" correction** from the nearest airport weather station (METAR). Optionally show the **wet-bulb temperature** next to "feels like"
- **48-hour forecast** as a graph, compact list or cards (the wind graph shows **gusts** too), and up to **16 days**. Tap any day for a **chart you can slide over** to read any hour: temperature and feels like, precipitation, wind and gusts, UV or humidity
- **Choose your forecast model** or let Auto pick the best high-resolution regional model (ICON, AROME, HARMONIE, HRRR, UKMO, MET Nordic, GEM, JMA…)
- **A detail screen for every stat**: wind (a compass that turns with your phone), humidity (water that sloshes when you tilt the phone) with **cooling comfort** (wet bulb), UV with the hours you need protection, pressure trend with a headache note, visibility, precipitation (today's total, rain/snow/ice), cloud cover, **fire weather index**, sun (first and last light, solar noon, daylight change, solstices), moon (rise, set, next full moon, **stargazing tonight**), air quality (US and European AQI against WHO limits) and pollen
- **Sea conditions** on the coast: waves, swell, wave period, sea temperature with wetsuit advice, currents and tides, with guidance for swimming, surfing and sailing
- **Rain radar on the main screen**: a live, looping radar preview around your place; tap it for the full map
- **Weather map**: animated rain radar plus temperature, wind, cloud, pressure and precipitation layers with a 48-hour time slider, and active hurricanes and tropical storms. The controls fold away while you look around
- **Official weather warnings** (yellow, amber, red) for the US, Canada, Germany and 36 more European countries, on the main screen and as notifications
- **What to wear**: clothing and carry-item advice for your day, based on your commute and how easily you feel the cold
- **Family & friends**: see the weather where your people live, compare temperature, rain and UV, and get their warnings. Pick them from your contacts without giving the app contacts access
- **15-minute rain nowcast**, **air quality** and **pollen** for six plant types
- **Any place, however small**: search by name, with OpenStreetMap for the villages other lists miss, type or paste coordinates, or pick a spot on the map. Give saved places your own names
- **Several locations**, and **works offline**: the last forecast for each place is cached
- **Make it yours**: weather, wallpaper (Material You), any of 48 preset colours or your own, in six palette styles; system, light, dark and **OLED black**; fonts in Default, Chunky or Tall with sharp or rounded edges, plus **your own font file**, **Lexend** and **OpenDyslexic** for readability; **customize the home screen**: drag sections and detail tiles into your own order and hide what you don't need
- **Weather icon packs**: use packs made for Breezy Weather, Geometric Weather or Chronus, or the Weather Icons font, in the app and on widgets
- **Backup and restore**: settings, places, alerts, and family & friends in one file you keep, or saved **automatically** to a folder you choose, every day, every week or when something changed
- **A minimal app icon** (the Material 3 Expressive sun shape in white on black), or one that **changes with the weather**, or any of 12 icons; plus app shortcuts for the map, alerts and friends
- **Speaks your language**: English, German, French, Spanish, Italian, Dutch, Polish, Brazilian Portuguese, Swedish, Czech, Greek, Russian, Ukrainian, Turkish, Japanese, Korean, Simplified Chinese, Hindi and Indonesian, following your phone's language or the one you pick in *Settings → Language*. Yours isn't there? [Request it](https://github.com/visiuun/expressive-weather/issues/new?template=language_request.yml)
- **Units**: °C/°F, km/h, m/s, mph, knots, Beaufort, mm/in, hPa, inHg, mmHg, km/mi, 12/24-hour clock
- **Your activity**: check-in streaks, the hottest and coldest weather you've seen and the conditions you've collected, kept only on your phone
- **Automatic updates** straight from this repository's releases
- …and a few secrets. Try typing a few unusual words into the place search.

## Alerts & notifications

Everything is optional and set up in the **Alerts** tab. Each alert has its own screen with its settings, a plain explanation of how it works and a **Send a test notification** button.

| Alert | What it does |
|---|---|
| **Weather warnings** | Official warnings from NWS (US), Environment Canada, Deutscher Wetterdienst and MeteoAlarm (36 more European countries). Choose the minimum level and whether to include all saved places. You're notified once per warning and again if it's upgraded |
| **Imminent rain & snow** | A heads-up minutes before rain or snow starts, with a **live countdown** and a coloured intensity timeline that keeps updating until it starts, then says when it will stop. Shown as a **Live Update** in the status bar on Android 16 |
| **Rain alert** | Rain likely in the next few hours, checked once at a set time or all day during the hours you choose |
| **Wind & storm alert** | Gusts above your limit or thunderstorms in the next hours, even without an official warning |
| **Morning briefing** | Your day's weather each morning, compared with yesterday |
| **Weather for tomorrow** | An evening summary of tomorrow |
| **What to wear** | Daily clothing advice, using a work location for office hours if you set one |
| **Dangerous wet bulb** | Warns as soon as heat and humidity are forecast to reach a dangerous wet-bulb temperature, even during quiet hours |
| **Frost, UV, air quality, pollen** | Each with its own threshold (pollen per allergen: trees, grass, weeds) |
| **Hay fever tablet reminder** | A daily reminder, optionally only on high-pollen days |
| **Pressure drop** | Rapid falls in barometric pressure, which can trigger headaches for some people |
| **Family & friends** | Warnings at the places of the people in your list |
| **Status bar weather** | The current temperature always in your status bar, with today's forecast in the notification |

Plus **quiet hours** (alerts arrive silently overnight, but amber and red warnings still sound), a history of recent notifications, exact timing when Android allows it, and separate notification channels so you can fine-tune sounds in Android settings.

## Watch app

Expressive Weather also runs on **Wear OS** watches (Wear OS 3 and newer). It works on its own, without the phone app.

<p>
<img src="wear/src/test/screenshots/large/app_sunny_top.png" alt="Watch app: current conditions" width="24%" />
<img src="wear/src/test/screenshots/large/app_sunny_hourly.png" alt="Watch app: next hours" width="24%" />
<img src="wear/src/test/screenshots/large/app_rain_starts.png" alt="Watch app: rain in the next 3 hours" width="24%" />
<img src="wear/src/test/screenshots/large/app_radar.png" alt="Watch app: rain radar" width="24%" />
</p>
<p>
<img src="wear/src/test/screenshots/large/app_warnings.png" alt="Watch app: weather warnings" width="24%" />
<img src="wear/src/test/screenshots/large/app_wind_hours.png" alt="Watch app: wind and gusts" width="24%" />
<img src="wear/src/test/screenshots/large/app_pressure.png" alt="Watch app: barometer" width="24%" />
<img src="wear/src/test/screenshots/large/app_models.png" alt="Watch app: weather models" width="24%" />
</p>
<p>
<img src="wear/src/test/screenshots/large/tile_sunny.png" alt="Weather Tile" width="24%" />
<img src="wear/src/test/screenshots/large/tile_hourly.png" alt="Next hours Tile" width="24%" />
<img src="wear/src/test/screenshots/large/tile_daily.png" alt="Next days Tile" width="24%" />
<img src="wear/src/test/screenshots/large/tile_now_hours.png" alt="Now and next hours Tile" width="24%" />
</p>

- **App:** current conditions, the next 12 hours, when rain starts or stops in the next 3 hours, a rain radar of the past 2 hours, the next 7 days, humidity and UV. Official weather warnings for where you are, a short summary in words, the wind with gusts and direction for every hour, a barometer, and a choice of weather model.
- **Four Tiles:** *Weather* (now, with what it feels like, the chance of rain and the wind), *Next hours* (temperature and chance of rain per hour), *Next days* (highest and lowest temperature per day), and *Now and next hours* together.
- **Complications** for your watch face: temperature and chance of rain.

See [Install on a watch](#install-on-a-watch).

## How to use

### Install

1. Open the **[latest release](https://github.com/visiuun/expressive-weather/releases/latest)** on your phone and download the `Expressive-Weather-x.y.z.apk` file.
2. Open the downloaded file. If Android asks, allow your browser or file manager to **install unknown apps**.
3. Tap **Install**.

### Install on a watch

The watch app has its own releases, named **[Expressive Weather for Wear OS](https://github.com/visiuun/expressive-weather/releases?q=Wear+OS&expanded=true)**. Install it from a computer with [adb](https://developer.android.com/tools/releases/platform-tools). Don't open the watch APK on your phone: it can replace the phone app.

1. Download `Expressive-Weather-Wear-x.y.z.zip` to the computer and unzip it. It holds the watch APK, zipped so that app stores and updaters on your phone never pick it up. Connect the watch and the computer to the same Wi-Fi.
2. On the watch, open **Settings**, find the **Build number** (usually under *System → About → Versions*) and tap it 7 times. **Developer options** then appears in Settings.
3. In *Developer options*, turn on **Wireless debugging**, then tap **Pair new device**.
4. On the computer, run these with the addresses and code the watch shows. The pairing address and the one on the main *Wireless debugging* screen have different port numbers.

   ```bash
   adb pair <pairing address:port>
   adb connect <wireless debugging address:port>
   adb -s <wireless debugging address:port> install -r Expressive-Weather-Wear-x.y.z.apk
   ```
5. Turn **Wireless debugging** off again when you're done.

The watch app doesn't check for updates. To update it, install the newer APK the same way. If you use its Tiles, remove them and add them again after updating to 1.12.0, so the new look shows up.

### First start

- Tap **Use my location** and allow location access, or **Search for a place** to pick one by name, by coordinates or on the map.
- Tap the place name at the top to add more places, switch between them or remove them.
- Pull down to refresh. Tap any tile or chart to open its detail screen.
- The gear icon opens **Settings** (theme, OLED black, units, app icon, widgets and updates).

### Add widgets

- **From the app:** *Settings → Widgets*, then tap the widget you want and confirm **Add to home screen**.
- **From the home screen:** touch and hold an empty spot, choose **Widgets**, find **Expressive Weather** and drag a widget onto the screen.

Once a widget is placed:

| Tap… | …to |
|---|---|
| the place name | switch **this widget** to your next saved place (each widget can show a different place; a place in another time zone also shows its local time) |
| **Hourly / Daily / Details** (Forecast hub) | switch tabs |
| **‹ ›** (Hourly) | page through the next 48 hours |
| a day, tile or chart | open the app on that day or detail screen |
| the clock / date (Clock & weather) | open your alarms / calendar |

Touch and hold a widget, then drag its handles to resize it. Layouts adapt from a slim pill up to a full-screen dashboard. Widgets refresh by themselves about every 30 minutes when you're online, and immediately whenever the app loads new data.

### Open it from another app

Links like this open the app on a place and a day:

```
expressiveweather://open?lat=51.05&lon=3.72&name=Ghent&day=2
```

| Part | Meaning |
|---|---|
| `lat`, `lon` | the position, in decimal degrees. Without them, the app shows the place you chose |
| `name` | what to call the place, URL-encoded. Without it, the app looks the name up |
| `day` | days from today: `0` is today, `1` tomorrow. Without it, the main screen opens |

The place is only shown: your saved places, widgets and alerts stay as they are. To keep it, tap its name at the top and then the bookmark.

### Updates

The app checks this repository's **Releases** when it starts (at most every 6 hours) and offers new versions in a dialog. Tap **Update** and Android will ask you to confirm the install. You can turn this off or check manually in *Settings → Updates*. The first time, Android asks you to allow Expressive Weather to install apps.

*Settings → Updates → What's new* lists the changes in every version. The same list is in [CHANGELOG.md](CHANGELOG.md).

Nothing else is sent anywhere: the check is a single anonymous request to the public GitHub API.

## Privacy

- **No accounts, ads, analytics or trackers.**
- Your location is only used to request the forecast for those coordinates and to look up the place name.
- **No Google Play Services**: location uses Android's own `LocationManager`, so the app works on de-Googled ROMs such as GrapheneOS, LineageOS, CalyxOS and /e/OS.
- Your contacts stay private: Family & friends uses the system contact picker, so the app never gets access to your contacts. Only the name and photo of the people you pick are kept, on your phone.
- Network requests go only to:
  - [Open-Meteo](https://open-meteo.com) for forecasts, air quality, marine data and place search (free and open source, no API key)
  - [OpenStreetMap Nominatim](https://nominatim.openstreetmap.org) to turn coordinates into a place name and region, and to search for places when you tap *Search OpenStreetMap*, or when the normal search finds nothing and you press the keyboard's search key. Outside towns, the phone's own geocoder (Google's on most phones) is asked for the village
  - [aviationweather.gov](https://aviationweather.gov) (NOAA) for the nearest station observation, when local correction is on (only a rough area is sent)
  - The national warning services: [NWS](https://www.weather.gov), [Environment Canada](https://weather.gc.ca), [Bright Sky](https://brightsky.dev) for Deutscher Wetterdienst, [MeteoAlarm](https://meteoalarm.org)
  - [RainViewer](https://www.rainviewer.com) for radar, [OpenStreetMap](https://www.openstreetmap.org) map tiles, and the [NOAA National Hurricane Center](https://www.nhc.noaa.gov) on the map
  - [GitHub](https://github.com/visiuun/expressive-weather/releases) to check for updates (can be turned off)

## Compatibility

| | |
|---|---|
| **Android** | 7.0 (API 24) and newer, tested up to Android 16 |
| **Devices** | Phones, tablets and foldables (layouts adapt to wide screens), and Wear OS watches with the separate [watch app](#watch-app) |
| **APK** | One universal APK for every CPU type (ARM, ARM64, x86, x86_64) |
| **Google services** | Not needed |
| **Widget previews** | Live previews in the widget picker on Android 15+ |

## Build it yourself

You need a **JDK 17 or newer**. Everything else (Gradle, the Android Gradle Plugin, libraries and the required Android SDK platform) is downloaded automatically on the first build.

```bash
git clone https://github.com/visiuun/expressive-weather.git
cd expressive-weather
./gradlew assembleRelease        # Windows: gradlew.bat assembleRelease
```

The phone APK ends up in `app/build/outputs/apk/release/` and the watch APK in `wear/build/outputs/apk/release/`. Or open the folder in **Android Studio** and press *Run*.

If you don't already have the Android SDK, install [Android Studio](https://developer.android.com/studio) or the command-line tools once and point `ANDROID_HOME` (or `sdk.dir` in `local.properties`) at it. Gradle fetches the platform version it needs by itself.

<details>
<summary><b>Signing your own release builds</b></summary>

Without a key, release builds are signed with the debug key, which is fine for trying things out. To sign with your own key, create `keystore.properties` in the project root (it is git-ignored):

```properties
storeFile=app/release.jks
storePassword=your-store-password
keyAlias=your-alias
keyPassword=your-key-password
```

Or set the environment variables `SIGNING_STORE_FILE`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS` and `SIGNING_KEY_PASSWORD`.

Note: Android only installs an update over an existing app if both are signed with the same key. Builds you sign yourself can't update the official release, and vice versa.

</details>

<details>
<summary><b>Project structure</b></summary>

```
app/src/main/java/dev/vis/weather/
├── alerts/     warnings providers, alert engine, notifications, scheduling (WorkManager + exact alarms)
├── data/       Open-Meteo client & parsing, models, marine, METAR correction, astronomy, friends, cache
├── ui/         Jetpack Compose screens: main, day, metric details, alerts, map, friends, settings
│   ├── components/   charts, tiles, weather icons, compass, sensor effects, settings rows
│   ├── detail/       sea, sun & moon and index detail screens
│   ├── effects/      live weather sky and haptics
│   ├── map/          tile map, radar and model layers
│   └── theme/        weather-reactive colour, typography, secret themes
└── widget/     Jetpack Glance widgets, shape widget, background refresh, widget art
```

Built with Kotlin, Jetpack Compose, Material 3 Expressive, Jetpack Glance and WorkManager. The only other library is [material-color-utilities](https://github.com/jordond/MaterialKolor) for colour schemes.

</details>

## Contributing

Bug reports, ideas and pull requests are welcome. Please [open an issue](https://github.com/visiuun/expressive-weather/issues) first for larger changes.

## Credits

- Weather and air-quality data by **[Open-Meteo.com](https://open-meteo.com)**, licensed [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), based on national weather services (DWD, NOAA, Météo-France, ECMWF and others) and Copernicus CAMS.
- Place names and map tiles © **[OpenStreetMap](https://www.openstreetmap.org/copyright)** contributors, ODbL.
- Weather warnings from the **National Weather Service**, **Environment and Climate Change Canada**, **Deutscher Wetterdienst** (via [Bright Sky](https://brightsky.dev)) and **[MeteoAlarm](https://meteoalarm.org)/EUMETNET** (CC BY 4.0). Station observations from **NOAA aviationweather.gov**. Radar by **[RainViewer](https://www.rainviewer.com)**. Storms from the **NOAA National Hurricane Center**.
- Fonts: **Google Sans Flex** and **Lexend** (SIL Open Font License), **OpenDyslexic** (SIL OFL).
- Shapes, motion and colour from Google's **Material 3 Expressive**.

## License

**[CC BY-NC 4.0](LICENSE)**: you're free to use, change, fork and share this project for anything **non-commercial**, as long as you **credit it** with "Expressive Weather by visiuun" and a link to this repository, and say what you changed. Commercial use of any kind (selling it, paywalls, ads) is not allowed.

© 2026 visiuun
