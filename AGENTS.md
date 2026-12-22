# Max-Q: guide for AI agents

Max-Q is an unofficial SpaceX launch tracker for Android (`uk.co.zac_h.spacex`). It used to be
called SpaceX Launch Tracker. The repository, application id, modules and class names
(`SpaceXApp`, `SpaceXTheme`) keep the old name, and only what users see says Max-Q. The phone's
launcher activity alone is labelled "Max-Q (SpaceX)" (`launcher_name`) so people who installed the
old name can still find the app. The application label (`app_name`) stays Max-Q, and so do TV and
Wear, which are new. The app's icon is in `:core:ui` and the TV banner (320x180, opaque) in `:app`.
One codebase ships a phone and tablet app, an Android TV screen in the same bundle, and a separate
Wear OS app. Everything is Kotlin and Jetpack Compose, with Hilt for injection.

[HANDOFF.md](HANDOFF.md) is the dated companion to this file: what is in progress, what was
decided and why, and what to do next. This file holds what stays true; that one goes stale.
`CLAUDE.md` only imports this file, so edit this one.

**Every change keeps both files current.** This is the developer's rule, and it applies to every
pull request in this repository, whoever or whatever writes it:

- When a change makes something in this file wrong or incomplete (a module, a command, a rule, a
  service, a number), fix it in the same pull request.
- Update HANDOFF.md in the same pull request too: move what the change finishes out of its open
  pull requests and next steps, record a new decision with its reason, and add any new gotcha.
  When the facts it is dated against have moved, update its date line.
- The Worker repository has its own `AGENTS.md` and `HANDOFF.md` under the same rule. A change
  there that affects what these files say (the payload, topics, when alerts are sent) needs a
  pull request here as well, and so does one in the website repository, which has no agent docs.
- A change that touches nothing these files describe leaves them alone. Don't edit them for the
  sake of it.

## Goals and constraints

- **What it is for.** A free, open source (GPL-3.0) hobby app by one developer, on Google Play as
  `uk.co.zac_h.spacex` and as APKs on GitHub releases. It shows upcoming and past launches with a
  countdown, launch details, news, vehicles and astronauts, and sends launch alerts.
- **It must cost nothing to run.** Every service is on a free tier: Launch Library's free API in
  the app, Cloudflare Workers and D1, Firebase Cloud Messaging, GitHub Pages and GitHub Actions.
  Don't add anything that needs a paid plan or a card on file. Firebase scheduled functions were
  ruled out for that reason.
- **No accounts and no user data.** The app has no sign-in, and the alerts Worker stores no user
  or device. Alerts go to FCM topics the phone subscribes to. Keep it that way.
- **Launch Library allows 15 calls an hour per IP** without a key, and the app ships no key. This
  shapes the whole data layer: see [Data flow](#data-flow).
- **The name is Max-Q** because the developer doesn't own the SpaceX brand. Don't put "SpaceX
  Launch Tracker" back into anything a user sees, and don't use SpaceX's trademarks (Falcon,
  Starship, Dragon, Starlink) as branding. Play can't change an application id, so
  `uk.co.zac_h.spacex` and the code names stay.
- **The app only covers SpaceX launches today.** Supporting every launch provider is wanted
  later, after the current app has been refined. Don't start it unasked: see HANDOFF.md.

## Repositories and services

Three repositories make up the system. All three are public, so nothing secret goes in any of
them.

| Repository | What it is | Default branch | A merge to it |
| --- | --- | --- | --- |
| `zacdevil10/SpaceX-Launch-Tracker` | This app | `master` (work goes to `dev`) | `dev`: test build to Firebase App Distribution. `master`: release to Play's testing tracks |
| `zacdevil10/spacex-launch-alerts` | Cloudflare Worker (TypeScript, D1) that sends launch alerts | `main` | Deploys to production |
| `zacdevil10/SpaceX-Launch-Tracker-Web` | Static site at `spacex.zac-h.co.uk`, served by GitHub Pages | `master` | Publishes the live site |

Because a merge to the Worker's `main` or the site's `master` goes live at once, open a pull
request there and leave the merge to the developer.

