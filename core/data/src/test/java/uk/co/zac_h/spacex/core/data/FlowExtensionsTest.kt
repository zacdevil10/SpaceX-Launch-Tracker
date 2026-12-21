package uk.co.zac_h.spacex.core.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import uk.co.zac_h.spacex.core.model.ApiResult

class FlowExtensionsTest {

    private val failure = ApiResult.Failure(IllegalStateException("offline"))

    private fun state(
        data: String?,
        refresh: ApiResult<Unit>,
    ) = runBlocking {
        flowOf(data).withRefresh(flowOf(refresh)).first()
    }

    @Test
    fun `stored data is shown whatever the refresh did`() {
        assertEquals(ApiResult.Success("stored"), state("stored", ApiResult.Pending))
        assertEquals(ApiResult.Success("stored"), state("stored", failure))
        assertEquals(ApiResult.Success("stored"), state("stored", ApiResult.Success(Unit)))
    }

    @Test
    fun `a failure is shown only when nothing is stored`() {
        assertEquals(failure, state(null, failure))
    }

    @Test
    fun `nothing stored is pending until the refresh fails`() {
        assertEquals(ApiResult.Pending, state(null, ApiResult.Pending))
        assertEquals(ApiResult.Pending, state(null, ApiResult.Success(Unit)))
    }
}
