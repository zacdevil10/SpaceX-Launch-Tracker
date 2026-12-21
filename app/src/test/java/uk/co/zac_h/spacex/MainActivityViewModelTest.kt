package uk.co.zac_h.spacex

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import uk.co.zac_h.spacex.core.data.SettingsRepository
import uk.co.zac_h.spacex.core.model.AlertPreferences
import uk.co.zac_h.spacex.core.model.DarkThemeConfig
import uk.co.zac_h.spacex.core.notifications.AlertsPrompt
import uk.co.zac_h.spacex.core.testing.FakeNotificationAccess
import uk.co.zac_h.spacex.core.testing.MainDispatcherRule
import uk.co.zac_h.spacex.core.testing.testSettingsRepository
import uk.co.zac_h.spacex.feature.settings.SettingsUiState

/** When the first-launch "Get launch alerts?" prompt shows, and what each answer records. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainActivityViewModelTest {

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

    private fun viewModel() = MainActivityViewModel(repository, access)

    @Test
    fun `a new install is asked, and nothing is recorded until it answers`() = runTest {
        access.updatedInstall = false

        val viewModel = viewModel()

        assertEquals(true, viewModel.showAlertsPrompt.value)
        assertNull(repository.alertsPromptVersionFlow.first())
    }

    @Test
    fun `an install that predates alerts is not asked, and that is recorded`() = runTest {
        access.updatedInstall = true

        val viewModel = viewModel()

        assertEquals(false, viewModel.showAlertsPrompt.value)
        assertEquals(AlertsPrompt.VERSION, repository.alertsPromptVersionFlow.first())
        assertEquals(AlertPreferences(), repository.alertPreferencesFlow.first())
    }

    @Test
    fun `someone who already answered is not asked again`() = runTest {
        repository.setAlertsPromptVersion(AlertsPrompt.VERSION)

        assertEquals(false, viewModel().showAlertsPrompt.value)
    }

    @Test
    fun `someone who answered an older prompt is asked again`() = runTest {
        repository.setAlertsPromptVersion(AlertsPrompt.VERSION - 1)
        access.updatedInstall = true

        assertEquals(true, viewModel().showAlertsPrompt.value)
    }

    @Test
    fun `Turn on hides the prompt, records the answer and turns both alerts on`() = runTest {
        val viewModel = viewModel()

        viewModel.answerAlertsPrompt(turnOn = true)

        assertEquals(false, viewModel.showAlertsPrompt.value)
        assertEquals(AlertsPrompt.VERSION, repository.alertsPromptVersionFlow.first())
        assertEquals(
            AlertPreferences(reminders = true, changes = true),
            repository.alertPreferencesFlow.first(),
        )
    }

    @Test
    fun `Not now hides the prompt, records the answer and leaves both alerts off`() = runTest {
        val viewModel = viewModel()

        viewModel.answerAlertsPrompt(turnOn = false)

        assertEquals(false, viewModel.showAlertsPrompt.value)
        assertEquals(AlertsPrompt.VERSION, repository.alertsPromptVersionFlow.first())
        assertEquals(AlertPreferences(), repository.alertPreferencesFlow.first())
    }

    @Test
    fun `an answered prompt stays answered the next time the app opens`() = runTest {
        viewModel().answerAlertsPrompt(turnOn = false)

        assertEquals(false, viewModel().showAlertsPrompt.value)
    }

    @Test
    fun `the theme follows the stored settings`() = runTest {
        repository.setDarkThemeConfig(DarkThemeConfig.DARK)
        repository.setDynamicColorPreferences(false)

        assertEquals(
            SettingsUiState(useDynamicColor = false, darkThemeConfig = DarkThemeConfig.DARK),
            viewModel().settings.first { it != SettingsUiState() },
        )
    }
}
