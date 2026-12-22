#!/usr/bin/env python3
"""Works out which Gradle tasks CI needs to run for a set of changed files.

A module is affected when one of its files changed, or when a module it depends on is affected.
A change outside every module (the version catalog, build-logic, root build files, the CI workflow)
affects all of them, apart from the paths in IGNORED, which no build reads.

The module list comes from settings.gradle.kts and the dependency graph from the project(":...")
references in each module's build.gradle.kts, so a new module needs no change here.

Usage:
  affected_tasks.py --all               every module
  affected_tasks.py --diff BASE HEAD    files changed between two commits
  affected_tasks.py FILE...             the given repo-relative paths

Prints detekt=, assemble=, shrink=, lint=, test= and screenshot= lines, and appends them to
$GITHUB_OUTPUT when it is set. screenshot= lists task templates: see SCREENSHOT_MARKER.
"""
import os
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]

# Paths no Gradle task reads. Directories end with a slash.
IGNORED = (
    ".github/ISSUE_TEMPLATE/",
    ".github/dependabot.yml",
    ".github/workflows/app-distribution.yml",
    ".github/workflows/release.yml",
    ".gitignore",
    ".idea/",
    "AGENTS.md",
    "CLAUDE.md",
    "HANDOFF.md",
    "LICENSE",
    "README.md",
    "docs/",
    "screenshots/",
)

# What CI runs for each kind of module, keyed by the plugin that marks it. The first match wins.
# Every module also has a detekt task, added in tasks_for. shrink runs R8 on an app's release build,
# so a missing keep rule or class fails the pull request instead of the release.
KINDS = (
    ("spacex.android.application", dict(
        app=True, assemble=["assembleDevDebug", "assembleProdDebug"],
        shrink=["minifyProdReleaseWithR8"],
        lint=["lintDevDebug"], test=["testDevDebugUnitTest"], variant="DevDebug")),
    ("spacex.android.wear.application", dict(
        app=True, assemble=["assembleDebug"], shrink=["minifyReleaseWithR8"],
        lint=["lintDebug"], test=["testDebugUnitTest"], variant="Debug")),
    ("spacex.android.library", dict(
        app=False, assemble=["assembleDebug"], shrink=[], lint=["lintDebug"],
        test=["testDebugUnitTest"], variant="Debug")),
    ("spacex.kotlin.jvm", dict(
        app=False, assemble=["assemble"], shrink=[], lint=["lint"], test=["test"])),
    # A device test module, such as the baseline profile journeys. CI has no device to run it on,
    # so it only checks that it still compiles. The app depends on it for the profile but never
    # compiles it, hence standalone.
    ("spacex.android.test", dict(
        app=False, standalone=True, assemble=["compileNonMinifiedReleaseKotlin"], shrink=[],
        lint=[], test=[])),
)

# A module that applies this plugin gets screenshot tests generated from its previews. CI runs them
# through Roborazzi's record, verify or compare task instead of the plain unit test task, which runs
# the same tests. screenshot= lists one task per module with % in place of the action, such as
# :app:%RoborazziDevDebug, and the workflow fills in record, verify or compare.
SCREENSHOT_MARKER = "spacex.android.screenshot"


def fail(message):
    sys.exit(f"affected_tasks: {message}")


def module_dir(module):
    return module.strip(":").replace(":", "/")


def read_modules():
    """Returns {module: (kind, dependencies)} for every module in settings.gradle.kts."""
    settings = (ROOT / "settings.gradle.kts").read_text()
    names = re.findall(r'^\s*include\("(:[^"]+)"\)', settings, re.MULTILINE)
    if not names:
        fail("no include(\":module\") lines in settings.gradle.kts")
    modules = {}
    for name in names:
        build = (ROOT / module_dir(name) / "build.gradle.kts").read_text()
        if re.search(r"\bprojects\.", build):
            fail(f"{name} uses a projects.* accessor, which this script can't follow. "
                 "Use project(\":...\") or teach the script about accessors.")
        kind = next((k for marker, k in KINDS if f"libs.plugins.{marker})" in build), None)
        if kind is None:
            fail(f"don't know what to run for {name}: none of its plugins is listed in KINDS")
        deps = set(re.findall(r'project\("(:[^"]+)"\)', build))
        unknown = deps - set(names)
        if unknown:
            fail(f"{name} depends on {sorted(unknown)}, missing from settings.gradle.kts")
        if f"libs.plugins.{SCREENSHOT_MARKER})" in build:
            kind = dict(kind, screenshot=True)
        modules[name] = (kind, deps)
    return modules


