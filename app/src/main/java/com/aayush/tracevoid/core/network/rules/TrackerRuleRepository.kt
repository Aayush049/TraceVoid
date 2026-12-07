package com.aayush.tracevoid.core.network.rules

import android.content.Context
import android.util.Log
import com.aayush.tracevoid.core.common.Dispatcher
import com.aayush.tracevoid.core.common.TraceVoidDispatchers
import com.aayush.tracevoid.core.database.TrackerRuleSeedParser
import com.aayush.tracevoid.core.database.dao.TrackerRuleDao
import com.aayush.tracevoid.core.database.entity.TrackerRuleEntity
import com.aayush.tracevoid.core.database.preferences.UserPreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates seeding of bundled tracker rules into Room 3 and loading them into the
 * in-memory [DomainTrie] for O(k) packet-loop lookup.
 */
@Singleton
class TrackerRuleRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val trackerRuleDao: TrackerRuleDao,
    private val domainTrie: DomainTrie,
    private val seedParser: TrackerRuleSeedParser,
    private val userPreferencesRepository: UserPreferencesRepository,
    @param:Dispatcher(TraceVoidDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) {
    private val loadMutex = Mutex()
    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    /**
     * Ensures Room has been seeded with bundled rules and [domainTrie] is populated in memory.
     * Safe to invoke concurrently; subsequent calls after readiness return immediately.
     */
    suspend fun ensureRulesLoaded(): Int = withContext(ioDispatcher) {
        if (_isReady.value && domainTrie.size > 0) {
            return@withContext domainTrie.size
        }

        loadMutex.withLock {
            if (_isReady.value && domainTrie.size > 0) {
                return@withLock domainTrie.size
            }

            var storedRules = trackerRuleDao.getAllRules()
            if (storedRules.isEmpty()) {
                val seededMap = readAssetRules()
                if (seededMap.isNotEmpty()) {
                    val entities = seededMap.entries.map { (domain, category) ->
                        TrackerRuleEntity(domain = domain, category = category)
                    }
                    trackerRuleDao.insertAll(entities)
                    storedRules = entities
                }
            }

            if (storedRules.isNotEmpty()) {
                domainTrie.replaceAll(
                    storedRules.asSequence().map { it.domain to it.category },
                )
            }

            readAssetVersion()?.let { version ->
                userPreferencesRepository.setRulesVersion(version)
            }

            _isReady.value = true
            domainTrie.size
        }
    }

    private fun readAssetRules(): Map<String, String> {
        return runCatching {
            context.assets.open(TrackerRuleSeedParser.RULES_ASSET_PATH).use { stream ->
                seedParser.parseDomainRules(stream)
            }
        }.onFailure { error ->
            Log.e(TAG, "Unable to read bundled tracker rules asset", error)
        }.getOrDefault(emptyMap())
    }

    private fun readAssetVersion(): String? {
        return runCatching {
            context.assets.open(TrackerRuleSeedParser.VERSION_ASSET_PATH).use { stream ->
                seedParser.parseVersion(stream)
            }
        }.getOrNull()
    }

    companion object {
        private const val TAG = "TrackerRuleRepository"
    }
}
