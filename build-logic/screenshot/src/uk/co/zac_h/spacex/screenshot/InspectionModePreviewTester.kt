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
 *
 * It also skips previews declared in other modules. The scan covers every package under the
 * module's namespace, and `:app`'s namespace is the parent of every other module's, so without
 * this `:app` would record each library's previews again.
 */
@OptIn(ExperimentalRoborazziApi::class)
class InspectionModePreviewTester(
    private val default: AndroidComposePreviewTester = AndroidComposePreviewTester(
        InspectionModeCapturer
    )
) : ComposePreviewTester<AndroidPreviewJUnit4TestParameter> by default {
    override fun testParameters(): List<AndroidPreviewJUnit4TestParameter> =
        default.testParameters().filter { isDeclaredInThisModule(it.preview.declaringClass) }
}

/**
 * Every module reaches the test classpath as a jar, but only the module under test has its jar in
 * the same build directory as this tester's compiled class.
 */
private fun isDeclaredInThisModule(className: String): Boolean {
    val moduleBuildDir = classLocation(InspectionModePreviewTester::class.java.name)
        ?.substringBefore("/build/", missingDelimiterValue = "")
        ?.takeIf { it.isNotEmpty() }
        ?: return true
    return classLocation(className)?.startsWith("$moduleBuildDir/build/") ?: true
}

private fun classLocation(className: String): String? = InspectionModePreviewTester::class.java
    .classLoader
    ?.getResource("${className.replace('.', '/')}.class")
    ?.path
    ?.removePrefix("file:")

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
