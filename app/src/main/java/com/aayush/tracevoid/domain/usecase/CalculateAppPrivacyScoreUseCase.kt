package com.aayush.tracevoid.domain.usecase

import com.aayush.tracevoid.domain.model.AppPrivacyProfile
import com.aayush.tracevoid.domain.model.AppTrafficSummary
import com.aayush.tracevoid.domain.model.PrivacyGrade
import com.aayush.tracevoid.domain.repository.TelemetryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Computes per-application privacy scores (0–100) and letter grades (`A`–`F`)
 * from aggregated local connection logs, ranking riskier apps first.
 */
class CalculateAppPrivacyScoreUseCase @Inject constructor(
    private val telemetryRepository: TelemetryRepository,
) {
    operator fun invoke(): Flow<List<AppPrivacyProfile>> {
        return telemetryRepository.observeAppTrafficSummaries().map { summaries ->
            summaries
                .map(::score)
                .sortedWith(
                    compareByDescending<AppPrivacyProfile> { it.blockedConnections }
                        .thenBy { it.privacyScore }
                        .thenByDescending { it.totalConnections },
                )
        }
    }

    fun score(summary: AppTrafficSummary): AppPrivacyProfile {
        val total = summary.totalConnections.coerceAtLeast(0)
        val blocked = summary.blockedConnections.coerceIn(0, total)

        val numericScore = if (total == 0 || blocked == 0) {
            MAX_SCORE
        } else {
            val trackerRatio = blocked.toFloat() / total.toFloat()
            val ratioPenalty = trackerRatio * RATIO_WEIGHT
            val volumePenalty = min(blocked * VOLUME_STEP, MAX_VOLUME_PENALTY).toFloat()
            (MAX_SCORE - ratioPenalty - volumePenalty).roundToInt().coerceIn(0, MAX_SCORE)
        }

        return AppPrivacyProfile(
            packageName = summary.packageName,
            appName = summary.appName.ifBlank { summary.packageName },
            totalConnections = total,
            blockedConnections = blocked,
            privacyScore = numericScore,
            privacyGrade = gradeForScore(numericScore),
            lastSeenTimestampMs = summary.lastSeenTimestampMs,
        )
    }

    companion object {
        private const val MAX_SCORE = 100
        private const val RATIO_WEIGHT = 70f
        private const val VOLUME_STEP = 3
        private const val MAX_VOLUME_PENALTY = 30

        fun gradeForScore(score: Int): PrivacyGrade {
            return when {
                score >= 90 -> PrivacyGrade.A
                score >= 75 -> PrivacyGrade.B
                score >= 60 -> PrivacyGrade.C
                score >= 40 -> PrivacyGrade.D
                else -> PrivacyGrade.F
            }
        }
    }
}