def owner(path, modules):
    """The module a file belongs to, or None for a file outside every module."""
    matches = [m for m in modules if path.startswith(module_dir(m) + "/")]
    return max(matches, key=len, default=None)


def is_ignored(path):
    return any(path.startswith(p) if p.endswith("/") else path == p for p in IGNORED)


def dependents(modules):
    reverse = {m: set() for m in modules}
    for module, (_, deps) in modules.items():
        for dep in deps:
            reverse[dep].add(module)
    return reverse


def closure(start, edges):
    seen, queue = set(start), list(start)
    while queue:
        for nxt in edges[queue.pop()]:
            if nxt not in seen:
                seen.add(nxt)
                queue.append(nxt)
    return seen


def affected_modules(files, modules):
    """Returns (affected modules, reason). files=None means everything."""
    if files is None:
        return set(modules), "Running everything."
    changed = set()
    for path in files:
        module = owner(path, modules)
        if module:
            changed.add(module)
        elif not is_ignored(path):
            return set(modules), f"Running everything: `{path}` is shared by every module."
    if not changed:
        return set(), "Nothing to build: no module is affected by this change."
    names = ", ".join(f"`{m}`" for m in sorted(changed))
    return closure(changed, dependents(modules)), f"Changed: {names}."


def tasks_for(affected, modules):
    reverse = dependents(modules)
    out = {"detekt": [], "assemble": [], "shrink": [], "lint": [], "test": [], "screenshot": []}
    for module in sorted(affected):
        kind, _ = modules[module]
        out["detekt"].append(f"{module}:detekt")
        # Assembling an app compiles the libraries under it, so a library is only assembled on
        # its own when no app uses it.
        in_an_app = any(modules[m][0]["app"] for m in closure({module}, reverse))
        if kind["app"] or kind.get("standalone") or not in_an_app:
            out["assemble"] += [f"{module}:{t}" for t in kind["assemble"]]
        out["shrink"] += [f"{module}:{t}" for t in kind["shrink"]]
        out["lint"] += [f"{module}:{t}" for t in kind["lint"]]
        if kind.get("screenshot"):
            out["screenshot"].append(f"{module}:%Roborazzi{kind['variant']}")
        elif (ROOT / module_dir(module) / "src" / "test").is_dir():
            out["test"] += [f"{module}:{t}" for t in kind["test"]]
    return out


def changed_files(base, head):
    # --no-renames lists both the old and the new path of a moved file.
    result = subprocess.run(
        ["git", "diff", "--name-only", "--no-renames", base, head],
        cwd=ROOT, capture_output=True, text=True)
    if result.returncode != 0:
        print(f"affected_tasks: git diff failed, running everything\n{result.stderr}",
              file=sys.stderr)
        return None
    return result.stdout.splitlines()


def main(argv):
    if argv == ["--all"]:
        files = None
    elif len(argv) == 3 and argv[0] == "--diff":
        files = changed_files(argv[1], argv[2])
    elif argv and not argv[0].startswith("-"):
        files = argv
    else:
        fail("usage: affected_tasks.py --all | --diff BASE HEAD | FILE...")

    modules = read_modules()
    affected, reason = affected_modules(files, modules)
    tasks = tasks_for(affected, modules)

    lines = [f"{step}={' '.join(names)}" for step, names in tasks.items()]
    print("\n".join(lines))
    if os.environ.get("GITHUB_OUTPUT"):
        with open(os.environ["GITHUB_OUTPUT"], "a") as f:
            f.write("\n".join(lines) + "\n")
    if os.environ.get("GITHUB_STEP_SUMMARY"):
        skipped = sorted(set(modules) - affected)
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a") as f:
            f.write(f"### Affected modules\n\n{reason}\n\n")
            f.write(f"- Affected: {', '.join(f'`{m}`' for m in sorted(affected)) or 'none'}\n")
            f.write(f"- Skipped: {', '.join(f'`{m}`' for m in skipped) or 'none'}\n")


if __name__ == "__main__":
    main(sys.argv[1:])
