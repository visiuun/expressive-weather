# Changelog

What's new in every version of Expressive Weather, newest first. The app shows this same list in **Settings → Updates → What's new**.

## 1.16.0 (2027-01-02)

### New
- **Indonesian:** the app, widgets, notifications and the watch app now speak Indonesian.

## 1.15.0 (2027-01-01)

### New
- **Charts you can slide over:** hold or drag on the chart of a day to read the exact values of any hour. Chips switch between temperature and feels like, precipitation in amount and chance, wind and gusts, UV index, and humidity. The charts on the detail pages work the same way, and a button there brings back the hour by hour view.
- **Your own font:** *Settings → Appearance* can use a .ttf or .otf file of yours in the whole app and for the big numbers on widgets. It's part of your backups.
- **Automatic backup:** *Settings → Automatic backup* saves your settings, places, alerts, and family & friends to a folder you choose: every day, every week or when something changed. It keeps the newest 3, 5 or 10 and never touches your other files.
- **Hindi:** the app, widgets, notifications and the watch app now speak Hindi.

### Fixed
- The German morning and evening notifications now write *Leichte Schauer* instead of *Leichte schauer*, and the same for other kinds of weather.

## 1.14.0 (2026-12-31)

### New
- **Pick a language in the app:** *Settings → Language* lists every language by its own name, or follows your phone. It now works on every Android version, and widgets and notifications change with it.
- **Request a language:** if yours is missing, ask for it from the same page. You don't have to translate anything.
- **Cloud Nine:** the start screen shows all nine kinds of weather in order, so you know what you're building towards.

## 1.13.0 (2026-12-30)

### New
- **Find any village:** when the place search doesn't know a small village, *Search OpenStreetMap* below the results usually does. The search key on your keyboard does the same when nothing was found.
- **Search by coordinates:** type or paste a position, like `23.1234, 87.5678` or `23°07'24"N 87°34'04"E`.
- **Choose on the map:** move the map under the pin to add any spot, even one without a name.
- **Rename saved places:** tap the pencil next to a saved place. The name also shows on widgets and in notifications.

## 1.12.0 (2026-12-27)

### New
- **Cloud Nine, a new hidden game:** it replaces Drop Dash. Drop weather into the box; two of the same merge into the next bigger one, all the way up. The game ends when the pile stays above the line. Open it offline, or by tapping the version in *Settings* seven times.
- **Links from other apps:** a calendar or planner, for example, can open Expressive Weather at a place and day. The place is only saved if you tap save. The README explains how the links work.

## 1.11.0 (2026-12-27)

### New
- **Backup and restore:** *Settings → Backup* saves your settings, places, alerts, and family & friends to a file you keep, and brings them back on a new phone or after a reinstall. No account and no extra permissions.
- **Weather icon packs:** *Settings → Appearance → Weather icons* can use icon packs made for Breezy Weather, Geometric Weather or Chronus, in the app and on widgets. You can also use an icon font (Weather Icons by Erik Flowers).
- **More colours:** 48 preset colours instead of 12, and three more palette styles: True colour, Muted and Greyscale. Each style shows the colours it gives before you pick it.
- **More map, fewer buttons:** the map's controls fold away after a few seconds or when you move the map. Tap the map to bring them back. The timeline always stays. You can turn this off in *Settings → Appearance*.
- **A game for when you're offline:** without internet, the app now offers Drop Dash, the hidden mini-game. You can also open it by tapping the version in *Settings* seven times.

### Fixed
- **Crashes and heavy data use with a place in the Netherlands:** the Dutch weather warnings had grown to a 40 MB download, which could make the app run out of memory a few seconds after opening. It now downloads only the warnings that are current. Dutch "no warnings" notices no longer show up as warnings either.
- **The Forecast hub widget can be made smaller:** some home screens didn't let you make it less than four rows high. Small sizes now get their own layout.
- **No more old weather without location access:** if you took location access away, or allowed it only once, the app kept showing the last forecast it had. It now updates the last known place.
- In landscape, the map's timeline no longer slides under the navigation bar on phones with a camera cutout.
- The app's updater ignores the watch app, so it can never be installed over the phone app.

## 1.10.0 (2026-12-26)

### New
- **What's new, in the app:** *Settings → Updates → What's new* lists the changes in every version, and works offline. The same list is in `CHANGELOG.md` on GitHub.

