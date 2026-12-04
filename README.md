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

1. Install **Android Studio** (or JDK 21 + Android SDK 36). You do not need to install Gradle: the included Gradle wrapper (`./gradlew`) downloads Gradle 9.3.1 automatically on first use. (A system-wide Gradle 9.3 or newer also works; use `gradle` in place of `./gradlew` below.)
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
   ./gradlew :app:assembleDebug
   ```
   The APK will be generated at `app/build/outputs/apk/debug/app-debug.apk`.
5. Run the unit tests (debug and release variants, as CI does):
   ```bash
   ./gradlew :app:testDebugUnitTest :app:testReleaseUnitTest
   ```

---

## Releasing (maintainers)

Release APKs are built and published by the [**Build & Publish Android APK**](.github/workflows/release-apk.yml) workflow and are signed with one permanent upload key, so every release can be installed over the previous one.

### One-time signing setup

Run these on your own machine (never commit the keystore, `keystore.b64` or the password; `*.jks` is gitignored).

`keytool` creates a **PKCS12** keystore by default, and a PKCS12 keystore has **one password** for the keystore and its key: `keytool -genkeypair` only asks for the keystore password, and that password also protects the key. Set **both** `STORE_PASSWORD` and `KEY_PASSWORD` to that same password; the release workflow checks that they unlock the `upload` key.

```bash
keytool -genkeypair -v -keystore my-upload-key.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 my-upload-key.jks > keystore.b64        # macOS: base64 -i my-upload-key.jks -o keystore.b64
gh secret set KEYSTORE_BASE64 -R TalGoodman/skyloom-weather < keystore.b64
gh secret set STORE_PASSWORD  -R TalGoodman/skyloom-weather   # enter the keystore password
gh secret set KEY_PASSWORD    -R TalGoodman/skyloom-weather   # enter the same keystore password again
rm keystore.b64
```

> [!WARNING]
> **Back up `my-upload-key.jks` and the keystore password offline** (for example in a password manager plus an offline copy). If you lose the keystore or its password, no future update can ever install over the existing app: every user would have to uninstall and lose their data.

**Recommended: pin the signing certificate.** Set the repository **variable** (not secret) `RELEASE_CERT_SHA256` to the SHA-256 fingerprint of the upload certificate. When it is set, the release workflow refuses to publish an APK signed by any other key; when it is not set, the workflow only prints a warning. Print the fingerprint with:

```bash
keytool -list -v -keystore my-upload-key.jks -alias upload | sed -n 's/^[[:space:]]*SHA256: //p'
```

Then store it (colons and upper-case letters are accepted; the workflow normalizes the value):

```bash
gh variable set RELEASE_CERT_SHA256 -R TalGoodman/skyloom-weather --body "<value>"
```

### Cutting a release

1. Bump `versionCode` (by 1) and `versionName` (e.g. `"1.2.0"`) in [`app/build.gradle.kts`](app/build.gradle.kts).
2. Merge the change to `main`.
3. Push a tag that matches `versionName` with a `v` prefix:
   ```bash
   git tag v1.2.0
   git push origin v1.2.0
   ```
   Or run the **Build & Publish Android APK** workflow manually on `main` (Actions tab → Run workflow), entering that tag or leaving the tag empty to derive it from `versionName`. Only a manual run creates a tag that does not exist yet.

The workflow refuses to publish if the tag does not match `versionName` or already points to a different commit. Before publishing it checks that the APK is signed (APK Signature Scheme v2+) by a single non-debug certificate — pinned to `RELEASE_CERT_SHA256` when that variable is set — not debuggable, and versionName matches the tag. It attaches `Skyloom-vX.Y.Z.apk` and `Skyloom-vX.Y.Z.apk.sha256` to the GitHub release.

---

## Making the repository public (maintainers)

Right **after** switching the repository to public (Settings → General → Danger Zone → Change visibility):

1. **Settings → Code security** (called **Advanced Security** in newer GitHub settings): enable **Private vulnerability reporting** (or run `gh api -X PUT repos/TalGoodman/skyloom-weather/private-vulnerability-reporting`), so the **Report a vulnerability** button described in [SECURITY.md](SECURITY.md) works.
2. On the same page, enable **Dependabot alerts** and **Dependabot security updates**.
3. On the same page, enable **Secret scanning** and **Push protection**.
4. Nothing to do for **CodeQL**: the [CodeQL workflow](.github/workflows/codeql.yml) skips its analysis while the repository is private and starts running automatically once it is public.

---

## Security

To report a vulnerability, please use private vulnerability reporting as described in [SECURITY.md](SECURITY.md). Do not describe a suspected vulnerability in a public issue.

Automated checks in GitHub Actions:

- Secret scanning with **gitleaks** over the full git history and **detect-secrets** over the tracked files
- Workflow linting with **zizmor** and **actionlint**
- **Gradle wrapper validation**
- **OSV-Scanner** vulnerability scan of the release runtime dependencies
- **CodeQL** code scanning (once the repository is public)
- **Dependabot** version updates
- Android security unit tests (debug and release variants)
- Release APK checks: signed (APK Signature Scheme v2+) by a single non-debug certificate — pinned to `RELEASE_CERT_SHA256` when that variable is set — not debuggable, and versionName matches the tag

---

## Third-party licenses

The APK bundles the following third-party components. All license texts below ship inside the APK and can be read in the app under **Settings → Open-source licenses**.

| Component | Copyright | License | License file |
|---|---|---|---|
| AndroidX / Jetpack libraries (Jetpack Compose, Material 3, Activity, Core, Lifecycle, Navigation, Room, SQLite, DataStore, …) | The Android Open Source Project | Apache 2.0 | [`Apache-2.0-libraries.txt`](app/src/main/assets/licenses/Apache-2.0-libraries.txt) |
| Kotlin standard library, kotlinx.coroutines, kotlinx.serialization, JetBrains Java Annotations | JetBrains s.r.o. and Kotlin contributors | Apache 2.0 | [`Apache-2.0-libraries.txt`](app/src/main/assets/licenses/Apache-2.0-libraries.txt) |
| OkHttp (with logging interceptor), Okio, Retrofit (with kotlinx.serialization converter) | Square, Inc. | Apache 2.0 | [`Apache-2.0-libraries.txt`](app/src/main/assets/licenses/Apache-2.0-libraries.txt) |
| Guava ListenableFuture, JSpecify annotations | The Guava Authors; The JSpecify Authors | Apache 2.0 | [`Apache-2.0-libraries.txt`](app/src/main/assets/licenses/Apache-2.0-libraries.txt) |
| Google Play services Location (`play-services-location`, `-base`, `-basement`, `-tasks`) and the third-party components it includes | Google LLC | [Android Software Development Kit License](https://developer.android.com/studio/terms) | [`Google-Play-services.txt`](app/src/main/assets/licenses/Google-Play-services.txt) |
| Public Suffix List (compiled copy bundled in OkHttp) | Public Suffix List contributors | MPL 2.0 | [`Other-notices.txt`](app/src/main/assets/licenses/Other-notices.txt) |
| Protocol Buffers Java runtime (repackaged in AndroidX DataStore) | Google Inc. | BSD 3-Clause | [`Other-notices.txt`](app/src/main/assets/licenses/Other-notices.txt) |
| JetBrains Mono font | 2020 The JetBrains Mono Project Authors | SIL OFL 1.1 | [`JetBrainsMono-OFL.txt`](app/src/main/assets/licenses/JetBrainsMono-OFL.txt) |
| Outfit font | 2021 The Outfit Project Authors | SIL OFL 1.1 | [`Outfit-OFL.txt`](app/src/main/assets/licenses/Outfit-OFL.txt) |
| Plus Jakarta Sans font | 2020 The Plus Jakarta Sans Project Authors | SIL OFL 1.1 | [`PlusJakartaSans-OFL.txt`](app/src/main/assets/licenses/PlusJakartaSans-OFL.txt) |

Weather, air quality and place-search data are fetched at runtime and are not bundled; see [Data Attribution](#data-attribution). See [NOTICE](NOTICE) for details, including the AI-generated images bundled with the app.

---

## Data Attribution

- **Weather data by [Open-Meteo.com](https://open-meteo.com/)** (forecast and historical weather), licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) — see [Open-Meteo's licence page](https://open-meteo.com/en/licence).
- **Air quality** data comes from the [Copernicus Atmosphere Monitoring Service](https://atmosphere.copernicus.eu/) (CAMS) — CAMS European air quality forecasts (ENSEMBLE data) and CAMS global atmospheric composition forecasts — via Open-Meteo.
- **Place search** (geocoding) is based on data from [GeoNames](https://www.geonames.org/), licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/), via Open-Meteo.

The app shows a "Weather data by Open-Meteo.com" link on the dashboard, next to the weather data, and the full data credits under **Settings → Open-source licenses**.

Open-Meteo's free API is for non-commercial use only; a monetised or commercial version of this app would need one of [their paid plans](https://open-meteo.com/en/pricing).

---

## License

The project's own source code is licensed under the [Apache License 2.0](LICENSE). Copyright 2026 Tal Goodman. See [NOTICE](NOTICE).

Bundled third-party libraries and fonts remain under their own licenses (see [Third-party licenses](#third-party-licenses) and [`app/src/main/assets/licenses/`](app/src/main/assets/licenses/)), and the weather data comes from Open-Meteo under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) (see [Data Attribution](#data-attribution)).
