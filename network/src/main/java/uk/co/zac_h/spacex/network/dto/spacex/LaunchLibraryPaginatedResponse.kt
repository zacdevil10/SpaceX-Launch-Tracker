package uk.co.zac_h.spacex.network.dto.spacex

import kotlinx.serialization.Serializable

/**
 * Launch Library's paginated list envelope. Hand-written rather than generated so it can be
 * generic over the concrete `mode` model each endpoint returns.
 */
@Serializable
data class LaunchLibraryPaginatedResponse<T>(
    val count: Int,
    val next: String? = null,
    val previous: String? = null,
    val results: List<T>
)

