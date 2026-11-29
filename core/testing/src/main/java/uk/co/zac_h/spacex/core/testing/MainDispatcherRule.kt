package uk.co.zac_h.spacex.core.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import kotlin.time.TimeSource

/**
 * Replaces the main dispatcher, which viewModelScope runs on, for the length of a test. The
 * default dispatcher runs coroutines straight away, so a ViewModel has finished what it launched
 * by the time the call that launched it returns. `runTest` shares this rule's virtual time.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    val dispatcher: TestDispatcher = UnconfinedTestDispatcher()
) : TestWatcher() {

    /** Virtual time, for a ViewModel that takes a [TimeSource]. Moves only when the test moves it. */
    val timeSource: TimeSource get() = dispatcher.scheduler.timeSource

    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
