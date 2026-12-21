package uk.co.zac_h.spacex.feature.settings

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import uk.co.zac_h.spacex.core.billing.Tip
import uk.co.zac_h.spacex.core.billing.TipEvent
import uk.co.zac_h.spacex.core.billing.TipJarState
import uk.co.zac_h.spacex.core.billing.TipSize
import uk.co.zac_h.spacex.core.data.SettingsRepository
import uk.co.zac_h.spacex.core.model.AlertPreferences
import uk.co.zac_h.spacex.core.model.DarkThemeConfig
import uk.co.zac_h.spacex.core.model.QuietHours
import uk.co.zac_h.spacex.core.notifications.NotificationAccessState
import uk.co.zac_h.spacex.core.testing.FakeNotificationAccess
import uk.co.zac_h.spacex.core.testing.FakeTipJar
import uk.co.zac_h.spacex.core.testing.MainDispatcherRule
import uk.co.zac_h.spacex.core.testing.testSettingsRepository

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private lateinit var repository: SettingsRepository
    private val access = FakeNotificationAccess()

    @Before
    fun setUp() {
        repository = testSettingsRepository(temporaryFolder.root, mainDispatcherRule.dispatcher)
    }

    private val tipJar = FakeTipJar()

    private fun viewModel() = SettingsViewModel(repository, tipJar, access)

    /** Stands in for the screen: the state only follows the settings while it is collected. */
    private fun TestScope.observe(viewModel: SettingsViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.settingsUiState.collect {}
        }
    }

    @Test
    fun `a fresh install shows the defaults, with both alerts off`() = runTest {
        val viewModel = viewModel()
        observe(viewModel)

        assertEquals(SettingsUiState(), viewModel.settingsUiState.value)
        assertEquals(AlertPreferences(), viewModel.settingsUiState.value.alerts)
    }

    @Test
    fun `stored settings are shown`() = runTest {
        repository.setDarkThemeConfig(DarkThemeConfig.DARK)
        repository.setDynamicColorPreferences(false)
        repository.setAlertPreferences(AlertPreferences(reminders = true, changes = false))
        repository.setQuietHours(QuietHours(enabled = true, startMinutes = 60, endMinutes = 120))
        access.state = NotificationAccessState(changesChannelOn = false)

        val viewModel = viewModel()
        observe(viewModel)

        assertEquals(
            SettingsUiState(
                useDynamicColor = false,
                darkThemeConfig = DarkThemeConfig.DARK,
                alerts = AlertPreferences(reminders = true, changes = false),
                quietHours = QuietHours(enabled = true, startMinutes = 60, endMinutes = 120),
                notificationAccess = NotificationAccessState(changesChannelOn = false),
            ),
            viewModel.settingsUiState.value,
        )
    }

    @Test
    fun `turning an alert on stores it and leaves the other as it was`() = runTest {
        repository.setAlertPreferences(AlertPreferences(reminders = false, changes = true))
        val viewModel = viewModel()
        observe(viewModel)

        viewModel.updateAlerts { it.copy(reminders = true) }

        val expected = AlertPreferences(reminders = true, changes = true)
        assertEquals(expected, repository.alertPreferencesFlow.first())
        assertEquals(expected, viewModel.settingsUiState.value.alerts)
    }

    @Test
    fun `changing an alert reads again what Android allows`() = runTest {
        val viewModel = viewModel()
        observe(viewModel)
        assertFalse(viewModel.settingsUiState.value.alertsBlocked)

        // The user turned notifications off in system settings since the screen opened.
        access.state = NotificationAccessState(appAllowed = false)
        viewModel.updateAlerts { it.copy(reminders = true) }

        assertTrue(viewModel.settingsUiState.value.alertsBlocked)
    }

    @Test
    fun `coming back from system settings picks up what Android now allows`() = runTest {
        access.state = NotificationAccessState(appAllowed = false)
        val viewModel = viewModel()
        observe(viewModel)
        assertFalse(viewModel.settingsUiState.value.notificationAccess.appAllowed)

        access.state = NotificationAccessState(appAllowed = true)
        assertFalse(viewModel.settingsUiState.value.notificationAccess.appAllowed)

        viewModel.refreshNotificationAccess()
        assertTrue(viewModel.settingsUiState.value.notificationAccess.appAllowed)
    }

    @Test
    fun `changing quiet hours stores the change and keeps the rest`() = runTest {
        repository.setQuietHours(QuietHours(enabled = false, startMinutes = 60, endMinutes = 120))
        val viewModel = viewModel()
        observe(viewModel)

        viewModel.updateQuietHours { it.copy(enabled = true) }

        val expected = QuietHours(enabled = true, startMinutes = 60, endMinutes = 120)
        assertEquals(expected, repository.quietHoursFlow.first())
        assertEquals(expected, viewModel.settingsUiState.value.quietHours)
    }

    @Test
    fun `the theme and dynamic colour choices are stored`() = runTest {
        val viewModel = viewModel()
        observe(viewModel)

        viewModel.updateDarkThemeConfig(DarkThemeConfig.LIGHT)
        viewModel.updateDynamicColorPreferences(false)

        assertEquals(DarkThemeConfig.LIGHT, repository.darkThemeConfigFlow.first())
        assertFalse(repository.useDynamicColorFlow.first())
        assertEquals(DarkThemeConfig.LIGHT, viewModel.settingsUiState.value.darkThemeConfig)
        assertFalse(viewModel.settingsUiState.value.useDynamicColor)
    }

    @Test
    fun `the permission is needed only while Android says so`() {
        val viewModel = viewModel()

        access.needsPermission = true
        assertTrue(viewModel.needsNotificationPermission)

        access.needsPermission = false
        assertFalse(viewModel.needsNotificationPermission)
    }

    @Test
    fun `opening Settings loads the tips and shows what the tip jar reports`() {
        val viewModel = viewModel()
        assertEquals(1, tipJar.refreshes)
        assertEquals(TipJarState.Loading, viewModel.tipJarState.value)

        val ready = TipJarState.Ready(listOf(Tip("tip_small", TipSize.SMALL, "£1.99")))
        tipJar.state.value = ready

        assertEquals(ready, viewModel.tipJarState.value)
    }

    @Test
    fun `the result of a tip is shown until the next one`() = runTest {
        val viewModel = viewModel()
        assertNull(viewModel.tipEvent.value)

        tipJar.emit(TipEvent.PENDING)
        assertEquals(TipEvent.PENDING, viewModel.tipEvent.value)

        tipJar.emit(TipEvent.THANK_YOU)
        assertEquals(TipEvent.THANK_YOU, viewModel.tipEvent.value)
    }
}
