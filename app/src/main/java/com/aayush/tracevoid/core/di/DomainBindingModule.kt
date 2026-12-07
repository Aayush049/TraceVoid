package com.aayush.tracevoid.core.di

import com.aayush.tracevoid.core.database.RoomTelemetryRepository
import com.aayush.tracevoid.core.database.preferences.DataStorePreferencesGateway
import com.aayush.tracevoid.core.network.vpn.AndroidVpnController
import com.aayush.tracevoid.domain.repository.TelemetryRepository
import com.aayush.tracevoid.domain.repository.UserPreferencesGateway
import com.aayush.tracevoid.domain.repository.VpnController
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Binds `core/` concrete implementations to pure `domain/` repository and gateway interfaces.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class DomainBindingModule {

    @Binds
    abstract fun bindTelemetryRepository(impl: RoomTelemetryRepository): TelemetryRepository

    @Binds
    abstract fun bindVpnController(impl: AndroidVpnController): VpnController

    @Binds
    abstract fun bindUserPreferencesGateway(impl: DataStorePreferencesGateway): UserPreferencesGateway
}
