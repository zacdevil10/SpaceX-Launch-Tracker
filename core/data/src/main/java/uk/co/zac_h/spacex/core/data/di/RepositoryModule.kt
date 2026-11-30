package uk.co.zac_h.spacex.core.data.di

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import uk.co.zac_h.spacex.core.data.AstronautRepository
import uk.co.zac_h.spacex.core.data.LaunchRepository
import uk.co.zac_h.spacex.core.data.NewsRepository
import uk.co.zac_h.spacex.core.data.SpaceflightNewsRepository
import uk.co.zac_h.spacex.core.data.StoreAstronautRepository
import uk.co.zac_h.spacex.core.data.StoreLaunchRepository
import uk.co.zac_h.spacex.core.data.StoreVehicleRepository
import uk.co.zac_h.spacex.core.data.VehicleRepository
import kotlin.time.TimeSource

@Module
@InstallIn(SingletonComponent::class)
internal abstract class RepositoryModule {

    @Binds
    abstract fun bindLaunchRepository(repository: StoreLaunchRepository): LaunchRepository

    @Binds
    abstract fun bindNewsRepository(repository: SpaceflightNewsRepository): NewsRepository

    @Binds
    abstract fun bindVehicleRepository(repository: StoreVehicleRepository): VehicleRepository

    @Binds
    abstract fun bindAstronautRepository(repository: StoreAstronautRepository): AstronautRepository

    companion object {

        /**
         * The clock ViewModels measure the refresh cooldown with. Monotonic, so changing the
         * device's time can't shorten or stretch a cooldown, and injected so tests control it.
         */
        @Provides
        fun providesTimeSource(): TimeSource = TimeSource.Monotonic
    }
}
