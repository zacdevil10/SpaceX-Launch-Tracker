# Baseline profile and benchmarks

A baseline profile lists the classes and methods the app uses at startup and on its most common
screens. Android compiles them ahead of time when the app is installed, so the first runs after an
install or update start faster and scroll more smoothly, instead of waiting for the system to work
out what is hot.

The profile is committed at `app/src/main/generated/baselineProfiles/` and packaged into every
release build of the phone and TV app. Building a release needs no device. Only regenerating the
profile or running the benchmarks does.

## What is where

- `:baselineprofile` holds the journeys (`Journeys.kt`), the generator
  (`BaselineProfileGenerator`) and the benchmarks (`StartupBenchmark`, `LaunchesBenchmark`). It is
  a device test module, driven by UI Automator from outside the app.
- The journeys find screens by test tag (`LaunchTestTags` in `:feature:launch`). The strings are
  repeated in `Journeys.kt`, so change both together.
- The baseline profile plugin adds two build types to `:app`, both copies of `release`:
  `nonMinifiedRelease`, which the profile is recorded on, and `benchmarkRelease`, which the
  benchmarks measure. Both call the Launch Library development server, because they start the app
  many times and production allows 15 calls an hour. Everything runs against the `dev` flavour.

## Regenerate the profile

Regenerate it when the startup path or the launch screens change a lot, and before a release that
follows such a change. A stale profile is still safe: entries that no longer match are ignored.

Start an emulator, or connect a device, that is online and runs Android 13 or later (or a rooted
image of Android 9 to 12), then:

```sh
./gradlew :app:generateBaselineProfile
```

Commit the files it writes under `app/src/main/generated/baselineProfiles/`.

Both this and the benchmarks run on every device adb can see, watches and TVs included. When more
than one is attached, pick one phone or tablet by its serial from `adb devices`:

```sh
ANDROID_SERIAL=emulator-5554 ./gradlew :app:generateBaselineProfile
```

Both also replace any copy of the app on that device, and Gradle uninstalls the app when the run
ends, so whatever build was there before is gone along with its data.

## Measure

Each benchmark runs twice: with nothing compiled ahead of time, and with the baseline profile.
Compare the two medians.

```sh
./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR
```

Leave out the last line on a real device, which gives steadier numbers than an emulator. Results
are printed in the test output and written as JSON under
`baselineprofile/build/outputs/connected_android_test_additional_output/`.

The benchmark build is signed with the same key as a release build, so uninstall any differently
signed copy of the app from the device first.

## Add a journey

Add a function to `Journeys.kt`, call it from `BaselineProfileGenerator.launches()` (or a new test
beside it), and regenerate. Add a benchmark for it only if you want its numbers.
