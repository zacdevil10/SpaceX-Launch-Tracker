# Max-Q: guide for AI agents

Max-Q is an unofficial SpaceX launch tracker for Android (`uk.co.zac_h.spacex`). It used to be
called SpaceX Launch Tracker. The repository, application id, modules and class names
(`SpaceXApp`, `SpaceXTheme`) keep the old name, and only what users see says Max-Q. The phone's
launcher activity alone is labelled "Max-Q (SpaceX)" (`launcher_name`) so people who installed the
old name can still find the app. The application label (`app_name`) stays Max-Q, and so do TV and
Wear, which are new. The app's icon is in `:core:ui` and the TV banner (320x180, opaque) in `:app`.
One codebase ships a phone and tablet app, an Android TV screen in the same bundle, and a separate
Wear OS app. Everything is Kotlin and Jetpack Compose, with Hilt for injection.

Keep this file current: when a change makes something here wrong, fix it in the same pull request.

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
| `:feature:starlink` | Android library | Starlink screen: OpenGL globe, satellite list, country lookup, 2D ground-track map |
| `:feature:starlink:xr` | Android library | The Starlink globe as 3D content on Android XR (Compose for XR and SceneCore) |
| `:feature:tv` | Android library | The TV screen, built with Compose for TV |
| `:feature:widget` | Android library | The next launch home screen widget, built with Glance |
| `:core:ui` | Android library | Phone theme (`SpaceXTheme`), shared composables, preview annotations |
| `:core:common` | Android library | Shared screen helpers: filters, `UiState` and `UiStateContent`, date and string utilities |
| `:core:data` | Android library | Repositories, and the mappers from network DTOs to models |
| `:core:database` | Android library | Room database, entities and DAOs |
| `:core:testing` | Android library | Unit test helpers: `MainDispatcherRule`, fakes, model fixtures. Test dependency only |
| `:core:notifications` | Android library | Launch alerts: FCM service, topics, rules, notification posting |
| `:core:model` | Kotlin JVM | App-owned models. No Android, no Compose |
| `:core:orbit` | Kotlin JVM | Orbit maths: SGP4, frames, ground tracks. No Android |
| `:core:wearsync` | Kotlin JVM | Paths and payload format the phone sends the watch |
| `:network` | Android library | Retrofit services, generated Launch Library DTOs, the stores that keep Room up to date |

### Dependency rules

- Feature modules never depend on each other, and never on `:network`. They get data from
  repositories in `:core:data` as `:core:model` types.
- Only `:core:data` and `:app` see `:network`. Generated DTOs (`...Dto`) stop at the mappers in
  `:core:data`.
- Two exceptions, both for Starlink. `:feature:starlink` reads `StarlinkStore` from `:network`
  directly, because it predates the repositories; move it behind `:core:data` rather than copy the
  pattern. `:feature:starlink:xr` depends on `:feature:starlink`, so that everything needing
  `androidx.xr` stays out of the form-factor-neutral module.
- `:core:model`, `:core:orbit` and `:core:wearsync` stay pure Kotlin so every form factor can use them and their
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
- `CallBudget` counts calls so automatic refreshes stop before they use calls the user needs.
  Don't add calls, polling or eager refreshes without accounting for the limit.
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
- Starlink orbits come from CelesTrak (`celestrak.org`), which allows one download per group per IP
  every two hours and blocks IPs that keep asking. `StarlinkStore` fetches at most once a day and
  honours the 403 back-off. Never retry it, loop on it or fetch it from a script or test.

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
- **Android XR**: a headset runs the phone app as a large window, so it gets the expanded layout.
  The one spatial screen is Starlink: `AdaptiveStarlinkScreen` in `:feature:starlink:xr` is the
  normal screen everywhere, adds a "View in 3D" button in Home Space, and in Full Space shows a
  `Subspace` with a list panel beside a globe built from SceneCore custom meshes. That `Subspace`
  hides the app's main panel while it is showing. `androidx.xr` dependencies belong in XR-only
  modules, never in a shared feature module.

## Launch alerts

Alerts come from a separate Cloudflare Worker,
[spacex-launch-alerts](https://github.com/zacdevil10/spacex-launch-alerts), which polls Launch
Library and sends to FCM topics. The app subscribes to topics and holds no account or token on a
server. `:core:notifications` parses the payload, drops stale and repeated alerts, applies quiet
hours and posts the notification. Its text comes from the module's string resources through
`AlertStrings`, so `alertText` stays plain Kotlin and its tests read `strings.xml` directly. The payload format is `PAYLOAD.md` in the Worker repository, and
a change to it needs a matching change in both repositories.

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

JDK 21. The configuration cache is on.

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

Tests are plain JUnit 4 on the JVM, with hand-written fakes and OkHttp's MockWebServer for the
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
- `master` is the release branch. A `dev` to `master` merge that bumps `appVersion` in
  `gradle/libs.versions.toml` builds, uploads to the Play testing tracks set at the top of
  `.github/workflows/release.yml` (`alpha` and `wear:Alpha`) and tags `vX.Y.Z`. See
  [docs/RELEASING.md](docs/RELEASING.md). Version codes are derived from `appVersion` and each
  app's minSdk, so never set `versionCode` by hand.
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
