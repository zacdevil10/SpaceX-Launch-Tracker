package uk.co.zac_h.spacex.core.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import uk.co.zac_h.spacex.core.model.ApiResult

/**
 * Stored data as a screen state: the data whenever there is some, even while [refresh] is running
 * or after it failed. A failure is shown only when nothing is stored.
 */
fun <T : Any> Flow<T?>.withRefresh(refresh: Flow<ApiResult<Unit>>): Flow<ApiResult<T>> =
    combine(this, refresh) { data, result ->
        when {
            data != null -> ApiResult.Success(data)
            result is ApiResult.Failure -> result
            else -> ApiResult.Pending
        }
    }
