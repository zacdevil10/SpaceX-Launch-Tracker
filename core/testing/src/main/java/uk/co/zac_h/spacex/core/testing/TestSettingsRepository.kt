package uk.co.zac_h.spacex.core.testing

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.TestDispatcher
import uk.co.zac_h.spacex.core.data.SettingsRepository
import java.io.File

/**
 * The real [SettingsRepository] over an empty DataStore file in [folder], so tests exercise the
 * same reads and writes as the app. Pass a JUnit `TemporaryFolder`'s root, and the test's main
 * dispatcher so the DataStore's work runs in the test's own time.
 */
fun testSettingsRepository(folder: File, dispatcher: TestDispatcher): SettingsRepository =
    SettingsRepository(
        PreferenceDataStoreFactory.create(
            scope = CoroutineScope(dispatcher + Job()),
            produceFile = { File(folder, "settings.preferences_pb") }
        )
    )
