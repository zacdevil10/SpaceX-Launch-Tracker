package uk.co.zac_h.spacex.core.testing

import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import uk.co.zac_h.spacex.core.data.AstronautRepository
import uk.co.zac_h.spacex.core.model.Astronaut

/** An [AstronautRepository] whose stored astronauts a test sets by hand. */
class FakeAstronautRepository : AstronautRepository {

    val storedAstronauts = MutableStateFlow<List<Astronaut>>(emptyList())

    override fun astronauts(): Flow<PagingData<Astronaut>> = flowOf(PagingData.empty())

    override fun astronaut(id: String): Flow<Astronaut?> =
        storedAstronauts.map { astronauts -> astronauts.firstOrNull { it.id.toString() == id } }
}
