# Max-Q: handoff

**Written 22 December 2026, against `dev` at `281ed31` and `master` at `883ee33` (v2.1.2).**

This file is a snapshot. It says what was in progress, what was decided and why, and what comes
next, for someone picking the project up with no chat history. [AGENTS.md](AGENTS.md) holds what
stays true (architecture, rules, commands), so read that first. Everything below goes stale: check
a pull request's or a branch's real state before relying on it. Every pull request updates this
file where it changes what is written here, as AGENTS.md requires: update or delete an entry when
it is done, and change the date above when you do.

"The developer" below is the one person who owns the project, reviews every pull request and
merges it. Where something is marked **recommended, not decided**, an AI agent proposed it and the
developer has not said yes.

## Current status

### Released

| Version | Where | What |
| --- | --- | --- |
| v1.7.1 (April 2023) | Play production | The last stable release, still what most users have. Called SpaceX Launch Tracker |
| v2.1.2 (22 December 2026) | Play closed testing: `alpha` (phone and TV) and `wear:Alpha` | The current alpha, called Max-Q. GitHub pre-release `v2.1.2` |

2.0.2, 2.1.0 and 2.1.1 were earlier alphas. 2.0.1 reached the phone track only and was never tagged,
because its Wear upload named a track that doesn't exist (`wear:alpha`: Play spells it
`wear:Alpha`).

2.1.2 added these to the alpha:

- #699 rewords the notification settings and the first-launch prompt.
- #700 subscribes to alert topics again at every app start. **Builds up to 2.1.1 have the bug
  this fixes**: after a reinstall or a move to a new phone, launch alerts silently stop. The
  workaround for a user on one of those builds is to turn launch alerts off and on in Settings.
- #701 puts the TV description beside the launch and scrolls it with the remote.
- #702 draws the launch timeline as dots joined by a line.

### On `dev` and not in any release yet

