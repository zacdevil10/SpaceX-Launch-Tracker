package uk.co.zac_h.spacex.wear

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import uk.co.zac_h.spacex.core.wearsync.UpcomingLaunchesPayload
import uk.co.zac_h.spacex.core.wearsync.WearLaunch
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class WearLaunchesUiStateTest {

    private val payload = UpcomingLaunchesPayload(
        sentAtEpochMillis = 1,
        launches = listOf(WearLaunch(id = "a", name = "Crew-12"))
    )

    @Test
    fun `shows the prompt when the phone never answers`() = runTest {
        val states = flow<UpcomingLaunchesPayload?> { awaitCancellation() }
            .toUiState(waitingAfter = 3.seconds)
            .take(1)
            .toList()

        assertEquals(listOf(WearLaunchesUiState.WaitingForPhone), states)
    }

    @Test
    fun `shows the launches when they arrive late`() = runTest {
        val states = flow {
            kotlinx.coroutines.delay(10_000)
            emit(payload)
        }
            .toUiState(waitingAfter = 3.seconds)
            .take(2)
            .toList()

        assertEquals(
            listOf(WearLaunchesUiState.WaitingForPhone, WearLaunchesUiState.Loaded(payload.launches)),
            states
        )
    }

    @Test
    fun `skips the prompt when the launches arrive in time`() = runTest {
        val states = flow<UpcomingLaunchesPayload?> { emit(payload) }
            .toUiState(waitingAfter = 3.seconds)
            .toList()

        assertEquals(listOf(WearLaunchesUiState.Loaded(payload.launches)), states)
    }
}
