package uk.co.zac_h.spacex.network.store

import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import uk.co.zac_h.spacex.core.database.ListItemEntity
import kotlin.coroutines.cancellation.CancellationException

/**
 * Fills a [ListStore] as its list is opened and scrolled. Opening is skipped while the list is
 * fresh; scrolling past the last stored item fetches the next page.
 */
@OptIn(ExperimentalPagingApi::class)
internal class ListItemsMediator(
    private val store: ListStore<*>,
) : RemoteMediator<Int, ListItemEntity>() {

    override suspend fun initialize(): InitializeAction = if (store.isFresh()) {
        InitializeAction.SKIP_INITIAL_REFRESH
    } else {
        InitializeAction.LAUNCH_INITIAL_REFRESH
    }

    // Paging can only show an error and offer a retry if every failure comes back as a result.
    @Suppress("TooGenericExceptionCaught")
    override suspend fun load(
        loadType: LoadType,
        state: PagingState<Int, ListItemEntity>,
    ): MediatorResult = when (loadType) {
        LoadType.PREPEND -> MediatorResult.Success(endOfPaginationReached = true)

        LoadType.REFRESH -> try {
            store.refresh(state.config.pageSize)
            MediatorResult.Success(endOfPaginationReached = false)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            MediatorResult.Error(e)
        }

        LoadType.APPEND -> try {
            MediatorResult.Success(endOfPaginationReached = store.loadMore(state.config.pageSize))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            MediatorResult.Error(e.toApiException())
        }
    }
}