No app changes. `dev` holds the 2.1.2 version bump (#705), which `master` contains, plus these
agent docs (#704).

### Working

Everything on `dev` builds, and CI is green there.

- Phone and tablet: launches (upcoming and past), launch details with window, weather, updates and
  timeline, news, vehicles and astronauts, company, settings. Navigation 3 with list and detail
  side by side on wide windows.
- Room as the only store for Launch Library data, with the call budget and rate limit handling.
- Launch alerts end to end. The production Worker has sent real alerts since 30 November 2026.
- Android TV screen, Wear OS app (list, detail, tile, complication), home screen widget.
- Release to Play's testing tracks from a merge to `master`, and test builds to Firebase App
  Distribution from every push to `dev`.
- detekt with no baselines, Android lint, unit tests and screenshot tests on every module.

### Open pull requests

All are green in CI and mergeable as of this date, and all wait on the developer's review.

| PR | What | What it still needs |
| --- | --- | --- |
| #703 | Lines the timeline dot up with the T- text and boxes the current event (`feature/launch`, one file) | Review. Labelled `ui-change` |
| #652 | Pull to refresh on the launch lists and news, with `ManualRefreshPolicy` in `:network` | Review. Still wanted (confirmed 22 December 2026), unlike search and share |
| #636 | Android XR: a floating navigation rail in Full Space, in a new `:core:xr` module | A check by hand on the XR emulator: click the rail's items and the Home Space button. Scripted input can't reach Full Space |
| #637 | Android XR: list and detail as separate panels. **Based on #636's branch, not `dev`** | Merge #636 first, then point this at `dev`. Same hand check. CI doesn't start by itself on a stacked PR: run the workflow by hand |
| #621 | Play Billing tips in Settings, in a new `:core:billing` module | See [Paid features](#paid-features-and-tips). Can't take real money until Play Console is set up |
| #602 | Starlink prototype: live 3D globe, satellite list, XR view, plus `:core:orbit` (SGP4) | **Parked** by the developer (22 December 2026). Leave it open and don't work on it unless asked. Not run on an emulator since its last refactor. 5,000 lines |
| `spacex-launch-alerts` #8 | Emails the developer when polling is stuck or sends fail, and adds fetch timeouts | Cloudflare Email Routing is **not set up yet** (22 December 2026). It needs that on a domain, then the `HEALTH_EMAIL_FROM` and `HEALTH_EMAIL_TO` secrets per environment. Merging deploys production |
| `spacex-launch-alerts` #15 | Adds `AGENTS.md`, `CLAUDE.md` and `HANDOFF.md` to the Worker repository. Documentation only | Review. Merging runs the production deploy with unchanged code |

#636, #621 and #602 each add a module, so each also adds a row to AGENTS.md when it merges.

### Incomplete or missing

- **Art and Play listing.** The Play feature graphic (1024x500) and the Play TV banner (1280x720)
  don't exist. The listing title and description still need rewriting for Max-Q. The README's two
  screenshots (`screenshots/01.png`, `02.png`) are from the old app, and a commented block there
  waits for new ones. `wear/src/main/res/drawable-nodpi/tile_preview.png` is a real emulator
  capture that could be redone at 400x400. The developer makes branded art themself and asked to
  be reminded of this list before a production release.
- **The sibling repositories still say SpaceX Launch Tracker**: the Worker's README, and the
  website's pages and its host `spacex.zac-h.co.uk`. **The developer will move the website to a
  new host** (decided 22 December 2026, new host not chosen yet). When that happens the new host
  must serve `.well-known/assetlinks.json`, and the app's link filters in `AndroidManifest.xml`,
  the parser in `DeepLinks.kt` and `launchLink` in `AlertNotifier.kt` (the link an alert opens)
  must change with it. Keep the old host working until app versions that only know it are out of
  use.
- **`master` still allows squash merges**, although 2.1.2 (#706) was merged the right way. See
  [Gotchas](#gotchas-and-known-issues).
- Android TV is enabled as a form factor in Play Console, and the TV and Wear screenshots are
  uploaded (confirmed 22 December 2026), so nothing is missing there.
- `core/ui/src/main/res/drawable/ic_placeholder_reddit.png` is unused since the Reddit page was
  removed and can be deleted.
- `HiltConventionPlugin` adds `kotlin-metadata-jvm` to `ksp` because Hilt 2.61 can't read Kotlin
  2.5 metadata (google/dagger#5415). Remove it when Hilt supports Kotlin 2.5.

## Key decisions

Each entry is what was chosen, what it was chosen over, and why. Don't reopen these without a new
reason.

### Product

- **Renamed to Max-Q** (17 December 2026) because the developer doesn't own the SpaceX brand.
  The application id `uk.co.zac_h.spacex` stays because Play can't change it, and keeping it
  keeps the listing, installs, Firebase and verified app links. Module and class names stay too.
- **The phone launcher label is "Max-Q (SpaceX)"** so people who installed the old name can find
  it. TV and Wear are new and say "Max-Q".
- **The Reddit page was removed** rather than fixed when Reddit began refusing the app's requests.
- **Launch search and the share button were dropped** (21 December 2026) after both were built.
  PRs #651 and #653 were closed unmerged with their branches kept. Don't propose them again.
- **Alerts are free.** A paid tier may add more options later, but the developer wants few
  restrictions: paid is "a nice bonus but not necessary".
- **No telemetry animation.** Launch Library has no telemetry and nobody publishes it officially.
  The Starlink globe was chosen as the thing to prototype.

### Data

- **Everything stays on the device, in Room**, chosen over a server cache. Firebase was ruled
  out because scheduled functions need a paid plan. An OkHttp disk cache was written and closed
  (#595) because Room does the same job. The old in-memory cache was deleted, not kept beside it.
- **One row per launch, not stored pages.** The developer asked for this so the app only fetches
  launches it doesn't have: past launches page by date and pick up changes by `last_updated`.
- **A launch's list comes from its status**, so one in flight stays under Upcoming.
- **No background polling for its own sake.** The developer was uneasy about WorkManager running
  while the app is closed, so freshness is checked when a screen opens. `UpcomingRefreshWorker`
  was added later and only runs while a widget is placed or a watch is connected.
- **The next launch should be as current as possible.** It has its own one-call fetch, an
  "Updated X ago" row and a refresh button.
- **DTOs are generated from Launch Library's OpenAPI schema** at build time, rather than written
  by hand, after the move to API 2.3.0.
- **Repositories throw and ViewModels build `UiState`** (#650). The developer had first put an
  `ApiResult` wrapper in the data layer and asked for it to become a view state created in
  ViewModels, using the flow `catch` operator. They chose one shared `UiState<T>` for screens that
  wait for content over a state type per screen.

### Launch alerts

- **Push from a server, not scheduled on the phone.** WorkManager and alarms run late under Doze
  and stop after a force stop, and alerts need to be on time.
- **The Worker is its own public repository**, at the developer's request, with secrets in
  Cloudflare and GitHub Actions only.
- **Topics, no user database.** The Worker sends each alert once to a topic.
- **The first-launch prompt is asked on new installs only**, unless `AlertsPrompt.VERSION` is
  raised. It is a dialog, not a full screen.
- **Quiet hours show an alert silently** rather than hold or drop it.
- **Production uses a Launch Library key (45 calls an hour).** The free tier was tried first, in
  dry run. Every poll was refused, because Workers share outgoing IP addresses.
- **Health alerts go by email** through Cloudflare's `send_email` binding, chosen over ntfy
  (which was recommended), Discord and FCM.

### App structure

- **Navigation 3**, with a More sheet so the bottom bar stays at three to five items. Starlink
  will sit under More.
- **Astronaut cards don't expand in place.** A card that expanded when folded and a detail pane
  when unfolded could not be kept in step, so every list opens a detail.
- **TV ships in the phone bundle** as a second activity, the layout Google recommends, rather than
  as its own app. Its first version only shows the next launch.
- **Wear is its own APK with the same application id.** Version codes are minSdk, then major (3
  digits), minor (2) and patch (2). Wear's minSdk is 30, so its codes never collide with the
  phone's and no form factor digit was needed.
- **The watch makes no network calls.** The phone sends it launches.
- **The Wear tile shows the launch time, not a countdown**, so it doesn't need a refresh every
  minute.
- **One countdown calculation** (`LaunchCountdown` in `:core:model`) for every form factor, after
  three separate ones were found.
- **XR is the phone app in a large window**, with spatial extras kept in one module (`:core:xr`,
  in #636) so no feature module depends on the XR libraries.

### Code style and tooling

- **detekt blocks CI from the first finding, with no baselines.** All 823 baselined findings were
  fixed module by module in December 2026.
- **Trailing commas are required and signatures go one parameter per line**: classes always,
  functions from two parameters or when the only parameter has a default. `modifier` goes last at
  a composable call. AGENTS.md has the exact rules and what detekt can't check.
- **Deliberate catch-all blocks are suppressed with a reason, not narrowed.** The one exception:
  the watch's read of launches catches only the errors it knows.
- **Java 21**, Gradle heap 4 GB, R8 on release builds, GitHub Actions pinned to commit SHAs.
- **CI runs only the modules a pull request reaches**, in parallel jobs.
- **Screenshots are never committed.** `dev` uploads them as an artifact and pull requests compare
  against it.
- **Play Store screenshots are generated by the release workflow but uploaded by hand**, because
  an upload replaces the production listing's screenshots too.
- **Release notes cover everything since the last production release** (v1.7.1), not since the
  previous alpha.
- **A branch takes `dev` in only when it conflicts** (21 December 2026). The earlier rule, merge
  `dev` into every open branch after each merge, made noise and reruns for nothing.

## Plans written but not started

Each of these is a plan an agent wrote. None is approved to build yet.

- **A read-only mirror of Launch Library in the Worker**, so the app stops depending on the 15
  call limit. Recommended, not decided: the Worker refreshes whole datasets into D1 on a fixed
  schedule (about 34 calls an hour of the key's 45), the app reads the mirror and falls back to
  direct calls. Answered on 22 December 2026: the Cloudflare account is on the **free plan**, so
  the design must fit its limits, and there is **no need to ask The Space Devs** first. Still
  undecided: whether the mirror lives in the alerts Worker or a second one.
- **Support for every launch provider**, with a provider picker in Settings and per-provider
  alerts. Four phases: data layer, picker, alerts, rename. The rename has since happened on its
  own. The developer confirmed on 22 December 2026 that this **will happen, but not yet**: they
  want to refine the current SpaceX-only app first. Don't start it, and don't design new work in a
  way that makes it harder. Open question: whether lists keep loading full launch detail.
- **A paid "Plus" tier**: see below.

### Paid features and tips

The developer chose to **start with donations and add paid features later**. #621 is that first
step: three consumable tips that unlock nothing, so the billing path is proven before anything
depends on it. Installs from outside Play show a Buy Me a Coffee link instead.

Before tips can take money, Play Console needs the products `tip_small`, `tip_medium` and
`tip_large`, and a payments profile. **A payments profile publishes an address on the listing, and
the developer does not want their home address there.** The options raised were a virtual office
address or a limited company with a registered office service. Which one, if any, is still
undecided as of 22 December 2026, and it blocks #621 from being useful.

The Plus plan itself (extra alert types and timings, widgets, Starlink pass predictions, sold as a
subscription or a lifetime unlock) is recommended, not decided. The developer was asked again on
22 December 2026 and is undecided.

## Next steps

In order. Steps 1 and 2 are the developer's: an agent can prepare them but not do them.

1. **Review and merge #703 and #652.**
2. **Restrict `master` to merge commits.** In the repository's rulesets, open `master-2`, and
   under "Require a pull request before merging" leave only Merge in "Allowed merge methods". The
   ruleset lets repository admins bypass it. The developer asked for this on 21 December 2026 and
   it needs their own access to change.
3. **Check #636 and #637 by hand on the XR emulator**, merge #636, retarget #637 at `dev`, and
   then update the Android XR line and the module table in AGENTS.md.
4. **Set up health emails** for `spacex-launch-alerts` #8 (Cloudflare Email Routing first), then
   merge it.
5. **Promote alpha to beta** once the alpha testers have tested it further. That is the
   developer's only condition for beta. Before **production**, the art still has to be made: the
   feature graphic and the Play TV banner, the listing rewritten for Max-Q, and new README
   screenshots.
6. **Move the website to its new host** once the developer has chosen it, and rename what still
   says SpaceX Launch Tracker there and in the Worker's README.
7. **Refine the current app** before any of the larger plans. #602 stays parked, and #621 waits
   on the payments address.

## Gotchas and known issues

### Building

- **Maven Central answers 429 to cloud and CI-like addresses.** Build on a developer machine. To
  only look up a version from such a machine, Google's Maven (`dl.google.com/dl/android/maven2`)
  and the mirror `maven-central.storage-download.googleapis.com/maven2` both answer.
- **Run assemble, lint and R8 as separate Gradle invocations.** Together, lint's
  `lintAnalyzeDebugUnitTest` can fail with a `FileNotFoundException` under
  `build/generated/ksp/release`.
- **A fresh git worktree has no `local.properties`** and no real `google-services.json`. Set
  `ANDROID_HOME`. A build with the placeholder Firebase config installs and then fails at runtime
  with "Please set your Project ID".
- **An old JetBrains Runtime 17 crashes the Gradle daemon during lint** ("Field too big for
  insn"). The project needs JDK 21 now, so this only appears if a run picks up JDK 17 by mistake.
- **detekt is the 2.0 alpha.** Rule names and options differ from the 1.x documentation most
  searches return. `./gradlew :module:detekt --auto-correct` applies the formatting fixes. Findings
  that turn up most: lines over 100 characters, import order, missing trailing commas, braces on a
  multi-line `if`/`else`, and blank lines between multi-line `when` branches.
- **`composable-preview-scanner` must match Roborazzi's minor version.** A mismatch fails every
  screenshot test with `NoSuchMethodError`.
- **A screenshot's file name includes its preview's file class**
  (`uk.co.zac_h.spacex.NavigationKt.<Preview>...png`). Moving a preview to another file renames
  its image, and CI reports a new screenshot. To get under detekt's `TooManyFunctions`, move the
  composables and leave the previews where they are.
- **A pull request that changes a preview fails CI until it has the `ui-change` label.** A new
  preview on `dev` has no reference image until `dev`'s own run finishes, so a pull request opened
  just after can fail once: rerun it.
- **CI doesn't start by itself on a pull request based on another branch** (a stacked one). Start
  the workflow by hand.

### Devices

- **adb may list the developer's own phone and watch** next to the emulators. Always pass a
  serial, and never install on a physical device unless asked. Gradle's connected test tasks
  uninstall the app afterwards.
- **Play can't install over a debug build**: "another user has already installed an incompatible
  version". Uninstall the app for all users first. The same happens on the watch.
- **A Pixel Watch on some Wi-Fi networks won't pair over wireless debugging.** Debugging over
  Bluetooth through the paired phone works.
- **Play's release build isn't debuggable.** On a real phone only `dumpsys` (package,
  notification, backup) can be read, not the app's logs.

### Alerts

- **An alert that didn't arrive: check the Worker's `/status` first.** It lists recent alerts with
  `sent_at`. If the Worker sent it, look at the phone: alerts are off by default, a dev or App
  Distribution build only gets `staging-` alerts, and builds up to 2.1.1 lose their subscriptions
  after a reinstall.
- **Two Firebase projects.** A staging send with the prod project's key succeeds and reaches no
  dev build. Staging needs the dev project's service account.
- **Without `LL_API_KEY` the production Worker is refused almost every poll**, because Workers
  share outgoing IP addresses.
- **In a Worker, don't call `fetch` detached from `globalThis`** ("Illegal invocation", Cloudflare
  error 1101). The tests' fake `fetch` enforces this since the bug reached staging once.
- **The Worker can't report its own silence.** If its cron stops, nothing says so. An outside
  heartbeat monitor was offered and not taken up.
- **A cloud sandbox may not be able to reach `workers.dev`** to read `/status`.

### Releasing

- **`dev` to `master` conflicts after a squash merge.** #678 (v2.1.0) and #698 (v2.1.1) were both
  squashed, and each time the next release needed the workaround in RELEASING.md. #706 (v2.1.2)
  was merged with a merge commit, so `master` now contains `dev` and the next release pull
  request should merge cleanly, as long as it is a merge commit again. Check
  `git merge-base origin/master origin/dev` before opening it: it should be a recent `dev` commit.
- **Play's Wear track is `wear:Alpha`**, with a capital A. `wear:alpha` doesn't exist.
- **A release only happens when `appVersion` has no `vX.Y.Z` tag yet.** A merge to `master`
  without a bump builds nothing.
- **The Release workflow stops before uploading** if `GOOGLE_SERVICES_PROD_JSON_BASE64` is missing
  or is the placeholder.
- **Both `dev` and `master` need the developer's approving review**, so a release is two pull
  requests they must approve: the version bump, then `dev` to `master`.

### App behaviour worth knowing

- **Room: same version, different schema crashes at start.** Bump `version` in `SpaceXDatabase`
  with every entity change.
- **Library pull requests cut before a Compose BOM bump crashed at runtime** while building and
  passing CI: Navigation and Lifecycle pulled in a newer Compose than the app compiled against.
  After a BOM change, bring dependent branches up to date and do a clean install before trusting a
  device test.
- **Vehicles that haven't flown sort first** in newest-first order. This is intended: the
  developer declined sorting them last (22 December 2026).
- **Nobody has tried the TV description scrolling (#701) on a TV emulator.** A key event test is
  the only check.
- **CelesTrak** (used only by #602) asks for no more than one request per dataset every 2 hours
  and to stop on any non-200 answer. Its usage policy doesn't forbid use in a paid feature.

## Open questions for the developer

Answered on 22 December 2026 and folded in above: pull to refresh, the next alpha, Starlink, the
Cloudflare plan, launch providers, the website host, the Play form factors, the bar for beta,
health emails and the vehicle sort order. Still open:

1. For tips (#621): which address goes on the payments profile?
2. Is a paid Plus tier still the plan, and as a subscription or a lifetime unlock?
3. Does the Launch Library mirror go in the alerts Worker or in a second one?
4. What is the website's new host?
5. What has to be true before promoting from beta to production, beyond the art?
