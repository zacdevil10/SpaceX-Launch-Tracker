# Releasing

Releases go out from `master`. Work lands on `dev`, and a `dev` → `master` merge ships it.

## What happens on a merge to master

The [Release workflow](../.github/workflows/release.yml) runs on every push to `master`:

1. It reads `appVersion` from `gradle/libs.versions.toml`. If a `vX.Y.Z` tag for it already
   exists, it stops there, so a merge that doesn't bump the version publishes nothing.
2. It builds the signed bundles: `:app:bundleProdRelease` (phone, and later TV) and
   `:wear:bundleRelease` (Wear OS), plus the phone APK.
3. It uploads both bundles in one release to the Play **internal testing** track.
4. It tags the commit `vX.Y.Z` and publishes a GitHub release with the phone APK and both bundles.

From internal testing, promote the release in Play Console (Test and release → Internal testing →
Promote release). The phone bundle goes to Production, and the Wear bundle to the Wear OS
Production track.

Version codes come from `appVersion` and each app's minSdk (see `VersionCode.kt`), so 2.0.1 is
260020001 on the phone and 300020001 on the watch. They never collide, and each release needs a
higher `appVersion` than the last.

## To cut a release

1. On `dev`, bump `appVersion` in `gradle/libs.versions.toml`.
2. Open a PR from `dev` to `master` and merge it.
3. Check the Release run in the Actions tab, then promote in Play Console.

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

### 4. Turn on Wear OS in Play Console

Wear OS bundles are only accepted once the form factor is on: Play Console → Test and release →
Advanced settings → Form factors → add **Wear OS**.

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
