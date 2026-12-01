#!/usr/bin/env bash
# Puts the reference screenshots for a pull request in place, in each module's
# build/outputs/roborazzi, so verifyRoborazziDebug and compareRoborazziDebug have something to
# check against. Screenshots are never committed, which keeps old ones out of git history.
#
# The reference is the newest screenshots-dev artifact, recorded by CI on the last push to dev.
# Artifacts expire after 30 days, so when there is none the screenshots are recorded from the
# pull request's base commit instead, for the modules that had screenshot tests there.
#
# Usage: screenshot_baseline.sh BASE_COMMIT TASK...
# Each TASK is a template from affected_tasks.py's screenshot= line, such as :app:%RoborazziDevDebug.
# Needs GH_TOKEN with actions: read, and GITHUB_REPOSITORY.
set -euo pipefail

base=$1
shift
templates=("$@")
marker="libs.plugins.spacex.android.screenshot)"

artifact_id=$(gh api "repos/$GITHUB_REPOSITORY/actions/artifacts?name=screenshots-dev&per_page=30" \
  --jq '[.artifacts[] | select(.expired | not) | select(.workflow_run.head_branch == "dev")][0].id // empty')

if [ -n "$artifact_id" ]; then
  echo "Using screenshots-dev artifact $artifact_id as the reference."
  gh api "repos/$GITHUB_REPOSITORY/actions/artifacts/$artifact_id/zip" > "$RUNNER_TEMP/baseline.zip"
  # The artifact holds <module>/build/outputs/roborazzi/*.png paths from the repository root.
  unzip -q -o "$RUNNER_TEMP/baseline.zip" -d .
  exit 0
fi

echo "No screenshots-dev artifact. Recording the reference from $base."
worktree="$RUNNER_TEMP/base"
git worktree add --detach "$worktree" "$base"

tasks=()
dirs=()
for template in "${templates[@]}"; do
  module=${template%:\%*}
  dir=${module#:}
  dir=${dir//://}
  dirs+=("$dir")
  if grep -qF "$marker" "$worktree/$dir/build.gradle.kts" 2>/dev/null; then
    tasks+=("${template/\%/record}")
  else
    echo "$module has no screenshot tests at $base, so every screenshot in it counts as new."
  fi
done

if [ ${#tasks[@]} -gt 0 ]; then
  ./gradlew -p "$worktree" "${tasks[@]}"
  for dir in "${dirs[@]}"; do
    if [ -d "$worktree/$dir/build/outputs/roborazzi" ]; then
      mkdir -p "$dir/build/outputs"
      cp -R "$worktree/$dir/build/outputs/roborazzi" "$dir/build/outputs/"
    fi
  done
fi
