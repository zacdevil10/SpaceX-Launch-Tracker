package uk.co.zac_h.spacex.core.billing

import android.content.Context
import android.os.Build
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object BillingModule {

    @Provides
    @Singleton
    fun providesTipJar(@ApplicationContext context: Context): TipJar =
        if (isInstalledFromPlay(context)) {
            PlayTipJar(
                gateway = PlayBillingGateway(context),
                scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
            )
        } else {
            NotFromPlayTipJar
        }

    /**
     * Play Billing only works for installs from Google Play, so GitHub APKs and debug builds
     * installed from Android Studio get the Buy Me a Coffee link instead.
     */
    private fun isInstalledFromPlay(context: Context): Boolean = runCatching {
        val packageManager = context.packageManager
        val installer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            packageManager.getInstallSourceInfo(context.packageName).installingPackageName
        } else {
            @Suppress("DEPRECATION")
            packageManager.getInstallerPackageName(context.packageName)
        }
        installer == PLAY_STORE_PACKAGE
    }.getOrDefault(false)

    private const val PLAY_STORE_PACKAGE = "com.android.vending"
}
