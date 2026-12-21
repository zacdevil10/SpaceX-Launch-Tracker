package uk.co.zac_h.spacex.network.debug

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import uk.co.zac_h.spacex.network.LaunchLibraryEnvironment
import uk.co.zac_h.spacex.network.LaunchLibraryEnvironmentSource
import uk.co.zac_h.spacex.network.R
import javax.inject.Singleton

/**
 * Release builds have no debug tools and always call the production server. The one exception is
 * the builds the baseline profile journeys and benchmarks run against, which are release builds
 * with `launch_library_development_server` switched on at build time.
 */
@Module
@InstallIn(SingletonComponent::class)
object LaunchLibraryEnvironmentModule {

    @Provides
    @Singleton
    fun providesLaunchLibraryEnvironmentSource(
        @ApplicationContext context: Context,
    ): LaunchLibraryEnvironmentSource {
        val environment =
            if (context.resources.getBoolean(R.bool.launch_library_development_server)) {
                LaunchLibraryEnvironment.DEVELOPMENT
            } else {
                LaunchLibraryEnvironment.PRODUCTION
            }
        return LaunchLibraryEnvironmentSource { environment }
    }
}
