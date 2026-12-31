# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

LahLah MRT (1.1: "MRT Route Planner", 1.0: "SGMRT Singapore MRT Planner") is a native Android app, Kotlin + Jetpack Compose + Material 3, that plans a route between Singapore MRT stations, shows the train moving along it, and rings an alarm at the destination. Routing runs entirely on the device from a network model written in code. Live train service alerts and platform crowd levels are optional extras fetched from LTA DataMall (`TrainServiceAlerts` and `PCDRealTime`) with plain `HttpURLConnection` and `org.json`. There is no backend of our own and no local database. The iOS twin is at `/Users/alfredang/projects/tertiary/mobile/iOS/lahlahmrtapp`.

## Identity (do not change)

- `applicationId`: `com.tertiaryinfotech.sgmrtplanner`
- `namespace`: `com.tertiaryinfotech.sgmrt`. It differs from the applicationId, so source lives in `app/src/main/java/com/tertiaryinfotech/sgmrt/`.
- The manifest meta-data name `com.tertiaryinfotech.sgmrt.LTA_ACCOUNT_KEY` is a literal string that `LTADataMallClient` reads; it follows the namespace, not the applicationId.
- Published on the corporate Google Play account only (Tertiary Infotech Academy Pte Ltd). Never upload from a personal account.
- Current version: `versionName` 1.2, `versionCode` 3, minSdk 26, target/compileSdk 36.

## Commands

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
export ANDROID_HOME="$HOME/Library/Android/sdk"

./gradlew :app:assembleDebug     # debug APK -> app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:testDebugUnitTest # unit tests
./gradlew :app:lintDebug         # Android lint
./gradlew :app:bundleRelease     # AAB -> app/build/outputs/bundle/release/app-release.aab
```

Single module `:app` (root project name `SGMRT`), Gradle wrapper 8.14.3, AGP 8.13.0, Kotlin 2.0.21, JDK 17. Versions live in `gradle/libs.versions.toml`. Only the Unix `gradlew` is present (no `gradlew.bat`).

Unit tests are in `app/src/test`: `NetworkTest.kt` (network, routing) and `JourneyTrackerTest.kt` (train position, arrival).

Release: `source ~/.config/tertiary/google-play.env`, then `python3 scripts/play_release.py --track production --dry-run`, then again without `--dry-run`. Listing text is `store/listing.json`, graphics are `play-assets/`, and the notes are the bullets of the top `CHANGELOG.md` entry (Play's limit is 500 characters).

## Architecture

- `MainActivity.kt` sets `SGMRTApp` (`ui/SGMRTApp.kt`), a `Scaffold` with four bottom tabs in local state: Route (`JourneyPlannerScreen`), Lines (`LinesScreen`), Map (`NetworkMapScreen`) and About (`AboutScreen`). No navigation library.
- `data/MRTNetwork.kt`: the network is declared in code as ordered station lists per `MRTLine` (NSL, EWL, NEL, CCL, DTL, TEL). Station ids are the lowercased name with spaces replaced by hyphens. Edge minutes come from the distance between stations, at least 2.
- `data/StationCoordinates.kt`: a position for every station id. It drives the nearest station, the running times, the maps and arrival detection, so a new station needs an entry here too.
- `data/RoutePlanner.kt`: shortest path over track edges, with `TRANSFER_PENALTY` (4 minutes) for a change. Esplanade to Bayfront needs a change at Promenade although both are Circle Line.
- `viewmodel/JourneyPlannerViewModel.kt`: one `StateFlow<JourneyPlannerUiState>`. `refreshLiveData()` fetches alerts and crowd levels for at most three lines on the route.
- `ride/`: the running journey. `Ride` is process-wide state, `RideService` is the `location` foreground service that keeps it alive when the phone is locked, `JourneyTracker` turns GPS fixes and running time into a train position, and `AlarmSound` rings on the alarm channel. Arrival is confirmed by GPS near the destination, or estimated when the running time is up.
- `ui/MapDrawing.kt`: the drawing shared by the route map and the network map. Both are drawn from the app's own data.
- `data/LTADataMallClient.kt`: reads the account key from the manifest meta-data at runtime and sends it as the `AccountKey` header.
- `ui/Theme.kt`: the light LahLah Ember colours (`Ember`). Text on the ember orange is dark, never white.

Config and secrets:

- `local.properties` key `LTA_ACCOUNT_KEY` becomes the manifest placeholder `${ltaAccountKey}`. It is not a `BuildConfig` field. Everything else works without it.
- `keystore.properties` keys `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD` configure release signing. If the file or `RELEASE_STORE_FILE` is missing, the release build is left unsigned. The keystore is `sgmrt-upload-keystore.jks` at the repo root. Both are gitignored.

## Gotchas

- Live data must never crash the app. Version 1.0 crashed on open when LTA was unreachable because a failed `async` child escaped the surrounding `try/catch`. Each live call in `refreshLiveData()` is now wrapped in its own `runCatching`; keep that pattern for any new network call.
- `AboutScreen` opens links inside `runCatching` because a device with no browser crashed in 1.0.
- Adding or renaming a station or line is a code change in `MRTNetwork.kt` and `StationCoordinates.kt` (and `MRTLine` in `model/MRTModels.kt` for a new line). Interchanges work only if the station name is spelled identically on every line.
- The bundled LTA System Map PDF was removed in 1.1. The Map tab draws the network itself and links to LTA's official map. Do not reintroduce the LTA map image or upload anything from `play-assets/obsolete/` (files there are named `OLD_NAME` and `DO_NOT_UPLOAD`).
- Google Play has a foreground service declaration for the location service (App content, task "Navigation"). Its demo video is `play-assets/alarm-demo.mp4`, linked through jsDelivr at commit `ff50f77`. Keep that commit reachable: do not rewrite the history of `main`.
- `scripts/play_release.py` refuses a missing foreground service declaration with a 403. A new service type needs the draft route: `--release-status draft --skip-listing`, then open the draft's "Go to declaration" link in the console, then the normal run.
- The 1.1 rename away from "SGMRT" and the notice "not affiliated with, endorsed by, or operated by LTA, SMRT or SBS Transit" were made for the Play Impersonation policy. Keep the name and notice in the app and the listing.
- Government data attribution: in the app it is the "Data: LTA DataMall" credit with the `https://datamall.lta.gov.sg` link in `ui/AboutScreen.kt`. In the store listing it is the "Data:" and "Independent app." paragraphs of `store/listing.json`. Graphics are in `play-assets/`.
- The release build type is not minified. Record each release in `CHANGELOG.md` with `versionName` and `versionCode`.
