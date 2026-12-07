package com.aayush.tracevoid

import android.app.Application
import com.aayush.tracevoid.core.common.Dispatcher
import com.aayush.tracevoid.core.common.TraceVoidDispatchers
import com.aayush.tracevoid.core.network.rules.TrackerRuleRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Root [Application] entry point for TraceVoid, initializing Dagger Hilt's dependency graph
 * and pre-loading bundled tracker rules into memory.
 */
@HiltAndroidApp
class TraceVoidApp : Application() {

    @Inject
    lateinit var trackerRuleRepository: TrackerRuleRepository

    @Inject
    @Dispatcher(TraceVoidDispatchers.IO)
    lateinit var ioDispatcher: CoroutineDispatcher

    private val applicationScope by lazy { CoroutineScope(SupervisorJob() + ioDispatcher) }

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            trackerRuleRepository.ensureRulesLoaded()
        }
    }
}