## 1.9.4 (2026-12-24)

### Fixed
- **The right name for your location:** outside towns, the app often showed the name of the whole district instead of the village you're in. It now looks for the village first, and asks the phone's own geocoder when OpenStreetMap doesn't list a town there. A wrong name from an earlier version corrects itself the next time the app updates your location.
- **More precise location:** a rough or older position is no longer used when the phone can give a better one, and the name follows you after about 500 m instead of 1 km.

## 1.9.3 (2026-12-23)

### Fixed
- **The map fits tablets and landscape:** the controls used to stretch across the whole screen and cover most of the map. In landscape they now sit in the corners: layer info and the layer picker at the top, the timeline and the map buttons at the bottom. This also helps on phones held sideways.
- On tablets held upright, the map's cards are narrower and centred, so more of the map shows around them.

## 1.9.2 (2026-12-22)

### Fixed
- **Widgets match your home screen:** on Android 12 and newer, widgets now use the same wallpaper colours as themed icons and Google's own widgets, in light and dark mode. They used to be nearly grey, or black when the app's OLED black option was on.
- The **Weather shape** widget now follows wallpaper and theme colour changes right away.

### Changed
- **OLED black** now only affects the app itself. If you liked your widgets pure black, turn on the new **Settings → Widgets → Black widgets**.

## 1.9.1 (2026-12-10)

### New
- **Update time up front:** the main screen now shows when the weather was last updated, right under the current conditions (it used to sit at the very bottom).
- **Update time on widgets:** turn on **Settings → Widgets → Show update time** to see it next to the place name on every widget. Widgets still flag data older than 3 hours in red, whether this is on or not.

## 1.9.0 (2026-12-09)

### New
- **Eight more languages:** Greek, Russian, Ukrainian, Turkish, Czech, Swedish, Korean and Simplified Chinese. Expressive Weather now speaks 17 languages. It follows your phone's language, or pick one just for the app in Android's settings (Android 13+).

## 1.8.1 (2026-12-09)

### Fixed
- **Each widget keeps its own place.** A new widget now stays on the place it first shows. Before, a widget followed whatever place was open in the app, so adding a widget for a second city moved your first widget to that city too. Tap a widget's place name to switch it to another saved place. Weather shape and Data tile widgets still offer "Follow the app" in their settings if you want that.

## 1.8.0 (2026-12-08)

### New
- **日本語.** The whole app is now translated into Japanese. It follows your phone's language, or pick it under **Settings → Language** (Android 13+).
- **Beaufort wind scale.** Choose **Bft** under **Settings → Units → Wind speed** to see wind as Beaufort force (0–12).
- **Local time on widgets.** When a widget shows a place in another time zone, it shows that place's live local time under the name. The clock widget shows that place's time and date. Tap the place name on a widget to switch it to another saved place, so you can keep one widget per city side by side.

### Fixed
- Dates read in the right order in Japanese, Chinese and Korean (12月9日 instead of 9 12月).

## 1.7.0 (2026-11-27)

### New
- **Widgets can follow your location.** Turn on **Settings → Widgets → Follow your location** and allow location "all the time". Widgets set to your location then keep up with you, even while the app is closed.

## 1.6.3 (2026-11-24)

### Changed
- **Rain radar below the daily forecast** in the default home layout (new installs and "Reset order" in Customize home). If you've already arranged your sections, your order is kept.

## 1.6.2 (2026-11-24)

### Changed
- **Hourly forecast above the rain radar** in the default home layout (new installs and "Reset order" in Customize home). If you've already arranged your sections, your order is kept.

## 1.6.1 (2026-11-24)

### Changed
- **New default home layout.** New installs (and "Reset order" in Customize home) now use the compact hourly forecast, a 7-day daily forecast, and show the detail tiles before Family & friends. If you've already customised your layout, nothing changes.

## 1.6.0 (2026-11-24)

### New
- **Speaks your language.** The app now follows your phone's language and is translated into **German, French, Spanish, Italian, Dutch, Polish and Brazilian Portuguese**. On Android 13+ you can also pick a language just for this app (Settings → Language).
- **Rain radar on the main screen.** A live, looping radar preview around your place. Tap it to open the full map.
- **Wind gusts in the forecast.** The Wind tab of the hourly graph now shows gusts as a dashed line, with the gust speed under each hour.
- **Customize home.** Drag the sections of the main screen into your own order, switch off what you don't need, and pick and sort the detail tiles. Open it from Settings or the new button at the bottom of the main screen.

