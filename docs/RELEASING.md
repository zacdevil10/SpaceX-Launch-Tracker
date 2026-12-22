# Releasing

Releases go out from `master`. Work lands on `dev`, and a `dev` → `master` merge ships it.

## What happens on a merge to master

The [Release workflow](../.github/workflows/release.yml) runs on every push to `master`:

1. It reads `appVersion` from `gradle/libs.versions.toml`. If a `vX.Y.Z` tag for it already
   exists, it stops there, so a merge that doesn't bump the version publishes nothing.
2. It writes the real `app/src/prod/google-services.json` from the
   `GOOGLE_SERVICES_PROD_JSON_BASE64` secret, and stops before building if the secret is missing or
   holds the placeholder, so a release never ships without working Firebase.
3. It builds the signed bundles: `:app:bundleProdRelease` (phone, and later TV) and
   `:wear:bundleRelease` (Wear OS), plus the phone APK.
4. It uploads the phone bundle (which also holds the TV app) to the Play track named by
   `PLAY_TRACK` at the top of the workflow, and the Wear bundle to the Wear OS track named by
   `PLAY_WEAR_TRACK`. Play only accepts Wear OS bundles on the Wear OS tracks, and their names
   don't all match the phone ones: the app's tracks are `production`, `beta`, `alpha`, `internal`,
   `wear:production`, `wear:beta`, `wear:Alpha` (capital A) and `wear:internal`. Both
   releases use the notes in `distribution/whatsnew`.
5. It tags the commit `vX.Y.Z` and publishes a GitHub release with the phone APK and both bundles,
   marked as a pre-release unless `PLAY_TRACK` is `production`.

