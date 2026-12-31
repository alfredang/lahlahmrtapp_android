<div align="center">

<img src="play-assets/icon-512.png" alt="LahLah MRT icon" width="112">

# LahLah MRT (Android)

[![Android](https://img.shields.io/badge/Android-26%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Gradle](https://img.shields.io/badge/Gradle-Android%20Plugin%208.13.0-02303A?logo=gradle&logoColor=white)](https://gradle.org/)
[![License](https://img.shields.io/badge/License-Not%20specified-lightgrey)](#license)

**Plan a Singapore MRT trip, watch your train move along the route, and get an alarm when you reach your stop.**

<p><a href="https://play.google.com/store/apps/details?id=com.tertiaryinfotech.sgmrtplanner"><img alt="Get it on Google Play" src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" height="80"></a></p>

[![Get it on Google Play](https://img.shields.io/badge/Get%20it%20on-Google%20Play-414141?logo=googleplay&logoColor=white)](https://play.google.com/store/apps/details?id=com.tertiaryinfotech.sgmrtplanner)

**[Get it on Google Play →](https://play.google.com/store/apps/details?id=com.tertiaryinfotech.sgmrtplanner)**

[Report Bug](https://github.com/alfredang/lahlahmrtapp_android/issues) |
[Request Feature](https://github.com/alfredang/lahlahmrtapp_android/issues)

</div>

## Screenshots

| Route | On the way | Arrival alarm | Map | Lines |
|---|---|---|---|---|
| ![](play-assets/screenshots/01-route.png) | ![](play-assets/screenshots/02-riding.png) | ![](play-assets/screenshots/03-alarm.png) | ![](play-assets/screenshots/04-map.png) | ![](play-assets/screenshots/05-lines.png) |

## About

LahLah MRT is the Android version of [LahLah MRT for iPhone and iPad](https://github.com/alfredang/lahlahmrtapp). Routing runs entirely on the phone; there is no account and no server of ours. Independent app: not affiliated with, endorsed by, or operated by LTA, SMRT or SBS Transit.

- **Nearest station filled in.** The start is set to the MRT station closest to you.
- **Route planning** across 149 stations on six lines, with time, stops and changes.
- **Live train on the map.** Tap Start journey and the train moves along your route, corrected by GPS where there is a signal and by running time in the tunnels.
- **Arrival alarm** that rings at your destination, also when the phone is locked.
- **Network map** you can zoom, and a list of every line and station.
- **Train service alerts and crowd levels** from LTA DataMall (optional, needs a key).

The network includes the closed Circle Line loop (July 2026) and Bedok South, Sungei Bedok and Xilin (December 2026). LRT lines are not included.

## Tech Stack

| Area | Technology |
| --- | --- |
| Language | Kotlin 2.0.21 |
| UI | Jetpack Compose, Material 3 |
| Android | Android Gradle Plugin 8.13.0, minSdk 26, targetSdk 36 |
| Journey | Location foreground service, `LocationManager` (no Play Services) |
| Data | MRT network in code, optional LTA DataMall API |
| Tests | JUnit 4 |

## Architecture

```text
ui/         Compose screens: Route, Lines, Map, About
   |
viewmodel/  JourneyPlannerViewModel: chosen stations, route, live LTA data
   |
ride/       Ride + RideService: the running journey, train position, arrival alarm
   |
data/       MRTNetwork, RoutePlanner, StationCoordinates, LocationSource, LTADataMallClient
```

## Project Structure

```text
.
|-- app/src/main/java/com/tertiaryinfotech/sgmrt/   # data, model, ride, ui, viewmodel
|-- app/src/test/                                   # network, routing and journey tests
|-- play-assets/                                    # Play Store icon, graphics, screenshots
|-- scripts/play_release.py                         # Google Play release
|-- store/listing.json                              # Play Store listing text
|-- CHANGELOG.md
`-- README.md
```

## Getting Started

### Prerequisites

- Android Studio with Android SDK installed
- JDK 17, or Android Studio's bundled JBR
- Android emulator or physical Android device
- Optional: LTA DataMall account key for live train service alerts and crowd density

### Configure

Create `local.properties` at the project root:

```properties
sdk.dir=/Users/your-user/Library/Android/sdk
LTA_ACCOUNT_KEY=
```

Set `LTA_ACCOUNT_KEY` to an LTA DataMall account key to enable live alerts and crowd density. Everything else works without it.

### Build

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew assembleDebug
```

The debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

### Install on a Connected Device

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Test

```bash
./gradlew :app:testDebugUnitTest
```

## Deployment

Build the signed App Bundle with `./gradlew :app:bundleRelease`, then publish it with `scripts/play_release.py --track production` (add `--dry-run` to check first). The release notes come from the top entry of [`CHANGELOG.md`](CHANGELOG.md), the listing text from [`store/listing.json`](store/listing.json) and the graphics from [`play-assets/`](play-assets/).

Local signing files are intentionally ignored by Git:

- `local.properties`
- `keystore.properties`
- `*.jks`
- `*.keystore`

## Contributing

1. Fork the repository.
2. Create a feature branch.
3. Build and test the Android app locally.
4. Open a pull request with a clear summary and screenshots for UI changes.

## Developed By

Tertiary Infotech Academy Pte. Ltd.

## License

No license has been specified yet.

## Acknowledgements

- LTA DataMall for optional live service and crowd data
- Android, Kotlin, and Jetpack Compose open-source ecosystems
