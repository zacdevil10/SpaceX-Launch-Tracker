package uk.co.zac_h.spacex.core.testing

import androidx.paging.PagingData
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import uk.co.zac_h.spacex.core.data.VehicleRepository
import uk.co.zac_h.spacex.core.model.Launcher
import uk.co.zac_h.spacex.core.model.Rocket
import uk.co.zac_h.spacex.core.model.Spacecraft
import uk.co.zac_h.spacex.core.model.SpacecraftConfiguration

/**
 * A [VehicleRepository] a test fills in by hand. The agency lists are null, as on a fresh install,
 * until the test sets them.
 */
class FakeVehicleRepository : VehicleRepository {

    override val rockets = MutableStateFlow<List<Rocket>?>(null)
    override val spacecraftConfigurations = MutableStateFlow<List<SpacecraftConfiguration>?>(null)

    /** The stored boosters and spacecraft that [launcher] and [spacecraft] can find. */
    val storedLaunchers = MutableStateFlow<List<Launcher>>(emptyList())
    val storedSpacecraft = MutableStateFlow<List<Spacecraft>>(emptyList())

    /** What [refreshAgency] throws, as the real repository does on a failed fetch, or null. */
    var refreshAgencyFailure: Throwable? = null

    /** The `force` argument of each call, in order. */
    val refreshAgencyCalls = mutableListOf<Boolean>()

    private var held: CompletableDeferred<Unit>? = null

    /** Makes agency refreshes wait, as a slow network would, until [finishRefreshes]. */
    fun holdRefreshes() {
        held = CompletableDeferred()
    }

    fun finishRefreshes() {
        held?.complete(Unit)
        held = null
    }

    override suspend fun refreshAgency(force: Boolean) {
        refreshAgencyCalls += force
        held?.await()
        refreshAgencyFailure?.let { throw it }
    }

    override fun launchers(): Flow<PagingData<Launcher>> = flowOf(PagingData.empty())

    override fun spacecraft(): Flow<PagingData<Spacecraft>> = flowOf(PagingData.empty())

    override fun rocket(id: String): Flow<Rocket?> =
        rockets.map { rockets -> rockets?.firstOrNull { it.id.toString() == id } }

    override fun spacecraftConfiguration(id: String): Flow<SpacecraftConfiguration?> =
        spacecraftConfigurations.map { configs -> configs?.firstOrNull { it.id.toString() == id } }

    override fun launcher(id: String): Flow<Launcher?> =
        storedLaunchers.map { launchers -> launchers.firstOrNull { it.id.toString() == id } }

    override fun spacecraft(id: String): Flow<Spacecraft?> =
        storedSpacecraft.map { spacecraft -> spacecraft.firstOrNull { it.id.toString() == id } }
}
