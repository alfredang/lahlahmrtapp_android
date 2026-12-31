# Changelog

All notable changes to LahLah MRT (MRT Route Planner in 1.1, SGMRT Singapore MRT Planner in 1.0) are documented here.
Format: [Keep a Changelog](https://keepachangelog.com).

## [1.2] — 2026-12-31 · versionCode 3

- New name and look: MRT Route Planner is now LahLah MRT
- Arrival alarm: tap Start journey and the phone rings when you reach your stop, also when it is locked
- Watch your train move along the route on the map
- The start is filled in with your nearest station
- Latest network: the full Circle Line loop, Bedok South, Sungei Bedok and Xilin
- Zoomable map of the whole network
- More realistic travel times

### Play submission
- Production, published 2026-12-31.

## [1.1] — 2026-11-04 · versionCode 2

### Fixed
- App no longer crashes on open when live LTA data can't be fetched (offline, DNS failure,
  HTTP error). The alerts request ran in an `async` child whose failure escaped the
  surrounding `try/catch`; each live-data call is now caught on its own and the route planner
  keeps working with a notice.
- Opening an About link no longer crashes on devices without a browser.

### Changed
- Renamed to **MRT Route Planner** and added an independence notice: not affiliated with,
  endorsed by, or operated by LTA, SMRT or SBS Transit (Play Impersonation policy).
- Replaced the bundled LTA System Map PDF with an in-app **Lines** tab listing every line and
  its stations, drawn from the app's own network data.
- About screen data credit now reads "Data: LTA DataMall" with a link to datamall.lta.gov.sg.

## [1.0] — 2026-09-12 · versionCode 1

### Added
- Plan routes across Singapore's MRT network with estimated journey times and transfers.
- View the bundled MRT network map in the app.
- View clear LTA DataMall attribution and the official source link from the About screen.

### Play submission
- Production track targeting Singapore. Sent to Google for review on 2026-09-12.