| Service | Used for | Where it is called from |
| --- | --- | --- |
| Launch Library 2.3.0, `ll.thespacedevs.com` | Launches, vehicles, astronauts, the agency | `:network`, and the Worker with its own key (45 calls an hour) |
| Launch Library development server, `lldev.thespacedevs.com` | Same API, not rate limited, data can be stale | Debug tools menu, baseline profile builds, the staging Worker |
| Spaceflight News API | Articles | `:network` |
| Firebase Cloud Messaging | Launch alerts, sent to topics | The Worker sends, `:core:notifications` receives |
| Firebase Crashlytics and App Distribution | Crash reports, test builds from `dev` | `:app`, `app-distribution.yml` |
| Cloudflare Workers and D1 | The alerts Worker and its database | `spacex-launch-alerts` |
| Google Play Developer API | Uploading releases | `release.yml` |
| GitHub Pages | The site, and the `assetlinks.json` that verifies app links | `SpaceX-Launch-Tracker-Web` |

There are two Firebase projects, one per `firebaseEnv` flavour. FCM topics belong to one project,
so the staging Worker holds the dev project's service account and production holds the prod one. A
message sent with the wrong project's key is accepted and reaches nobody.

## Modules

The module list is `settings.gradle.kts`. Shared build setup lives in the convention plugins under
`build-logic/` and versions in `gradle/libs.versions.toml`.

| Module | Kind | What it holds |
| --- | --- | --- |
| `:app` | Android app | Phone, tablet and TV entry points, the Navigation 3 host, deep links, Wear publishing, the background refresh, the debug tools menu |
| `:wear` | Wear OS app | Launch list and detail, the next-launch tile, the countdown complication |
| `:baselineprofile` | Device test | Baseline profile journeys and startup and scrolling benchmarks for `:app` |
| `:feature:launch` | Android library | Launch list and launch details |
| `:feature:news` | Android library | News articles |
| `:feature:assets` | Android library | Vehicles and astronauts |
| `:feature:settings` | Android library | Settings (theme, launch alerts, quiet hours), its grouped rows (`SettingsComponents.kt`) and the Company screen |
| `:feature:tv` | Android library | The TV screen, built with Compose for TV |
| `:feature:widget` | Android library | The next launch home screen widget, built with Glance |
| `:core:ui` | Android library | Phone theme (`SpaceXTheme`), shared composables, preview annotations |
| `:core:common` | Android library | Shared screen helpers: filters, `UiState` and `UiStateContent`, date and string utilities |
| `:core:data` | Android library | Repositories, and the mappers from network DTOs to models |
| `:core:database` | Android library | Room database, entities and DAOs |
| `:core:testing` | Android library | Unit test helpers: `MainDispatcherRule`, fakes, model fixtures. Test dependency only |
| `:core:notifications` | Android library | Launch alerts: FCM service, topics, rules, notification posting |
| `:core:model` | Kotlin JVM | App-owned models. No Android, no Compose |
| `:core:wearsync` | Kotlin JVM | Paths and payload format the phone sends the watch |
| `:network` | Android library | Retrofit services, generated Launch Library DTOs, the stores that keep Room up to date |

### Dependency rules

- Feature modules never depend on each other, and never on `:network`. They get data from
  repositories in `:core:data` as `:core:model` types.
- Only `:core:data` and `:app` see `:network`. Generated DTOs (`...Dto`) stop at the mappers in
  `:core:data`.
- `:core:model` and `:core:wearsync` stay pure Kotlin so every form factor can use them and their
  tests run on the JVM.
- `:feature:tv` uses the TV Material theme (`TvTheme`), never `SpaceXTheme` from `:core:ui`.
- `:wear` depends only on `:core:wearsync` (and `:core:model` through it). The watch makes no
  network calls: the phone sends it launches over the Wear Data Layer.
- `:core:testing` is only ever a `testImplementation` dependency.
- Declare module dependencies as `project(":core:data")`, not `projects.core.data`. The CI script
  reads those strings to build the dependency graph and fails on type-safe accessors.

## Data flow

Launch Library 2.3.0 (`ll.thespacedevs.com`) is the main API, and Spaceflight News supplies
articles. Launch Library's free tier allows 15 calls an hour per IP, and most of the data layer
exists to stay inside that.

- Room is the source of truth. Screens observe the database through a repository, and the stores in
  `network/.../store` (`LaunchStore`, `AssetStore`, `ListStore`) refresh it only when it is stale.
- `CallBudget` counts calls so automatic refreshes stop before they use calls the user needs:
  of `LIMIT` 15 an hour, `RESERVED_FOR_SCREENS` 4 are kept for screens the user opens. After a
  429, `RateLimitInterceptor` answers locally until the wait is over, so a throttled app makes no
  calls. Don't add calls, polling or eager refreshes without accounting for the limit.
