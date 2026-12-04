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

> [!IMPORTANT]
> **Upgrading from v1.0.0:** starting with **v1.1.0**, Skyloom is signed with a new, permanent release key. Android will refuse to install it over v1.0.0 ("App not installed" / "package conflicts with an existing package"). Uninstall v1.0.0 once (your saved cities will be lost), then install the new version. Later updates install over it normally.

### Verify the download (optional)

Each release also has a `Skyloom-vX.Y.Z.apk.sha256` file containing the APK's SHA-256 checksum. On a computer, compute the checksum of the downloaded APK and check that it matches the value in that file:

```bash
sha256sum Skyloom-vX.Y.Z.apk        # macOS: shasum -a 256 Skyloom-vX.Y.Z.apk
                                    # Windows: certutil -hashfile Skyloom-vX.Y.Z.apk SHA256
```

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

1. Install **Android Studio** (or JDK 21 + Android SDK 36) and **Gradle 9.3.1** (or use the included Gradle wrapper, `./gradlew`, in place of `gradle` below).
2. Clone the repository:
   ```bash
   git clone https://github.com/TalGoodman/skyloom-weather.git
   cd skyloom-weather
   ```
3. Generate a local debug keystore if one does not exist (it is gitignored):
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
5. Run the unit tests:
   ```bash
   gradle :app:testDebugUnitTest
   ```

---

## Releasing (maintainers)

Release APKs are built and published by the [**Build & Publish Android APK**](.github/workflows/release-apk.yml) workflow and are signed with one permanent upload key, so every release can be installed over the previous one.

### One-time signing setup

Run these on your own machine (never commit the keystore, `keystore.b64` or the passwords; `*.jks` is gitignored):

```bash
keytool -genkeypair -v -keystore my-upload-key.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 my-upload-key.jks > keystore.b64        # macOS: base64 -i my-upload-key.jks -o keystore.b64
gh secret set KEYSTORE_BASE64 -R TalGoodman/skyloom-weather < keystore.b64
gh secret set STORE_PASSWORD  -R TalGoodman/skyloom-weather
gh secret set KEY_PASSWORD    -R TalGoodman/skyloom-weather
rm keystore.b64
```

> [!WARNING]
> **Back up `my-upload-key.jks` and both passwords offline** (for example in a password manager plus an offline copy). If you lose the keystore or its passwords, no future update can ever install over the existing app: every user would have to uninstall and lose their data.

**Optional:** set the repository **variable** (not secret) `RELEASE_CERT_SHA256` to the SHA-256 fingerprint of the signing certificate. The release workflow then verifies that the APK was signed by exactly that certificate. Get the fingerprint with:

```bash
keytool -list -v -keystore my-upload-key.jks -alias upload
```

Take the `SHA256:` value, remove the colons and convert it to lower case, then:

```bash
gh variable set RELEASE_CERT_SHA256 -R TalGoodman/skyloom-weather --body "<64 hex characters>"
```

### Cutting a release

1. Bump `versionCode` (by 1) and `versionName` (e.g. `"1.2.0"`) in [`app/build.gradle.kts`](app/build.gradle.kts).
2. Merge the change to `main`.
3. Push a tag that matches `versionName` with a `v` prefix:
   ```bash
   git tag v1.2.0
   git push origin v1.2.0
   ```
   Or run the **Build & Publish Android APK** workflow manually (Actions tab → Run workflow) with that tag.

The workflow refuses to publish if the tag does not match `versionName`. It attaches `Skyloom-vX.Y.Z.apk` and `Skyloom-vX.Y.Z.apk.sha256` to the GitHub release.

---

## Security

To report a vulnerability, please use private vulnerability reporting as described in [SECURITY.md](SECURITY.md). Do not open a public issue.

Automated checks in GitHub Actions:

- Secret scanning with **gitleaks** over the full git history
- Workflow linting with **zizmor** and **actionlint**
- **Gradle wrapper validation**
- **OSV-Scanner** vulnerability scan of the release runtime dependencies
- **CodeQL** code scanning (once the repository is public)
- **Dependabot** version updates
- Android security unit tests
- Release APK checks: signed with the expected certificate and not debuggable

---

## Third-party licenses

| Component | Copyright | License | License file |
|---|---|---|---|
| JetBrains Mono font | 2020 The JetBrains Mono Project Authors | SIL OFL 1.1 | [`JetBrainsMono-OFL.txt`](app/src/main/assets/licenses/JetBrainsMono-OFL.txt) |
| Outfit font | 2021 The Outfit Project Authors | SIL OFL 1.1 | [`Outfit-OFL.txt`](app/src/main/assets/licenses/Outfit-OFL.txt) |
| Plus Jakarta Sans font | 2020 The Plus Jakarta Sans Project Authors | SIL OFL 1.1 | [`PlusJakartaSans-OFL.txt`](app/src/main/assets/licenses/PlusJakartaSans-OFL.txt) |
| Weather data | [Open-Meteo](https://open-meteo.com/) | [CC BY 4.0](https://open-meteo.com/en/licence) | — (fetched at runtime) |

The font license texts ship inside the APK and can also be read in the app under **Settings → Open-source licenses**. See [NOTICE](NOTICE) for details, including the AI-generated images bundled with the app.

---

## Data Attribution

Weather, historical, air quality, and geocoding data provided by [Open-Meteo](https://open-meteo.com/) under [CC BY 4.0](https://open-meteo.com/en/licence).

Open-Meteo's free API is for non-commercial use only; a monetised or commercial version of this app would need one of [their paid plans](https://open-meteo.com/en/pricing).

---

## License

The project's own source code is licensed under the [Apache License 2.0](LICENSE). Copyright 2026 Tal Goodman. See [NOTICE](NOTICE).

The bundled fonts remain under the [SIL Open Font License 1.1](app/src/main/assets/licenses/), and the weather data comes from Open-Meteo under [CC BY 4.0](https://open-meteo.com/en/licence).
