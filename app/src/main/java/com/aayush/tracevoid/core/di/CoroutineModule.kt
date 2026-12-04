package com.aayush.tracevoid.core.di

import com.aayush.tracevoid.core.common.Dispatcher
import com.aayush.tracevoid.core.common.TraceVoidDispatchers
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import javax.inject.Singleton

/**
 * Provides named [CoroutineDispatcher] instances for background packet processing,
 * Room database writes, and CPU-bound domain/rule evaluation.
 */
@Module
@InstallIn(SingletonComponent::class)
object CoroutineModule {

    @Provides
    @Dispatcher(TraceVoidDispatchers.Default)
    fun providesDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

    @Provides
    @Dispatcher(TraceVoidDispatchers.IO)
    fun providesIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @OptIn(ExperimentalCoroutinesApi::class)
    @Provides
    @Singleton
    @Dispatcher(TraceVoidDispatchers.PacketLoop)
    fun providesPacketLoopDispatcher(): CoroutineDispatcher = Dispatchers.IO.limitedParallelism(1)
}