- How old data may get before it is fetched again is in `Freshness`
  (`network/.../store/Freshness.kt`): upcoming launches 15 minutes, past launches 1 hour, boosters
  6 hours, spacecraft, astronauts and the agency 1 day. The next launch is fetched on its own (one
  call) when the app comes to the foreground and its copy is over a minute old, then every 10
  minutes while the screen is visible, or every 5 within an hour of launch. Manual refreshes share
  a 30 second cooldown. Nothing polls while the app is closed, apart from `UpcomingRefreshWorker`
  described under [Other form factors](#navigation-and-layout).
- Launches are stored one row per launch in the `launches` table. Whether a launch is upcoming
  comes from its **status**, not its time (`isUpcoming` in `LaunchStore.kt`): Go, TBD, Hold, In
  Flight and TBC stay upcoming even after T-0, so a launch never moves to Past while it is still
  flying. Past launches page by date (`net__lt`) and pick up changes with `last_updated__gte`, so
  a page is fetched once and kept.
- Bump `version` in `SpaceXDatabase` whenever an entity changes. The database only caches what
  the API returns, so it uses a destructive fallback and needs no migrations, but the same version
  with a different schema crashes at start ("Room cannot verify the data integrity").
- Repositories expose plain flows and suspend functions, and a failed fetch throws (a 429 as
  `TooManyRequestsException`). There is no result wrapper in the data layer. A ViewModel turns
  that into what its screen shows: `UiState` from `:core:common` (Loading, Success, Error) for a
  screen that waits for content, built with `uiStateOf { }` or the flow `catch` operator, and
  drawn by `UiStateContent`. Anything that refreshes outside a ViewModel catches the failure
  itself.
- Launch Library DTOs are generated at build time from `network/openapi/launch-library-2.3.0.json`
  into `network/build/`. They are not in git, so a fresh checkout has no `...Dto` classes until
  `:network:generateLaunchLibraryModels` (part of any build) has run. The build first relaxes the
  schema so every property except `id` is nullable, because the API returns nulls the schema
  forbids. The Retrofit service is hand-written.
- Settings live in a Preferences DataStore behind `SettingsRepository`.

## Navigation and layout

The phone app uses Navigation 3. The pieces are all in `:app`:

- `NavKeys.kt`: one `@Serializable` `NavKey` per destination.
- `Navigation.kt`: the `TopLevelNavigation` enum. Each destination's `Placement` decides where it is
  listed and how it opens (`PRIMARY` and `SECONDARY` have their own back stack, `MORE` opens a
  sheet, `OVERLAY` opens full screen on top, as Settings does).
- `TopLevelBackStack.kt`: one back stack per top-level destination, so switching tabs keeps history.
- `SpaceXApp.kt`: the `NavDisplay` and its `entryProvider`. Launches and Assets use
  `ListDetailSceneStrategy`, so the list and its detail sit side by side when there is room.
- `DeepLinks.kt`: Navigation 3 leaves deep links to the app. `https://spacex.zac-h.co.uk/launch/{id}`
  and `/launches` are parsed into a destination and a back stack. Launch alerts open the first.
  They are verified app links, so they depend on the `assetlinks.json` the site hosts: see
  [docs/RELEASING.md](docs/RELEASING.md#app-links).

Layout follows the window width class: a bottom bar when compact, a navigation rail when medium, a
rail with two panes when expanded. Only the navigation host reads `NavigationType` and
`ContentType`. Screens receive what they need as plain parameters, and feature modules never see
navigation keys: they take lambdas such as `onItemClick`.

To add a destination: add a key, add an `entry` in `SpaceXApp.kt`, and add a `TopLevelNavigation`
value if it is top-level. `TopLevelNavigationTest` and `TopLevelBackStackTest` cover the rules.

Other form factors:

- **TV**: `TvActivity` in `:app` (launched by `LEANBACK_LAUNCHER`) shows `TvLaunchScreen` from
  `:feature:tv`. It ships in the phone bundle, so the manifest requires neither touch nor leanback.
- **Wear OS**: `:wear` is its own APK with the same application id, so Play shows one listing.
  `WearLaunchPublisher` and `UpcomingRefreshWorker` in `:app` keep the watch supplied.
- **Home screen widget**: `NextLaunchWidget` in `:feature:widget` shows the next launch from Room
  and never calls Launch Library. Its only request is for the launch's image, its background when
  there is one, which Coil caches. `UpcomingRefreshWorker` refreshes the data every 2 hours while a
  widget is placed or a watch is connected, and `NextLaunchWidgetUpdater` redraws the widget when
  the stored launch changes or its countdown text is due to. What it shows is decided in plain
  Kotlin (`NextLaunchWidgetState`), with tests.
- **Android XR**: there is no XR module on `dev` yet. A headset runs the phone app as a large
  window, so it gets the expanded layout.

## Launch alerts

Alerts come from a separate Cloudflare Worker,
[spacex-launch-alerts](https://github.com/zacdevil10/spacex-launch-alerts), which polls Launch
Library and sends to FCM topics. The app subscribes to topics and holds no account or token on a
server. `:core:notifications` parses the payload, drops stale and repeated alerts, applies quiet
hours and posts the notification. Its text comes from the module's string resources through
`AlertStrings`, so `alertText` stays plain Kotlin and its tests read `strings.xml` directly. The payload format is `PAYLOAD.md` in the Worker repository, and
a change to it needs a matching change in both repositories.

- **Topics** (`AlertTopics`): `all-t1h` for the reminder an hour before a launch with a firm
  time, and `all-changes` for scrubs and new dates. The payload `type` is `reminder`, `scrub` or
  `new_date`. The app drops a payload version or type it doesn't know.
- **Both alert settings are off by default.** A new install is asked once by a dialog over the
  Launches screen. An install that updated into the first version with alerts is not asked.
  To ask everyone again, raise `AlertsPrompt.VERSION`.
- **Subscriptions are reconciled at every app start** (`TopicSubscriptionManager.start`, called
  from `App`). Android's backup can restore the record of subscribed topics to a new install that
  FCM has never subscribed, so the stored record is not trusted across starts.
- **Quiet hours show an alert silently.** They never drop it.
- **The Worker** polls Launch Library on an adaptive schedule (every 15, 10 or 5 minutes depending
  on how close the next launch is), stores each alert in D1 before sending it, and retries a failed
  send for 30 minutes. `GET /status` on either Worker is public and lists the last poll and the 20
  most recent alerts with `sent_at`, which is the first thing to check when an alert seems missing.
  `POST /test?type=reminder|scrub|new_date` sends a sample to the `staging-` topics only and needs
  the `X-Test-Secret` header. The Worker's `AGENTS.md` covers how it works, and its README its
  secrets and setup.
- **More alert types, per-rocket topics and T-24h or T-10m reminders are not built.** They were
  discussed as paid extras. Free alerts should stay useful on their own.

## Flavours and Firebase config

`:app` has one flavour dimension, `firebaseEnv`:

- `dev` subscribes to the Worker's `staging-` topics (`BuildConfig.STAGING_ALERTS`), so it never
  receives real alerts.
- `prod` subscribes to the real topics.

The tracked `app/google-services.json` is a placeholder that lets every variant compile. Real
config goes in `app/src/dev/google-services.json` and `app/src/prod/google-services.json`, which
are ignored by git. A build without them compiles but Firebase fails at runtime.

The Release workflow writes `app/src/prod/google-services.json` from the
`GOOGLE_SERVICES_PROD_JSON_BASE64` secret and fails if it is missing or is the placeholder (see
[docs/RELEASING.md](docs/RELEASING.md)). Only `:app` applies the google-services plugin, so `:wear`
needs no config. A module that starts using Firebase needs the plugin and its own file or secret.

Never commit real Firebase config, API keys, keystores or service account keys, and never print
them. Release signing reads `SPACEX_UPLOAD_*` from the environment or `~/.gradle/gradle.properties`
and falls back to the debug key when they are missing.

Debug builds add a debug tools menu, reached from Settings (`app/src/debug`), which can switch to
the Launch Library development server. `app/src/release` holds an empty stand-in with the same API,
so keep the two `DebugTools` objects in step.

## Build, lint and test

JDK 21 (17 can no longer build it) and the Android SDK, found through `ANDROID_HOME` or
`sdk.dir` in an untracked `local.properties`. A fresh git worktree has no `local.properties`, so
set `ANDROID_HOME` there. Gradle 9.9.4 comes from the wrapper and downloads every dependency on
the first build: there is no separate install step. The configuration cache is on and the daemon
heap is 4 GB (`gradle.properties`), which a full build needs.

Run Gradle on a developer machine, not on a shared cloud runner or sandbox: Maven Central rate
limits those addresses (HTTP 429) and the build fails while resolving dependencies. GitHub Actions
on the pull request is the second check.

```sh
./gradlew :app:assembleDevDebug            # phone and TV, dev flavour
./gradlew :app:assembleProdDebug
./gradlew :wear:assembleDebug
./gradlew :app:lintDevDebug :wear:lintDebug # the apps
./gradlew :core:data:lintDebug             # Android libraries
./gradlew :core:model:lint                 # Kotlin JVM modules
./gradlew detekt                           # every module, or :core:data:detekt for one
./gradlew :app:testDevDebugUnitTest        # the app has flavours
./gradlew :core:data:testDebugUnitTest     # Android libraries
./gradlew :core:model:test                 # Kotlin JVM modules
```

There is no dev server. To run the app, install a debug build on an emulator and start the
activity you want. Always name the emulator's serial: the developer's own phone and watch can be
attached to the same adb, and nothing is installed on a physical device unless they ask.

```sh
./gradlew :app:installDevDebug             # phone, tablet and TV: one APK
adb -s emulator-5554 shell am start -n uk.co.zac_h.spacex/.MainActivity      # phone and tablet
adb -s emulator-5554 shell am start -n uk.co.zac_h.spacex/.tv.TvActivity     # TV screen
./gradlew :wear:installDebug               # needs a Wear OS emulator
```

`ANDROID_SERIAL=emulator-5554` makes the Gradle install tasks pick the same device. The TV screen
is a second activity in the phone APK, so Android Studio's default run configuration opens the
phone activity even on a TV emulator: open the app from the TV launcher or use the command above.
A build with the tracked placeholder `google-services.json` starts, then fails as soon as Firebase
is used ("Please set your Project ID"), so a device test of alerts needs the real dev config.

Release builds of `:app` and `:wear` are shrunk with R8 (`isMinifyEnabled` and `isShrinkResources`),
which debug builds never run, so code can work in debug and break in release. To run R8 alone:

```sh
./gradlew :app:minifyProdReleaseWithR8 :wear:minifyReleaseWithR8
```

Most libraries ship their own keep rules. Add a rule only for something of ours that is found by
name or reflection at runtime, and put it where the code lives: a library's `consumer-rules.pro`
(as `:network` does for its DTOs), or `app/proguard-rules.pro` and `wear/proguard-rules.pro` for
the apps. `:core:model` and `:core:wearsync` are plain JVM modules and can't carry rules, so
rules for their classes go in the apps' files.

Every module runs Android lint and detekt, both set up by the convention plugins. To get the exact
tasks CI would run for a set of files:

```sh
.github/scripts/affected_tasks.py app/src/main/java/uk/co/zac_h/spacex/DeepLinks.kt
.github/scripts/affected_tasks.py --all
```

Before pushing, run what CI will: `./gradlew detekt` for the modules you touched, then the
assemble, lint and test tasks `affected_tasks.py` prints. Run the assemble, lint and R8 groups as
separate Gradle invocations, as CI's jobs do. In one invocation lint can fail with a
`FileNotFoundException` under `build/generated/ksp/release` while R8 rewrites it.

### The alerts Worker and the website

The Worker (`spacex-launch-alerts`) needs Node and no keys for its tests. These run fine anywhere,
cloud sandboxes included.

```sh
npm ci
npm test             # Vitest inside the Workers runtime with a local D1 database
npm run typecheck
npm run lint         # Biome. npm run lint:fix applies the safe fixes
npm run dev          # local Worker. Trigger the cron: curl "http://localhost:8787/__scheduled"
```

The website is plain HTML and CSS with no build step. Its `.nojekyll` file must stay: without it
GitHub Pages drops the `.well-known` folder and app links stop verifying.

### Deploying

Nothing is deployed from a laptop. Each deploy is a merge:

| What | How |
| --- | --- |
| Test build to Firebase App Distribution | Merge to `dev` (`app-distribution.yml`) |
| Phone, TV and Wear release to Play's `alpha` and `wear:Alpha` tracks, plus a `vX.Y.Z` tag | Bump `appVersion`, merge to `dev`, then merge `dev` to `master` with a **merge commit** (`release.yml`). See [docs/RELEASING.md](docs/RELEASING.md) |
| Promotion from alpha to beta or production | By hand in Play Console |
| Play listing text, screenshots and graphics | By hand in Play Console. The workflow only builds the screenshots |
| Worker to production | Merge to `main` in `spacex-launch-alerts` |
| Worker to staging | Run the **Deploy** workflow there with `environment=staging` on any branch |
| Website | Merge to `master` in `SpaceX-Launch-Tracker-Web` |

### Static analysis

- detekt checks code smells and, through its ktlint rules, formatting. It only reports: nothing is
  auto-corrected. The rules are detekt's defaults plus `config/detekt/detekt.yml`.
- The formatting style is Android Studio's with a 100 character line, plus required trailing commas
  wherever a list of parameters or arguments spans lines. It is written down twice, because
  detekt's ktlint rules do not read `.editorconfig`: in `.editorconfig` for the IDE and under
  `ktlint` in `config/detekt/detekt.yml` for detekt. Change both together.
- Signatures put one parameter per line as follows:
  - A class with any constructor parameter always does. detekt checks this.
  - A function does when it has two or more parameters, or when its only parameter has a default
    value, such as `modifier: Modifier = Modifier`. A single parameter without a default stays on
    the function's line when it fits. This is a convention detekt only partly checks (commas and
    wrapping of long lines): its `FunctionSignature` rule can't express the default value case and
    would undo it, so it is off.

  ```kotlin
  class ClassName @Inject constructor(
      injectedClass: Class,
  ) : Class()

  fun functionName(
      arg: Type = default,
  ) {
  }
  ```
- detekt is the 2.0 alpha (`dev.detekt`), the only line that supports this Kotlin version. Its
  plugin id, rule names and options differ from the 1.x documentation found in most search
  results. Use only the plain `detekt` task: it reads the files under `src` without compiling. The
  plugin also adds a task per variant and source set (`detektDevDebug`, `detektMain`), which CI
  does not run.
- There are no detekt baselines: every finding fails the build, so fix it in the code. A deliberate
  exception gets a `@Suppress` on the smallest declaration with a comment saying why, as the
  catches that turn any failure into an error state do for `TooGenericExceptionCaught`.
- Android lint fails on errors and reports warnings. A module with a `lint-baseline.xml` had
  errors when lint was first run on it. Regenerate one by deleting it and running that module's
  lint task with `-Dlint.baselines.continue=true`.

Every behaviour change comes with tests, and every new screen or component with a `@Preview`,
which is its screenshot test. Tests are plain JUnit 4 on the JVM, with hand-written fakes and OkHttp's MockWebServer for the
network. The only tests that need a device are the baseline profile journeys and benchmarks in
`:baselineprofile`, which nothing runs automatically. Put logic worth testing in plain Kotlin
(mappers, rules, formatting, back stack handling) rather than in composables, and add tests beside
it.

ViewModel tests use `kotlinx-coroutines-test` and Turbine with the helpers in `:core:testing`:
`MainDispatcherRule` stands in for the main dispatcher, the `Fake...Repository` classes stand in for
the data layer, and `FakeNotificationAccess` for what Android allows. Settings tests use the real
`SettingsRepository` over a temporary DataStore file, from `testSettingsRepository`. A repository a
ViewModel test needs to fake is an interface in `:core:data` with its implementation bound in
`RepositoryModule`. ViewModels that measure time take a `kotlin.time.TimeSource` rather than reading
the system clock, so tests can move time: see `LaunchesViewModelTest`.

### Screenshot tests

Every module with Compose UI except `:feature:widget` (Glance, which has no previews) applies
`spacex.android.screenshot` and gets a screenshot test for every `@Preview`, private ones
included. Roborazzi generates the tests into `build/` and Robolectric renders them on the JVM, at
the device size and theme each preview names, so a module needs no test code. To cover a new screen, add a preview.

```sh
./gradlew :feature:launch:recordRoborazziDebug   # writes build/outputs/roborazzi/*.png
./gradlew :feature:launch:compareRoborazziDebug  # *_compare.png for each difference, no failure
./gradlew :feature:launch:verifyRoborazziDebug   # fails on a difference, as CI does
```

`:app` has flavours, so its tasks are `recordRoborazziDevDebug` and so on. Its
`src/test/resources/robolectric.properties` swaps the real `App` for a plain `Application`, so the
tests don't start Hilt or Firebase. The Wear tile and complication previews are not composables and
have no screenshot tests.

- Screenshots are never committed, so old ones never pile up in git history. Each push to `dev`
  records every module and uploads them as the `screenshots-dev` artifact, kept 30 days. A pull
  request downloads it as the reference (`.github/scripts/screenshot_baseline.sh`), or records the
  base commit when it has expired.
- A changed or new screenshot fails the pull request. Check the before, after and diff images in
  the run's reports-tests artifact, and add the `ui-change` label when the change is intended: CI then
  compares without failing.
- To compare locally, record on `dev` first, then switch branch and run compare or verify. Mac and
  Linux can render text slightly differently, so only compare images made on the same machine.
- Previews must draw the same thing every run. A clock or animation that never stops keeps a test
  from going idle, so skip it under `LocalInspectionMode`, as `Countdown` does. Roborazzi doesn't
  set inspection mode itself, so the tests run through `InspectionModePreviewTester`
  (`build-logic/screenshot/src`), and images show their placeholder rather than loading from the
  network. A preview that draws nothing, such as a list with no items, fails its test.
- `composable-preview-scanner` must stay on the minor version Roborazzi was built against: 0.11 for
  Roborazzi 1.82, which refuses to configure with anything below 0.10. Dependabot ignores newer
  minor versions, so move its rule in `.github/dependabot.yml` along with Roborazzi.
- For these modules CI runs the screenshot task in place of `testDebugUnitTest`, since it runs the
  module's other unit tests too.
- Play Store screenshots are separate: each form factor's `PlayStoreScreenshots` class (`:app`,
  `:feature:tv`, `:wear`) draws whole screens at Play's sizes with the sample launches in
  `PlayStoreSamples`. They only run with `-PplayStoreScreenshots`, which the Release workflow
  passes and keeps the images as an artifact. They are never uploaded to Play automatically. See
  [docs/RELEASING.md](docs/RELEASING.md#play-store-screenshots).

## Baseline profile

`:app` ships a baseline profile, committed under `app/src/main/generated/baselineProfiles/`. It is
recorded by the journeys in `:baselineprofile` with `./gradlew :app:generateBaselineProfile`, which
needs an emulator or device. [docs/BASELINE_PROFILE.md](docs/BASELINE_PROFILE.md) covers
regenerating it and running the benchmarks.

- The journeys find screens by test tag. `LaunchTestTags` in `:feature:launch` and the constants in
  `baselineprofile/.../Journeys.kt` must stay the same.
- The `nonMinifiedRelease` and `benchmarkRelease` build types of `:app` come from the baseline
  profile plugin. They are release builds that call the Launch Library development server
  (`launch_library_development_server`), and they are never published.

## CI and branching

- Branch from `dev` and open pull requests against `dev`. Pull requests are squash merged, and the
  title becomes the commit, so write it as a plain sentence about what changes for the user or the
  developer ("Add quiet hours for launch alerts").
- Merge `dev` into an open pull request's branch only when the two conflict. A branch that
  merges cleanly is left alone, however far behind it is. Never rebase or force-push a branch
  that has a pull request open.
- Don't merge pull requests. The developer reviews and merges every one, in all three
  repositories.
- `master` is the release branch. A `dev` to `master` merge that bumps `appVersion` in
  `gradle/libs.versions.toml` builds, uploads to the Play testing tracks set at the top of
  `.github/workflows/release.yml` (`alpha` and `wear:Alpha`) and tags `vX.Y.Z`. See
  [docs/RELEASING.md](docs/RELEASING.md). Version codes are derived from `appVersion` and each
  app's minSdk, so never set `versionCode` by hand. The `dev` to `master` pull request must be
  merged with a merge commit. A squash drops `dev`'s history from `master`, and the next release
  pull request then conflicts in every file changed since:
  [RELEASING.md](docs/RELEASING.md#to-cut-a-release) has the way out.
- Release notes are `distribution/whatsnew/whatsnew-en-GB` (the Play listing's default language
  is en-GB), at most 500 characters. They describe everything since the last **production**
  release, v1.7.1, not since the previous alpha, so each alpha keeps the whole list and adds to it.
- Every push to `dev` builds the `devDebug` APK and sends it to testers through Firebase App
  Distribution in the dev Firebase project (`.github/workflows/app-distribution.yml`). Its keys are
  secrets in the `app-distribution` environment, listed in
  [docs/RELEASING.md](docs/RELEASING.md#test-builds-on-firebase-app-distribution).
- CI (`.github/workflows/ci.yml`) runs detekt, assembles, runs R8 on the release builds, lints and
  unit tests, each as its own job running side by side after a `plan` job works out the tasks. Each
  job uploads its reports as `reports-<job>`, and the `CI result` check sums them up. Only pushes to
  `dev` save the Gradle cache, which pull requests read, so they don't download every dependency
  from Maven Central again. On a pull request it only runs the modules the change reaches, worked out by
  `.github/scripts/affected_tasks.py` from `settings.gradle.kts` and each module's
  `build.gradle.kts`. A change outside every module (the version catalog, `build-logic/`,
  `config/detekt/`, `.editorconfig`, root build files, the workflow) runs everything, except the
  documentation and metadata paths in the script's `IGNORED` list.
- A new module needs an `include` in `settings.gradle.kts` and one of the plugins the script knows
  (`spacex.android.application`, `spacex.android.wear.application`, `spacex.android.library`,
  `spacex.android.test` or `spacex.kotlin.jvm`). CI only runs detekt on and compiles a
  `spacex.android.test` module, since it has no device to run it on. A module is only unit tested
  in CI when it has a `src/test` directory or applies `spacex.android.screenshot`.
- Dependabot opens pull requests against `dev`: Gradle dependencies daily, and GitHub Actions
  weekly as one grouped pull request.
- Workflows pin every action to a full commit SHA with the version in a trailing comment
  (`uses: actions/checkout@<sha> # v4.4.0`). Never reference an action by tag or branch.

## Rules and do nots

These were each decided by the developer. HANDOFF.md has the reasons.

- **Don't commit or print secrets**: real `google-services.json`, keystores, service account
  keys, the Launch Library key, the Worker's `.dev.vars`. Don't copy them off the developer's
  machine or paste them into a hosted tool either. To set one, give the developer the command
  (`gh secret set NAME`, `npx wrangler secret put NAME --env production`) so the value never
  passes through anyone else. Names of secrets are fine to write down, values never.
- **Don't install on a physical device** unless asked, and always pass an emulator serial to adb.
- **Don't add a detekt baseline or a new lint baseline.** Fix the finding.
- **Don't narrow or remove the deliberate `catch (e: Exception)` blocks** that turn any failure
  into an error state. They carry `@Suppress("TooGenericExceptionCaught")` and a reason. A new
  broad catch needs the same.
- **Don't bring back a result wrapper** (`ApiResult`) in the data layer. Repositories throw, and
  ViewModels build `UiState`.
- **Don't add an in-memory or HTTP cache for Launch Library data.** Room is the only store.
- **Don't re-propose launch search or the share button.** Both were built and then dropped.
- **Don't put the countdown back on the Wear tile.** It shows the launch time, so it only needs
  to update when the data does. The complication counts down because the system ticks it.
- **Don't expand cards in place** in the Assets lists. Every list opens a detail pane, so folded
  and unfolded layouts agree.
- **Don't add destinations to the bottom bar.** It holds Launches, News, Assets and More, and a
  navigation bar should stay at three to five items. New top-level screens go in the More sheet
  (`Placement.SECONDARY`).
- **Don't upload screenshots or listing text to Play from a workflow.** They are shared with the
  production listing, so the developer uploads them by hand.
- **Don't generate branded art** (icons, banners, feature graphics). The developer makes it.
- **Don't change the application id, the launcher label rule, or the website host** without
  asking: verified app links and existing installs depend on them.

## Conventions

- New modules apply the convention plugins (`spacex.android.library`, `spacex.android.test`,
  `spacex.kotlin.jvm`, `spacex.android.compose`, `spacex.android.screenshot`, `spacex.hilt`)
  instead of configuring Android, Kotlin, Compose or Hilt by hand. SDK levels and every
  dependency version belong in the version catalog.
- Hilt uses KSP, and ViewModels are `@HiltViewModel`.
- R classes are non-transitive (`android.nonTransitiveRClass=true`): a module's `R` holds only its
  own resources. Reach another module's resource through that module's `R`, with an import alias
  when a file needs two (`import uk.co.zac_h.spacex.core.ui.R as UiR`). Shared icons live in
  `:core:ui`.
- Libraries are not minified, so they have no `proguard-rules.pro`. A library that needs keep rules
  adds a `consumer-rules.pro` at its root, and the convention plugin picks it up when it exists.
- UI is Compose with Material 3. Previews use `@ComponentPreviews` and `@DevicePreviews` from
  `:core:ui`, wrapped in `SpaceXTheme`.
- A call to a composable passes `modifier` as its last argument inside the parentheses, with any
  trailing lambda after them. In a composable's own parameter list `modifier` stays the first
  optional parameter. No lint rule checks the order.
- Handle window insets explicitly (`WindowInsets.safeDrawing`), and support predictive back.
- User-visible text goes in the `strings.xml` of the module that shows it, read with
  `stringResource` or `pluralStringResource`, with a plural for anything counted. Preview sample
  text and the countdown and date formats built in plain Kotlin stay inline.
- Every countdown to T-0 is formatted from `LaunchCountdown.between` in `:core:model`, so phone, TV
  and Wear agree on the numbers and on when it ends. Each form factor keeps its own display format
  but never splits the time itself. The Wear complication is the exception: the system counts it
  down. The widget is the same within a day of launch, where a system `Chronometer` ticks the
  seconds, and uses `LaunchCountdown` for "T-2d 4h" before that.
- Comments explain why, in full sentences, and public classes get a short KDoc. Match the style of
  the file being edited.
