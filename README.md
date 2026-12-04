# Skyloom Weather

**Skyloom** is a modern, offline-capable Android weather application built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, and native Compose `Canvas` visualizations — powered by the keyless **Open-Meteo** APIs.

---

## Download & Install (Android)

1. Open the [**Latest Release**](https://github.com/TalGoodman/skyloom-weather/releases/latest) page on your Android phone.
2. Under **Assets**, tap the `Skyloom-v*.apk` file to download it.
3. Open the downloaded `.apk` file from your browser's downloads or the Android **Files** app.
4. If prompted, tap **Settings** and enable **Allow from this source** (Install unknown apps) for your browser or file manager, then go back and tap **Install**.
5. Launch **Skyloom** from your home screen. Grant approximate location access for automatic local weather, or tap **Search a City** to add cities worldwide.

> **Requirements:** Android 8.0 (API 26) or higher. No API keys or account sign-in required.

---

## Key Features

- **15-Day Unified History & Forecast:** Continuous 7-day recorded history, today, and 7-day forecast window from Open-Meteo (`past_days=7`, `forecast_days=8`), plus parallel European Air Quality (AQI, PM2.5, PM10).
- **Offline-First Caching:** Saved locations and full weather payloads are cached in Room for instant startup and offline viewing, with automatic foreground refresh (`ON_START`) and pull-to-refresh.
- **Multi-Location Management:** Swipe between saved cities on the dashboard (`HorizontalPager`), search cities globally with 350 ms debounced Open-Meteo Geocoding, add/refresh Current Location (GPS), reorder cities, set a primary city, and swipe-to-delete with Undo.
- **Native Jetpack Compose Canvas Charts:**
  - **15-Day Temperature Ribbon Chart** with smooth Bézier High/Low curves, shaded range band, dashed "Today" divider, and interactive touch/drag tooltip.
  - **24-Hour Temperature & Precipitation Combo Chart** available for Today and every individual past/forecast day.
  - **15-Day Precipitation Bar Chart** with daily average line and scrubber.
  - **Daylight Sun-Path Arc** & **Animated Wind Compass Dial**.
- **Instant Unit & Theme Switching:** Convert between Metric (`°C, km/h, mm, hPa`) and Imperial (`°F, mph, in, inHg`) instantly from cached data, plus System/Light/Dark appearance modes.

---

## Building Locally

1. Install **Android Studio** (or JDK 21 + Android SDK 36) and **Gradle 9.3+**.
2. Clone the repository:
   ```bash
   git clone https://github.com/TalGoodman/skyloom-weather.git
   cd skyloom-weather
   ```
3. Generate a local debug keystore if one does not exist:
   ```bash
   keytool -genkeypair -v \
     -keystore debug.keystore \
     -storepass android \
     -alias androiddebugkey \
     -keypass android \
     -keyalg RSA -keysize 2048 -validity 10000 \
     -dname "CN=Android Debug,O=Android,C=US"
   ```
4. Build the debug APK:
   ```bash
   gradle :app:assembleDebug
   ```
   The APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.

---

## Data Attribution

Weather, historical, air quality, and geocoding data provided by [Open-Meteo](https://open-meteo.com/).
