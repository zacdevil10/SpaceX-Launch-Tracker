package uk.co.zac_h.spacex.screenshot

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/**
 * A screen size Google Play takes screenshots at, and the Robolectric qualifiers that give a
 * window of exactly that many pixels. Phone and tablet screenshots are 9:16 or 16:9, TV is 16:9
 * and Wear is square, as Play asks.
 *
 * The qualifiers are constants so tests can name them in `@Config`, which only takes constants.
 */
enum class PlayStoreDevice(val folder: String, val width: Int, val height: Int) {
    /** 1080 x 1920 at 2.5x: a 432 dp wide phone, so the bottom bar. */
    PHONE("phone", 1080, 1920),

    /** 1224 x 2176 at 2x: a 612 dp wide portrait tablet, so the navigation rail. */
    TABLET_7_INCH("tablet-7-inch", 1224, 2176),

    /** 2560 x 1440 at 2x: a 1280 dp wide landscape tablet, so list and detail side by side. */
    TABLET_10_INCH("tablet-10-inch", 2560, 1440),

    /** 1920 x 1080 at 2x: the 960 x 540 dp screen Android TV lays out for. */
    TV("tv", 1920, 1080),

    /** 454 x 454 at 2x: a large round watch. Play wants Wear screenshots square. */
    WEAR("wear", 454, 454);

    companion object {
        const val PHONE_QUALIFIERS = "w432dp-h768dp-port-400dpi"
        const val TABLET_7_INCH_QUALIFIERS = "w612dp-h1088dp-port-xhdpi"
        const val TABLET_10_INCH_QUALIFIERS = "w1280dp-h720dp-land-xhdpi"
        const val TV_QUALIFIERS = "w960dp-h540dp-land-television-xhdpi"
        const val WEAR_QUALIFIERS = "w227dp-h227dp-round-watch-xhdpi"
    }
}

/**
 * The system property naming the folder Play Store screenshots are saved to. The screenshot
 * convention plugin sets it, and only runs the `PlayStoreScreenshots` tests, when Gradle is given
 * `-PplayStoreScreenshots`.
 */
const val PLAY_STORE_SCREENSHOTS_DIR = "spacex.playStoreScreenshots.dir"

/**
 * Saves what the rule is showing as `<folder>/<device>/<name>.png`, ready to upload to Play.
 *
 * Play rejects screenshots with an alpha channel, so the image is saved as plain RGB. It fails if
 * the window isn't the size [device] promises, since Play checks sizes and aspect ratios.
 */
@OptIn(ExperimentalRoborazziApi::class)
fun ComposeContentTestRule.savePlayStoreScreenshot(device: PlayStoreDevice, name: String) {
    val dir = checkNotNull(System.getProperty(PLAY_STORE_SCREENSHOTS_DIR)) {
        "Run with -PplayStoreScreenshots, which sets $PLAY_STORE_SCREENSHOTS_DIR"
    }
    val file = File(dir, "${device.folder}/$name.png")
    file.parentFile?.mkdirs()

    waitForIdle()
    val capture = File.createTempFile("play-store-", ".png")
    try {
        onRoot().captureRoboImage(
            filePath = capture.path,
            roborazziOptions = RoborazziOptions(taskType = RoborazziTaskType.Record)
        )
        val image = ImageIO.read(capture)
        check(image.width == device.width && image.height == device.height) {
            "${device.name} should be ${device.width} x ${device.height}, " +
                "but the window drew ${image.width} x ${image.height}"
        }
        val rgb = BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_RGB)
        rgb.createGraphics().apply {
            drawImage(image, 0, 0, null)
            dispose()
        }
        ImageIO.write(rgb, "png", file)
    } finally {
        capture.delete()
    }
}
