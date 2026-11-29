package uk.co.zac_h.spacex.core.notifications.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import uk.co.zac_h.spacex.core.notifications.FirebaseTopicMessaging
import uk.co.zac_h.spacex.core.notifications.NotificationAccess
import uk.co.zac_h.spacex.core.notifications.SystemNotificationAccess
import uk.co.zac_h.spacex.core.notifications.TopicMessaging

@Module
@InstallIn(SingletonComponent::class)
abstract class NotificationsModule {

    @Binds
    abstract fun bindTopicMessaging(messaging: FirebaseTopicMessaging): TopicMessaging

    @Binds
    abstract fun bindNotificationAccess(access: SystemNotificationAccess): NotificationAccess
}
