package com.aayush.tracevoid.core.database

import android.util.Log
import com.aayush.tracevoid.core.common.Dispatcher
import com.aayush.tracevoid.core.common.TraceVoidDispatchers
import com.aayush.tracevoid.core.database.dao.ConnectionLogDao
import com.aayush.tracevoid.core.database.entity.ConnectionLogEntity
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Buffers captured [ConnectionLogEntity] records through a bounded coroutine [Channel] and flushes
 * them to [ConnectionLogDao] in batches to protect the TUN packet loop and device battery.
 */
@Singleton
class ConnectionLogBatcher @Inject constructor(
    private val connectionLogDao: ConnectionLogDao,
    @param:Dispatcher(TraceVoidDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) {
    private val channel = Channel<ConnectionLogEntity>(
        capacity = CHANNEL_CAPACITY,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    private val flushMutex = Mutex()
    private var scope: CoroutineScope? = null
    private var workerJob: Job? = null

    /**
     * Starts the background batch consumer loop if not already active.
     */
    @Synchronized
    fun start() {
        if (workerJob?.isActive == true) return
        val newScope = CoroutineScope(SupervisorJob() + ioDispatcher)
        scope = newScope
        workerJob = newScope.launch {
            runBatchLoop()
        }
    }

    /**
     * Enqueues a [ConnectionLogEntity] without blocking the caller.
     * Drops the oldest buffered item if the channel is saturated under traffic spikes.
     */
    fun enqueue(entry: ConnectionLogEntity): Boolean {
        return channel.trySend(entry).isSuccess
    }

    /**
     * Drains all currently buffered entries immediately and persists them as a batch.
     */
    suspend fun flushNow() {
        val drained = drainAvailable(MAX_CHANNEL_DRAIN)
        if (drained.isNotEmpty()) {
            persistBatch(drained)
        }
    }

    /**
     * Flushes any pending entries and cancels the background consumer loop.
     */
    suspend fun stopAndFlush() {
        val jobToCancel: Job?
        val scopeToCancel: CoroutineScope?
        synchronized(this) {
            jobToCancel = workerJob
            scopeToCancel = scope
            workerJob = null
            scope = null
        }
        jobToCancel?.cancel()
        flushNow()
        scopeToCancel?.cancel()
    }

    private suspend fun runBatchLoop() {
        val buffer = ArrayList<ConnectionLogEntity>(MAX_BATCH_SIZE)
        while (scope?.isActive == true) {
            val first = channel.receiveCatching().getOrNull() ?: break
            buffer.add(first)

            val deadlineNanos = System.nanoTime() + FLUSH_INTERVAL_MS * 1_000_000L
            while (buffer.size < MAX_BATCH_SIZE) {
                val nextImmediate = channel.tryReceive().getOrNull()
                if (nextImmediate != null) {
                    buffer.add(nextImmediate)
                    continue
                }
                val remainingMs = (deadlineNanos - System.nanoTime()) / 1_000_000L
                if (remainingMs <= 0L) break
                delay(minOf(remainingMs, POLL_STEP_MS))
            }

            if (buffer.isNotEmpty()) {
                val batch = buffer.toList()
                buffer.clear()
                persistBatch(batch)
            }
        }
    }

    private fun drainAvailable(limit: Int): List<ConnectionLogEntity> {
        val batch = ArrayList<ConnectionLogEntity>()
        while (batch.size < limit) {
            val item = channel.tryReceive().getOrNull() ?: break
            batch.add(item)
        }
        return batch
    }

    private suspend fun persistBatch(batch: List<ConnectionLogEntity>) {
        flushMutex.withLock {
            runCatching {
                connectionLogDao.insertAll(batch)
            }.onFailure { error ->
                Log.e(TAG, "Failed to persist batch of ${batch.size} connection logs", error)
            }
        }
    }

    companion object {
        private const val TAG = "ConnectionLogBatcher"
        const val CHANNEL_CAPACITY = 512
        const val MAX_BATCH_SIZE = 32
        const val FLUSH_INTERVAL_MS = 1_000L
        private const val POLL_STEP_MS = 50L
        private const val MAX_CHANNEL_DRAIN = 1_024
    }
}
