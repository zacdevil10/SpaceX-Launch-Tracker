package uk.co.zac_h.spacex.screenshot

import com.github.takahirom.roborazzi.AndroidComposePreviewTester
import com.github.takahirom.roborazzi.ComposePreviewTester
import com.github.takahirom.roborazzi.ComposePreviewTester.TestParameter.JUnit4TestParameter.AndroidPreviewJUnit4TestParameter
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziComposeInspectionModeOption

/**
 * Roborazzi's default preview tester with [androidx.compose.ui.platform.LocalInspectionMode] set,
 * as Android Studio sets it for a preview.
 *
 * Without it, composables that check inspection mode behave as they do in the app: images load
 * from the network and progress indicators spin, so a screenshot would depend on the network and
 * on timing. The convention plugin adds this file to the test sources of every module that has
 * screenshot tests, so the modules need no test code of their own.
 */
@OptIn(ExperimentalRoborazziApi::class)
class InspectionModePreviewTester :
    ComposePreviewTester<AndroidPreviewJUnit4TestParameter> by AndroidComposePreviewTester(
        InspectionModeCapturer
    )

@OptIn(ExperimentalRoborazziApi::class)
private object InspectionModeCapturer : AndroidComposePreviewTester.Capturer {
    private val default = AndroidComposePreviewTester.DefaultCapturer()

    override fun capture(parameter: AndroidComposePreviewTester.CaptureParameter) {
        default.capture(
            AndroidComposePreviewTester.CaptureParameter(
                preview = parameter.preview,
                filePath = parameter.filePath,
                roborazziComposeOptions = parameter.roborazziComposeOptions.builder()
                    .addOption(RoborazziComposeInspectionModeOption(inspectionMode = true))
                    .build(),
                roborazziOptions = parameter.roborazziOptions
            )
        )
    }
}
