package com.aayush.tracevoid.domain.usecase

import com.aayush.tracevoid.domain.repository.TelemetryRepository
import javax.inject.Inject

/**
 * Clears locally persisted network telemetry logs.
 */
class ClearLogsUseCase @Inject constructor(
    private val telemetryRepository: TelemetryRepository,
) {
    suspend operator fun invoke() {
        telemetryRepository.clearLogs()
    }
}
