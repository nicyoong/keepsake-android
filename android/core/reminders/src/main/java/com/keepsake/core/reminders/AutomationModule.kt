package com.keepsake.core.reminders

import com.keepsake.domain.automation.AutomationEngine
import com.keepsake.domain.automation.AutomationFactProvider
import com.keepsake.domain.automation.AutomationManager
import com.keepsake.domain.automation.AutomationStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.ZoneId
import javax.inject.Singleton

/** Wires the local automation engine, manager and background scheduler. */
@Module
@InstallIn(SingletonComponent::class)
object AutomationModule {
    @Provides
    @Singleton
    fun provideAutomationEngine(
        store: AutomationStore,
        facts: AutomationFactProvider,
    ): AutomationEngine = AutomationEngine(store, facts, zone = { ZoneId.systemDefault() })

    @Provides
    @Singleton
    fun provideAutomationManager(store: AutomationStore): AutomationManager = AutomationManager(store)
}
