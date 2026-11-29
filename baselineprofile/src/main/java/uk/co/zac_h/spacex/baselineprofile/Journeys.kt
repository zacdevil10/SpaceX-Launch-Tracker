package uk.co.zac_h.spacex.baselineprofile

import android.os.SystemClock
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until

/** The app the journeys drive. Every flavour and build type uses the same id. */
internal const val TARGET_PACKAGE = "uk.co.zac_h.spacex"

// Test tags set in :feature:launch. The app exposes them to UI Automator as resource ids, so a
// tag renamed there must be renamed here too.
private const val UPCOMING_LIST = "launches:upcoming"
private const val PREVIOUS_LIST = "launches:previous"
private const val LAUNCH_ITEM = "launch:item"
private const val LAUNCH_DETAILS = "launch:details"

private const val TIMEOUT_MS = 30_000L

// A swipe is injected in steps of 5 ms, so this crosses half the list in 50 ms: fast enough to fling.
private const val FLING_STEPS = 10
private const val FLING_SETTLE_MS = 1_500L

/**
 * Waits until the upcoming launches are on screen, which is when the app is ready to use.
 *
 * A fresh install asks "Get launch alerts?" before anything else, so this answers "Not now" if
 * the question shows up.
 */
internal fun MacrobenchmarkScope.waitForLaunches() {
    val deadline = SystemClock.uptimeMillis() + TIMEOUT_MS
    while (SystemClock.uptimeMillis() < deadline) {
        if (device.hasObject(By.res(LAUNCH_ITEM))) return
        device.findObject(By.text("Not now"))?.click()
        SystemClock.sleep(100)
    }
    error("The launch list did not load within ${TIMEOUT_MS / 1000} seconds. Is the device online?")
}

/** Flings the upcoming launches down and back up. */
internal fun MacrobenchmarkScope.scrollUpcomingLaunches() = flingDownAndUp(UPCOMING_LIST)

/** Switches to the Past tab and flings its list, which loads more pages as it goes. */
internal fun MacrobenchmarkScope.scrollPreviousLaunches() {
    val pastTab = device.findObject(By.text("Past"))
    if (pastTab != null) {
        pastTab.click()
    } else {
        // The tab label changed: swipe across to the second page of the pager.
        list(UPCOMING_LIST).swipe(Direction.LEFT, 0.8f)
    }
    device.waitForIdle()
    flingDownAndUp(PREVIOUS_LIST)
}

/** Switches back to the Upcoming tab, where every journey starts. */
internal fun MacrobenchmarkScope.showUpcomingLaunches() {
    device.findObject(By.text("Upcoming"))?.click() ?: list(PREVIOUS_LIST).swipe(Direction.RIGHT, 0.8f)
    device.waitForIdle()
}

/** Opens a launch from the upcoming list, scrolls its details, and goes back to the list. */
internal fun MacrobenchmarkScope.openLaunchDetails() {
    val launches = list(UPCOMING_LIST).findObjects(By.res(LAUNCH_ITEM))
    // The first card is the large "next launch" one. Prefer an ordinary row when there is one.
    val launch = launches.getOrNull(1) ?: launches.firstOrNull()
        ?: error("There are no upcoming launches to open.")
    launch.click()

    val details = device.wait(Until.findObject(By.res(LAUNCH_DETAILS)), TIMEOUT_MS)
        ?: error("The launch details did not open.")
    flingContent(details, Direction.DOWN)

    device.pressBack()
    device.waitForIdle()
    waitForLaunches()
}

private fun MacrobenchmarkScope.flingDownAndUp(tag: String) {
    val list = list(tag)
    flingContent(list, Direction.DOWN)
    flingContent(list, Direction.UP)
}

/**
 * Flings the content of [target] so it moves towards [direction], with a quick swipe through the
 * middle of it.
 *
 * `UiObject2.fling` would be the obvious call, but it waits five seconds for a scroll event that
 * Compose lists never send, which makes every run slow and fills the frame timings with idle
 * frames.
 */
private fun MacrobenchmarkScope.flingContent(target: UiObject2, direction: Direction) {
    val bounds = target.visibleBounds
    val x = bounds.centerX()
    val top = bounds.top + bounds.height() / 4
    val bottom = bounds.bottom - bounds.height() / 4
    when (direction) {
        Direction.DOWN -> device.swipe(x, bottom, x, top, FLING_STEPS)
        else -> device.swipe(x, top, x, bottom, FLING_STEPS)
    }
    // Let the fling run out before the next gesture.
    SystemClock.sleep(FLING_SETTLE_MS)
    device.waitForIdle()
}

private fun MacrobenchmarkScope.list(tag: String): UiObject2 {
    val list = device.wait(Until.findObject(By.res(tag)), TIMEOUT_MS)
        ?: error("Could not find the list tagged $tag.")
    // Keep gestures away from the screen edges, where they would trigger system navigation.
    list.setGestureMargin(device.displayWidth / 5)
    return list
}
