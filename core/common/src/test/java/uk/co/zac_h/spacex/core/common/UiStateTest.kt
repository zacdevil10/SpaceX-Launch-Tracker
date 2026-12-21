package uk.co.zac_h.spacex.core.common

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class UiStateTest {

    private val failure = UiState.Error(IllegalStateException("offline"))

    private fun state(
        data: String?,
        refresh: UiState<Unit>,
    ) = runBlocking {
        flowOf(data).asUiState(flowOf(refresh)).first()
    }

    @Test
    fun `stored data is shown whatever the refresh did`() {
        assertEquals(UiState.Success("stored"), state("stored", UiState.Loading))
        assertEquals(UiState.Success("stored"), state("stored", failure))
        assertEquals(UiState.Success("stored"), state("stored", UiState.Success(Unit)))
    }

    @Test
    fun `a failure is shown only when nothing is stored`() {
        assertEquals(failure, state(null, failure))
    }

    @Test
    fun `nothing stored is loading until the refresh fails`() {
        assertEquals(UiState.Loading, state(null, UiState.Loading))
        assertEquals(UiState.Loading, state(null, UiState.Success(Unit)))
    }

    @Test
    fun `a block that returns is loading then success`() {
        val states = runBlocking { uiStateOf { 1 }.toList() }

        assertEquals(listOf(UiState.Loading, UiState.Success(1)), states)
    }

    @Test
    fun `a block that throws is loading then error`() {
        val exception = IllegalStateException("offline")

        val states = runBlocking { uiStateOf<Unit> { throw exception }.toList() }

        assertEquals(listOf(UiState.Loading, UiState.Error(exception)), states)
    }

    @Test
    fun `map transforms only a success`() {
        assertEquals(UiState.Success(2), UiState.Success(1).map { it + 1 })
        assertEquals(UiState.Loading, UiState.Loading.map { _: Int -> 0 })
        assertEquals(failure, failure.map { _: Int -> 0 })
    }
}
