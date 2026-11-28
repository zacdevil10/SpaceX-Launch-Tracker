package uk.co.zac_h.spacex.network

import retrofit2.HttpException
import uk.co.zac_h.spacex.core.model.TooManyRequestsException
import uk.co.zac_h.spacex.network.retrofit.RateLimitInterceptor

/** Turns an HTTP error into the exception the screens show, reading the wait from a 429. */
fun HttpException.toApiException(): Exception = when (code()) {
    429 -> TooManyRequestsException(
        RateLimitInterceptor.secondsFromThrottleMessage(
            runCatching { response()?.errorBody()?.string() }.getOrNull()
        )?.toInt()
    )
    else -> Exception(message())
}