Your existing layout is kept when you update; the radar card slots in after "Rain in the next hours".

## 1.5.2 (2026-11-19)

### Fixed
- The status bar temperature can no longer be swiped away or removed with "Clear all". It stays until you turn it off in Alerts.

## 1.5.1 (2026-11-19)

### Fixed
- Widget numbers now use the same font as the app: they follow your font style (Default, Chunky or Tall) and rounded or sharp edges, at the same weight as the big temperature.
- The degree sign on widgets is smaller and raised, like in the app.

## 1.5.0 (2026-11-17)

### Widgets, redesigned
- Every widget has a new look: big chunky numbers, rounded tiles for hours and days, pill rows for the daily forecast, and a place label with a pin instead of refresh buttons (tap the place to switch it).
- **New: Data tile**: one big value of your choice: wind, UV index, air quality, feels like, humidity, pressure, rain chance, sunrise/sunset, moon or visibility.
- **New: Forecast stack**: now, the next hours and the next days stacked in one widget.

### New look by default
- Weather colours with the Expressive palette, the Chunky font with rounded edges, OLED black, the live sky and animations. Everything can still be changed in *Settings → Appearance*.
- Option buttons now shrink their labels to fit instead of cutting them off.

## 1.4.0 (2026-11-17)

### Alerts & notifications
- **Official weather warnings** (yellow, amber, red) for the US, Canada, Germany and 36 more European countries, on the main screen and as notifications. Notified once per warning, and again if it's upgraded.
- **Imminent rain & snow**: a heads-up minutes before it starts, with a live countdown and a rain-intensity timeline (a Live Update in the status bar on Android 16).
- **Daily briefings**: morning briefing, weather for tomorrow and what to wear.
- **Health & safety**: rain, wind & storm, dangerous wet bulb, frost, UV, air quality, pollen (per allergen), hay fever tablet reminder and pressure drop alerts.
- **Family & friends warnings** and **status bar temperature**.
- Quiet hours, a history of recent notifications and a test button for every alert.

### New
- **A sky that changes with the weather**: colours shift with the conditions, with live rain, snow, fog, lightning, sun rays and stars behind the forecast, and haptics that match.
- **Weather map**: animated rain radar, plus temperature, wind, cloud, pressure and precipitation layers with a 48-hour slider, and tropical storms.
- **Family & friends**: see and compare the weather where your people live (pick them from your contacts without giving the app contacts access).
- **What to wear**, **sea conditions**, **sun & moon** details (first and last light, moonrise, stargazing), **cooling comfort / wet bulb**, **fire weather**, **pressure trend**.
- **Forecast model choice** (or Auto) and a **"Locally verified"** correction from the nearest airport weather station.
- **Appearance**: weather, wallpaper or custom colours, palette styles, font styles (Default, Chunky, Tall, sharp or rounded), Lexend and OpenDyslexic, and hidden themes.
- **Layout**: reorder or hide sections, hourly as graph, compact list or cards, 3 to 16 days.
- **Floating pill navigation** (Weather, Map, Alerts), app shortcuts, **Your activity** stats.
- **Weather shape widget** in 26 Material 3 Expressive shapes, and a launcher icon that can change with the weather.
- **New minimal icon**: the Material 3 Expressive sun in white on black.

## 1.3.0 (2026-11-02)

### New
- **Nine home screen widgets**: Now, Clock & weather, Hourly, 16-day forecast, Forecast hub, Details, Rain, Sun & moon and Air quality. They resize freely and follow Material You and dark mode (including OLED black).
- **Interactive widgets**: refresh button, tap the place name to switch locations per widget, Hourly/Daily/Details tabs, paging through hours, and taps that open the matching detail screen in the app.
- **Add widgets from the app**: *Settings → Widgets*.
- **Automatic updates** from GitHub Releases, with a download progress bar and the system installer. Can be turned off in *Settings → Updates*.
- Widgets refresh in the background about every 30 minutes.

### Improved
- Now runs on **Android 7.0 and newer** (was 8.0).
- Live widget previews in the widget picker on Android 15+.
