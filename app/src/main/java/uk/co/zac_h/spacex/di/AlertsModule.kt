package uk.co.zac_h.spacex.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import uk.co.zac_h.spacex.BuildConfig
import uk.co.zac_h.spacex.core.notifications.StagingAlertsAvailable

@Module
@InstallIn(SingletonComponent::class)
object AlertsModule {

    /** Only the dev flavour offers the staging alerts switch. */
    @Provides
    @StagingAlertsAvailable
    fun stagingAlertsAvailable(): Boolean = BuildConfig.STAGING_ALERTS
}
