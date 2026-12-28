# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

MRT Route Planner (formerly "SGMRT Singapore MRT Planner") is a native Android app, Kotlin + Jetpack Compose + Material 3, that plans the shortest route between Singapore MRT stations. Routing runs entirely on the device from a network model written in code. Live train service alerts and platform crowd levels are optional extras fetched from LTA DataMall (`TrainServiceAlerts` and `PCDRealTime`) with plain `HttpURLConnection` and `org.json`. There is no backend of our own and no local database. The iOS twin is at `/Users/alfredang/projects/tertiary/mobile/iOS/sgmrtapp`.

## Identity (do not change)

- `applicationId`: `com.tertiaryinfotech.sgmrtplanner`
- `namespace`: `com.tertiaryinfotech.sgmrt`. It differs from the applicationId, so source lives in `app/src/main/java/com/tertiaryinfotech/sgmrt/`.
- The manifest meta-data name `com.tertiaryinfotech.sgmrt.LTA_ACCOUNT_KEY` is a literal string that `LTADataMallClient` reads; it follows the namespace, not the applicationId.
- Published on the corporate Google Play account only (Tertiary Infotech Academy Pte Ltd). Never upload from a personal account.
- Current version: `versionName` 1.1, `versionCode` 2, minSdk 26, target/compileSdk 36.

## Commands

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
export ANDROID_HOME="$HOME/Library/Android/sdk"

./gradlew :app:assembleDebug     # debug APK -> app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:lintDebug         # Android lint
./gradlew :app:bundleRelease     # AAB -> app/build/outputs/bundle/release/app-release.aab
```

Single module `:app` (root project name `SGMRT`), Gradle wrapper 8.14.3, AGP 8.13.0, Kotlin 2.0.21, JDK 17. Versions live in `gradle/libs.versions.toml`. Only the Unix `gradlew` is present (no `gradlew.bat`).

There are no tests: no `app/src/test`, no `app/src/androidTest`, and no test dependencies. There is no release script; the AAB is uploaded through the Play Console.

## Architecture

- `MainActivity.kt` sets `SGMRTApp` (`ui/SGMRTApp.kt`), a `Scaffold` with three bottom tabs held in local state: Route (`JourneyPlannerScreen`), Lines (`LinesScreen`) and About (`AboutScreen`). No navigation library.
- `data/MRTNetwork.kt`: the whole network is declared in code as ordered station lists per `MRTLine` (NSL, EWL, CGL, NEL, CCL, CEL, DTL, TEL). `NetworkBuilder` derives stations, interchange membership and a bidirectional adjacency map. Station ids are the lowercased name with spaces replaced by hyphens. Every edge is 2 minutes, except edges touching Changi Airport, which are 6.
- `data/RoutePlanner.kt`: shortest path over (station, line) states with a 4 minute penalty for changing line, then groups edges into per-line `RouteStep`s. The transfer count is steps minus one.
- `viewmodel/JourneyPlannerViewModel.kt`: an `AndroidViewModel` exposing one `StateFlow<JourneyPlannerUiState>`. It also exposes `network`, which the Lines tab reads directly. `refreshLiveData()` fetches alerts and crowd density for at most three lines on the route.
- `data/LTADataMallClient.kt`: reads the account key from the manifest meta-data at runtime and sends it as the `AccountKey` header.

Config and secrets:

- `local.properties` key `LTA_ACCOUNT_KEY` becomes the manifest placeholder `${ltaAccountKey}`. It is not a `BuildConfig` field. Route planning and the Lines tab work without it.
- `keystore.properties` keys `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD` configure release signing. If the file or `RELEASE_STORE_FILE` is missing, the release build is left unsigned. The keystore is `sgmrt-upload-keystore.jks` at the repo root. Both are gitignored.

## Gotchas

- Live data must never crash the app. Version 1.0 crashed on open when LTA was unreachable because a failed `async` child escaped the surrounding `try/catch`. Each live call in `refreshLiveData()` is now wrapped in its own `runCatching`; keep that pattern for any new network call.
- `AboutScreen` opens links inside `runCatching` because a device with no browser crashed in 1.0.
- Adding or renaming a station or line is a code change in `MRTNetwork.kt` (and `MRTLine` in `model/MRTModels.kt` for a new line). Interchanges work only if the station name is spelled identically on every line.
- The bundled LTA System Map PDF was removed in 1.1 and replaced by the Lines tab. `README.md` still mentions a bundled map PDF and a two-tab UI; that is out of date. Do not reintroduce the LTA map image or upload anything from `play-assets/obsolete/` (files there are named `OLD_NAME` and `DO_NOT_UPLOAD`).
- The rename and the notice "not affiliated with, endorsed by, or operated by LTA, SMRT or SBS Transit" were made for the Play Impersonation policy. Keep the name and notice in the app and the listing.
- Government data attribution: in the app it is the "Data: LTA DataMall" credit with the `https://datamall.lta.gov.sg` link in `ui/AboutScreen.kt`. In the store listing it is the "Data:" and "Independent app." paragraphs of `play-listing.txt`, which is the source for the Play listing text. Graphics are in `play-assets/`.
- The release build type is not minified. Record each release in `CHANGELOG.md` with `versionName` and `versionCode`.
