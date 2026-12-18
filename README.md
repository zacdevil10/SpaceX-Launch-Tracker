<p align="center">
  <a href="https://github.com/zacdevil10/SpaceX-Launch-Tracker/actions/workflows/ci.yml?query=branch%3Adev">
    <img src="https://img.shields.io/github/actions/workflow/status/zacdevil10/SpaceX-Launch-Tracker/ci.yml?branch=dev&style=for-the-badge&label=CI">
  </a>
  <a href="https://github.com/zacdevil10/SpaceX-Launch-Tracker/releases">
    <img src="https://img.shields.io/github/v/release/zacdevil10/spacex-launch-tracker?style=for-the-badge">
  </a>
  <a href="https://play.google.com/store/apps/details?id=uk.co.zac_h.spacex">
    <img src="https://img.shields.io/badge/Google-Play-green.svg?style=for-the-badge">
  </a>
  <a href="https://github.com/zacdevil10/SpaceX-Launch-Tracker/releases/latest">
    <img src="https://img.shields.io/badge/Direct-Download-red.svg?style=for-the-badge">
  </a>
  <a href="https://www.buymeacoffee.com/spacexlaunch">
    <img src="https://img.shields.io/badge/Buy%20me%20a-coffee-orange.svg?style=for-the-badge">
  </a>
</p>

<p align="center">
  <img src="core/ui/src/main/ic_launcher-playstore.png" width="300px">
</p>

# Max-Q

Max-Q is an unofficial tracker for SpaceX launches on Android phones, tablets, Android TV and
Wear OS. It used to be called SpaceX Launch Tracker. Launch, vehicle and astronaut data comes from
[Launch Library 2](https://thespacedevs.com/llapi) by The Space Devs, and articles from the
[Spaceflight News API](https://spaceflightnewsapi.net).

This app is not affiliated with SpaceX.

<p align="center">
  <img src="screenshots/01.png" width="300px">
  <img src="screenshots/02.png" width="300px">
</p>

<!--
  Screenshot placeholders. The two images above are from an older version of the app. Replace them
  and uncomment the block below once the new images are in screenshots/.

<p align="center">
  <img src="screenshots/phone.png" width="250px" alt="Launch list on a phone">
  <img src="screenshots/tablet.png" width="500px" alt="Launch list and details side by side on a tablet">
</p>
<p align="center">
  <img src="screenshots/tv.png" width="500px" alt="Next launch on Android TV">
  <img src="screenshots/wear.png" width="200px" alt="Next launch tile on Wear OS">
  <img src="screenshots/xr.png" width="500px" alt="The app on an Android XR headset">
</p>
-->

## Features

- **Launches** - Upcoming and past launches, with a countdown to the next one and full details for
  each launch.

- **Launch alerts** - Notifications as a launch approaches, with quiet hours for when you don't
  want to be disturbed. No account is needed.

- **Calendar events** - Add a launch to your calendar from its details.

- **News** - The latest spaceflight articles.

- **Vehicles and astronauts** - A catalogue of SpaceX rockets, boosters and spacecraft, and the
  astronauts who have flown on them.

- **Company** - Facts and figures about SpaceX.

## Devices

- **Phone and tablet** - The layout adapts to the window: a bottom bar on a phone, a navigation
  rail on a larger screen, and the list and its details side by side when there is room.

- **Android TV** - A launch screen built for the remote, included in the same download.

- **Wear OS** - A watch app with the launch list and details, a next-launch tile and a countdown
  complication. It gets its launches from the phone.

- **Android XR** - A headset runs the app as a large window with the two-pane layout.

## Download

Get the app from [Google Play](https://play.google.com/store/apps/details?id=uk.co.zac_h.spacex)
or from the [latest release](https://github.com/zacdevil10/SpaceX-Launch-Tracker/releases/latest).

## Building

The app needs JDK 21.

```sh
./gradlew :app:assembleDevDebug   # phone, tablet and TV
./gradlew :wear:assembleDebug     # Wear OS
```

The tracked `app/google-services.json` is a placeholder, so the app builds without a Firebase
project, but launch alerts need real config. [AGENTS.md](AGENTS.md) describes the modules, the
data flow and the conventions, and [docs/RELEASING.md](docs/RELEASING.md) covers releases.

Launch alerts are sent by a separate Cloudflare Worker,
[spacex-launch-alerts](https://github.com/zacdevil10/spacex-launch-alerts).

## Contributing

Branch from `dev` and open pull requests against `dev`. CI builds, lints and runs the unit tests.

## Licence

Released under the [GNU General Public License v3.0](LICENSE).
