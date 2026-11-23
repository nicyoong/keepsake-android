package com.keepsake.core.reminders

import android.content.Context
import com.keepsake.domain.timeline.ReconcileReminders
import com.keepsake.domain.timeline.ReminderPolicyRepository
import com.keepsake.domain.timeline.ReminderRepository
import com.keepsake.domain.timeline.ReminderScheduler
import com.keepsake.domain.timeline.SyncEventReminders
import com.keepsake.domain.timeline.TimelineClock
import com.keepsake.domain.timeline.TimelineRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ReminderModule {

    @Provides
    @Singleton
    fun provideReminderVisibility(preferences: NotificationPreferences): ReminderVisibility =
        preferences

    @Provides
    @Singleton
    fun provideReminderNotifier(notifications: ReminderNotifications): ReminderNotifier =
        notifications

    @Provides
    @Singleton
    fun provideReminderScheduler(
        @ApplicationContext context: Context,
        notifier: ReminderNotifier,
        clock: TimelineClock,
    ): ReminderScheduler = WorkManagerReminderScheduler(context, notifier, clock)

    @Provides
    @Singleton
    fun provideDeliverReminder(
        reminders: ReminderRepository,
        events: TimelineRepository,
        notifier: ReminderNotifier,
        clock: TimelineClock,
    ): DeliverReminder = DeliverReminder(reminders, events, notifier, clock)

    @Provides
    @Singleton
    fun provideSyncEventReminders(
        events: TimelineRepository,
        reminders: ReminderRepository,
        policies: ReminderPolicyRepository,
        scheduler: ReminderScheduler,
        clock: TimelineClock,
    ): SyncEventReminders = SyncEventReminders(events, reminders, policies, scheduler, clock)

    @Provides
    @Singleton
    fun provideReconcileReminders(
        reminders: ReminderRepository,
        scheduler: ReminderScheduler,
        clock: TimelineClock,
    ): ReconcileReminders = ReconcileReminders(reminders, scheduler, clock)
}
