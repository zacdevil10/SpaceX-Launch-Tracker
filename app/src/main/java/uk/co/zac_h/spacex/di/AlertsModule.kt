package uk.co.zac_h.spacex.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import uk.co.zac_h.spacex.BuildConfig
import uk.co.zac_h.spacex.core.notifications.AlertTopicPrefix
import uk.co.zac_h.spacex.core.notifications.AlertTopics

@Module
@InstallIn(SingletonComponent::class)
object AlertsModule {

    /** Dev builds subscribe to the staging Worker's topics, so they never get real alerts. */
    @Provides
    @AlertTopicPrefix
    fun alertTopicPrefix(): String =
        if (BuildConfig.STAGING_ALERTS) AlertTopics.STAGING_PREFIX else ""
}
