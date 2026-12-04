package com.aayush.tracevoid.core.common

import javax.inject.Qualifier
import kotlin.annotation.AnnotationRetention.RUNTIME

/**
 * Qualifier annotation for injecting specific [TraceVoidDispatchers] into Hilt-managed classes.
 */
@Qualifier
@Retention(RUNTIME)
annotation class Dispatcher(val traceVoidDispatcher: TraceVoidDispatchers)

/**
 * Named coroutine dispatchers used across TraceVoid's network, database, and compute layers.
 */
enum class TraceVoidDispatchers {
    Default,
    IO,
    PacketLoop,
}