6. Alongside all this, it renders the Play Store screenshots and keeps them on the run as the
   `play-store-screenshots-X.Y.Z` artifact. They are never uploaded to Play. See
   [Play Store screenshots](#play-store-screenshots).

`PLAY_TRACK` is `alpha` (closed testing). From there, promote the release in Play Console (Test and
release → Closed testing → Promote release). Promote the phone release to Production, and the Wear
release to the Wear OS Production track.

Version codes come from `appVersion` and each app's minSdk (see `VersionCode.kt`), so 2.0.1 is
260020001 on the phone and 300020001 on the watch. They never collide, and each release needs a
higher `appVersion` than the last.

## To cut a release

1. On `dev`, bump `appVersion` in `gradle/libs.versions.toml`, and replace the release notes in
   `distribution/whatsnew/whatsnew-en-GB` (500 characters at most, shown in Play as "What's new").
   Each file there is named `whatsnew-<language>` and must match a language of the Play listing.
   To release to another track, change `PLAY_TRACK` and `PLAY_WEAR_TRACK` in the workflow.
2. Open a PR from `dev` to `master` and merge it with a **merge commit**, not a squash or a
   rebase. A squash leaves `master` without `dev`'s history, and the next release PR conflicts in
   every file changed since.
3. Check the Release run in the Actions tab, then promote in Play Console.

If the last release was squash merged, a plain `dev` to `master` PR conflicts. Check first with
`git merge-base origin/master origin/dev`: it should be the previous release's commit on `dev`.
When it isn't, and `master`'s tree equals `dev`'s tree at that release's version bump, release from
a branch instead:

```sh
git checkout -b release/vX.Y.Z origin/dev
git merge -s ours origin/master   # records master as merged and changes no file
git diff origin/dev --stat        # must print nothing
```

Open the PR from that branch to `master`. It ships exactly what is on `dev`.

## Play Store screenshots

Each release run renders screenshots of every form factor at the sizes Play asks for, and keeps
them as the run's `play-store-screenshots-X.Y.Z` artifact for 90 days. Nothing uploads them: when
the listing needs new ones, download the artifact from the run's summary page and upload the
images to the main store listing in Play Console. To make a set without
releasing, run the Release workflow by hand from the Actions tab (Run workflow), on any branch. On
a branch other than `master` only the screenshots job runs to the end, since the release needs the
`play-store` environment.

| Folder | Size | Play Console section |
| --- | --- | --- |
| `phone` | 1080 x 1920 | Phone |
| `tablet-7-inch` | 1224 x 2176 | 7-inch tablet |
| `tablet-10-inch` | 2560 x 1440 | 10-inch tablet |
| `tv` | 1920 x 1080 | Android TV |
| `wear` | 454 x 454 | Wear OS |

The files are numbered in the order to upload them. They are 24-bit PNGs with no alpha channel,
since Play rejects transparency, and the Wear ones are square with no watch frame.

To make them locally (the Linux runner and a Mac can render text slightly differently):

```sh
./gradlew :app:testProdDebugUnitTest :feature:tv:testDebugUnitTest :wear:testDebugUnitTest -PplayStoreScreenshots
open build/play-store-screenshots
```

How it works:

- Each form factor has a `PlayStoreScreenshots` test class beside its UI: `:app` for phone and
  tablets, `:feature:tv` and `:wear`. Robolectric draws the screens on the JVM, as the screenshot
  tests do, at the sizes in `PlayStoreDevice` (`build-logic/screenshot/src`). A test fails if a
  window doesn't come out at exactly its size.
- The phone and tablet screens sit inside `SpaceXAppFrame`, the app's own navigation bar and rail,
  so they look as they do in the app without needing Hilt, Room or the network.
- The launches come from `PlayStoreSamples` in `:core:testing`, timed relative to the moment the
  screenshots are made, so countdowns always run and dates are always current. The Wear test keeps
  a copy of the first three, since `:wear` doesn't depend on `:core:testing`. Images aren't
  bundled, so mission patches show the app's placeholder.
- The tests only run with `-PplayStoreScreenshots`, and then they are the only tests that run.
  Ordinary test and Roborazzi runs leave them out, so CI never checks them.
- To change what is shown, edit the screens list in a form factor's `PlayStoreScreenshots`, or the
  launches in `PlayStoreSamples`.

## One-time setup

The workflow takes its keys from GitHub Actions secrets in a `play-store` environment that only
`master` can use. The keys are never stored in the repository. Run these with the GitHub CLI
(`gh auth login` first), from the folder holding the files.

### 1. Create the environment, limited to master

```sh
REPO=zacdevil10/SpaceX-Launch-Tracker
gh api -X PUT "repos/$REPO/environments/play-store" \
  -F 'deployment_branch_policy[protected_branches]=false' \
  -F 'deployment_branch_policy[custom_branch_policies]=true'
gh api -X POST "repos/$REPO/environments/play-store/deployment-branch-policies" -f name=master
```

### 2. Add the upload key

Use the upload key the app is already registered with in Play App Signing
(Play Console → Test and release → App integrity → App signing shows its certificate).

```sh
base64 -i upload-keystore.jks | gh secret set PLAY_UPLOAD_KEYSTORE_BASE64 -R "$REPO" --env play-store
gh secret set PLAY_UPLOAD_KEYSTORE_PASSWORD -R "$REPO" --env play-store   # prompts for the value
gh secret set PLAY_UPLOAD_KEY_ALIAS -R "$REPO" --env play-store
gh secret set PLAY_UPLOAD_KEY_PASSWORD -R "$REPO" --env play-store
```

### 3. Add a Play service account

1. In Google Cloud Console, in any project, enable the **Google Play Android Developer API**.
2. Create a service account (IAM & Admin → Service accounts). It needs no Cloud roles.
   Create a JSON key for it and download it.
3. In Play Console → Users and permissions, invite the service account's email. Give it access to
   this app with **Release apps to testing tracks** (add **Release to production** too if you want
   to promote from the API later).

```sh
gh secret set PLAY_SERVICE_ACCOUNT_JSON -R "$REPO" --env play-store < play-service-account.json
```

Then delete the downloaded JSON key from your machine.

### 4. Add the prod Firebase config

The tracked `app/google-services.json` is a placeholder with no Firebase project. A build that uses
it compiles, but alerts, Crashlytics and Analytics fail at runtime. The workflow writes the real
file to `app/src/prod/google-services.json` from a base64 secret. Only the phone app (which also
holds TV) uses Firebase, so the Wear app needs no file.

From the repository root, with the real file in place (download it from Firebase console → Project
settings → Your apps → `uk.co.zac_h.spacex` if you don't have it):

```sh
base64 -i app/src/prod/google-services.json | gh secret set GOOGLE_SERVICES_PROD_JSON_BASE64 -R "$REPO" --env play-store
```

This pipes the file straight into the secret, so it never appears in the terminal. Run it again
whenever the Firebase config changes (a new API key, or an app added to the project). To check the
secret exists without seeing its value:

```sh
gh secret list -R "$REPO" --env play-store
```

The Release run's "Restore the prod Firebase config" step comes before the build and the Play
upload. It logs the Firebase project id it found, and fails with an error if the secret is missing,
isn't base64 JSON, or is the placeholder, so a bad secret stops the release before anything is
published.

### 5. Turn on Wear OS in Play Console

Wear OS bundles are only accepted once the form factor is on: Play Console → Test and release →
Advanced settings → Form factors → add **Wear OS**.

### 6. Set up the testing track

For a release to `alpha`, the Closed testing track needs testers (an email list or Google Group)
for both phone and Wear OS, or the release has nobody to go to. Play Console → Test and release →
Testing → Closed testing, then the Wear OS track under the form factor selector.

## Test builds on Firebase App Distribution

The [App Distribution workflow](../.github/workflows/app-distribution.yml) runs on every push to
`dev`, so each merged pull request reaches testers without a release. It builds the phone app's
`devDebug` APK (which also holds the TV screen) and uploads it to App Distribution in the dev
Firebase project (`spacex-launch-tracker-dev`), for the tester groups in `FIREBASE_TESTER_GROUPS`
(`testers` when the variable isn't set). The release notes list the commits in the push. The dev
flavour subscribes to the staging alert topics, so testers never get real alerts.

The Wear app isn't distributed: it has the same application id as the phone app, and the dev
Firebase project has one Android app for it. Testers install the watch app from the Play testing
track.

A debug build has the same application id as the Play build but a different signing key, so a
tester who has the Play version installed has to uninstall it first.

### One-time setup

The keys live in an `app-distribution` environment that only `dev` can use. Run these from the
repository root with the GitHub CLI.

1. Create the environment, limited to dev:

   ```sh
   REPO=zacdevil10/SpaceX-Launch-Tracker
   gh api -X PUT "repos/$REPO/environments/app-distribution" \
     -F 'deployment_branch_policy[protected_branches]=false' \
     -F 'deployment_branch_policy[custom_branch_policies]=true'
   gh api -X POST "repos/$REPO/environments/app-distribution/deployment-branch-policies" -f name=dev
   ```

2. Add the dev Firebase config. The workflow reads the Firebase app id from it, so there is no
   separate app id secret.

   ```sh
   base64 -i app/src/dev/google-services.json | gh secret set GOOGLE_SERVICES_DEV_JSON_BASE64 -R "$REPO" --env app-distribution
   ```

3. Add a debug keystore, so every build is signed with the same key and installs as an update over
   the last one. Your own debug keystore works, and lets builds from Android Studio update the
   distributed ones too. Its passwords are the standard `android` ones, so it needs no other
   secret.

   ```sh
   base64 -i ~/.android/debug.keystore | gh secret set DEBUG_KEYSTORE_BASE64 -R "$REPO" --env app-distribution
   ```

4. Add a service account that can upload. In Google Cloud console for the
   `spacex-launch-tracker-dev` project, open IAM & Admin → Service accounts, create one, and grant
   it the **Firebase App Distribution Admin** role. Create a JSON key for it, then:

   ```sh
   gh secret set FIREBASE_APP_DISTRIBUTION_SERVICE_ACCOUNT_JSON -R "$REPO" --env app-distribution < app-distribution-key.json
   ```

   Then delete the downloaded key.

5. In Firebase console for the dev project, open App Distribution, accept its terms, and under
   Testers & Groups create a group with the alias `testers` and add the testers. To send to other
   groups, set their aliases, comma-separated:

   ```sh
   gh variable set FIREBASE_TESTER_GROUPS -R "$REPO" --env app-distribution --body "testers"
   ```

To send a build without a push, run the workflow from the Actions tab with `dev` selected.

## Signing release builds locally

Release builds are signed with the debug key unless the upload key is configured, so
`./gradlew assembleProdRelease` works without it. To sign locally with the real key, add these to
`~/.gradle/gradle.properties` (never to the repository):

```properties
SPACEX_UPLOAD_KEYSTORE=/path/to/upload-keystore.jks
SPACEX_UPLOAD_KEYSTORE_PASSWORD=...
SPACEX_UPLOAD_KEY_ALIAS=...
SPACEX_UPLOAD_KEY_PASSWORD=...
```

## App links

`https://spacex.zac-h.co.uk/launch/{id}` and `/launches` open in the app (see `DeepLinks.kt`). The
intent filter in the app manifest has `android:autoVerify="true"`, and on Android 12 and later a
tapped link only opens the app once Android has verified the site. Until then it opens the browser.
Launch alerts are not affected, because a notification opens the app directly.

Verification needs this file at `https://spacex.zac-h.co.uk/.well-known/assetlinks.json`, served
over https with status 200, no redirect, and `Content-Type: application/json`:

```json
[
  {
    "relation": ["delegate_permission/common.handle_all_urls"],
    "target": {
      "namespace": "android_app",
      "package_name": "uk.co.zac_h.spacex",
      "sha256_cert_fingerprints": [
        "<Play app signing key SHA-256>",
        "<upload key SHA-256>"
      ]
    }
  }
]
```

The fingerprints are public, so the file is safe to publish. Both are in Play Console → Test and
release → App integrity → App signing:

- The **app signing key** certificate signs what Play delivers, so it covers every Play install.
- The **upload key** certificate signs the APK attached to GitHub releases, so it covers sideloaded
  installs.

If either key ever changes, add the new fingerprint to the file and keep the old one while installs
signed with it are still in use.

To check the file, ask Google what it reads:

```sh
curl "https://digitalassetlinks.googleapis.com/v1/statements:list?source.web.site=https://spacex.zac-h.co.uk&relation=delegate_permission/common.handle_all_urls"
```

To check a device, after installing the app:

```sh
adb shell pm verify-app-links --re-verify uk.co.zac_h.spacex
adb shell pm get-app-links uk.co.zac_h.spacex    # spacex.zac-h.co.uk should say "verified"
```

Debug builds are signed with a debug key that the file doesn't list, so they never verify. To try
links in a debug build, approve the domain by hand:

```sh
adb shell pm set-app-links-user-selection --user cur --package uk.co.zac_h.spacex true spacex.zac-h.co.uk
adb shell am start -a android.intent.action.VIEW -d "https://spacex.zac-h.co.uk/launches"
```
