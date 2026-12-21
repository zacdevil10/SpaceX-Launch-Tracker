package uk.co.zac_h.spacex.core.common

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart

/**
 * What a screen that has to wait for its content shows. ViewModels build it from the plain flows
 * and suspend functions of the repositories, which throw when a fetch fails; [UiStateContent]
 * draws it.
 */
sealed interface UiState<out T> {

    data object Loading : UiState<Nothing>

    data class Success<out T>(
        val data: T,
    ) : UiState<T>

    data class Error(
        val exception: Throwable,
    ) : UiState<Nothing>
}

/** Transforms the content of a [UiState.Success], leaving the other states as they are. */
inline fun <T, R> UiState<T>.map(transform: (T) -> R): UiState<R> = when (this) {
    is UiState.Loading -> this
    is UiState.Success -> UiState.Success(transform(data))
    is UiState.Error -> this
}

/**
 * The progress of [block] as a flow: [UiState.Loading], then [UiState.Success] with its result,
 * or [UiState.Error] if it throws.
 */
fun <T> uiStateOf(block: suspend () -> T): Flow<UiState<T>> =
    flow<UiState<T>> { emit(UiState.Success(block())) }
        .onStart { emit(UiState.Loading) }
        .catch { emit(UiState.Error(it)) }

/**
 * Stored data as a screen state: the data whenever there is some, even while [refresh] is running
 * or after it failed. A failure is shown only when nothing is stored.
 */
fun <T : Any> Flow<T?>.asUiState(refresh: Flow<UiState<Unit>>): Flow<UiState<T>> =
    combine(this, refresh) { data, result ->
        when {
            data != null -> UiState.Success(data)
            result is UiState.Error -> result
            else -> UiState.Loading
        }
    }
