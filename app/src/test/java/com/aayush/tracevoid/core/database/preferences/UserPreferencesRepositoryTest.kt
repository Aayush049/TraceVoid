package com.aayush.tracevoid.core.database.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import app.cash.turbine.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.IOException

class UserPreferencesRepositoryTest {

    private class InMemoryPreferencesDataStore : DataStore<Preferences> {
        private val mutex = Mutex()
        private val state = MutableStateFlow(emptyPreferences())
        override val data: Flow<Preferences> = state

        override suspend fun updateData(
            transform: suspend (t: Preferences) -> Preferences,
        ): Preferences = mutex.withLock {
            val updated = transform(state.value)
            state.value = updated
            updated
        }
    }

    @Test
    fun `UserPreferencesRepository - defaults and updates - emit reactively via DataStore`() = runTest {
        val repository = UserPreferencesRepository(InMemoryPreferencesDataStore())

        repository.preferences.test {
            val initial = awaitItem()
            assertFalse(initial.autoStartVpn)
            assertTrue(initial.isDarkTheme)
            assertTrue(initial.blockedWarnCategories.isEmpty())
            assertNull(initial.rulesVersion)

            repository.setAutoStartVpn(true)
            assertTrue(awaitItem().autoStartVpn)

            repository.setDarkTheme(false)
            assertFalse(awaitItem().isDarkTheme)

            repository.setWarnCategoryBlocked("Social - Share", true)
            assertEquals(setOf("Social - Share"), awaitItem().blockedWarnCategories)

            repository.setWarnCategoryBlocked("Social - Share", false)
            assertTrue(awaitItem().blockedWarnCategories.isEmpty())

            repository.setBlockedWarnCategories(setOf("Embedded Content", "Support Chat Widget"))
            assertEquals(
                setOf("Embedded Content", "Support Chat Widget"),
                awaitItem().blockedWarnCategories,
            )

            repository.setRulesVersion("duckduckgo-tracker-radar@test")
            assertEquals("duckduckgo-tracker-radar@test", awaitItem().rulesVersion)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `UserPreferencesRepository - IOException from DataStore - recovers with default preferences`() = runTest {
        val failingDataStore = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw IOException("disk read error") }
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
                return emptyPreferences()
            }
        }
        val repository = UserPreferencesRepository(failingDataStore)

        repository.preferences.test {
            val recovered = awaitItem()
            assertFalse(recovered.autoStartVpn)
            assertTrue(recovered.isDarkTheme)
            assertTrue(recovered.blockedWarnCategories.isEmpty())
            awaitComplete()
        }
    }
}
