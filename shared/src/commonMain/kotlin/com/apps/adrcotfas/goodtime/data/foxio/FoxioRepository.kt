/**
 *     Goodtime Productivity
 *     Copyright (C) Adrian Cotfas
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.apps.adrcotfas.goodtime.data.foxio

import com.apps.adrcotfas.goodtime.bl.TimeProvider
import com.apps.adrcotfas.goodtime.data.local.DatabaseHolder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface FoxioRepository {
    fun observeWallet(): Flow<TokenWalletEntity>

    suspend fun getWallet(): TokenWalletEntity

    suspend fun recordFocusSeconds(
        addedFocusSec: Long,
        minutesPerToken: Int,
    ): TokenWalletEntity

    suspend fun spendToken(unlockMinutesPerToken: Int): FocusTokenCalculator.TokenSpendResult

    suspend fun currentUnlockRemainingMs(): Long

    suspend fun clearExpiredUnlock()

    suspend fun upsertDailyUsage(usage: DailyAppUsageEntity)

    suspend fun incrementBlockedAttempt(
        dateIso: String,
        packageName: String,
        appName: String,
    )

    fun observeUsageSince(fromDateIso: String): Flow<List<DailyAppUsageEntity>>

    suspend fun logShieldEvent(
        packageName: String,
        appName: String,
        eventType: String,
        detail: String = "",
    )

    fun observeShieldEventsSince(sinceMs: Long): Flow<List<ShieldEventEntity>>

    fun observeStudyChannels(): Flow<List<StudyChannelEntity>>

    suspend fun approveStudyChannel(displayName: String)

    suspend fun removeStudyChannel(channelKey: String)

    suspend fun isStudyChannelApproved(rawChannel: String): Boolean
}

class FoxioRepositoryImpl(
    private val databaseHolder: DatabaseHolder,
    private val timeProvider: TimeProvider,
) : FoxioRepository by FoxioRepositoryFromDao(
    daoProvider = { databaseHolder.current.foxioDao() },
    timeProvider = timeProvider,
)

open class FoxioRepositoryFromDao(
    private val daoProvider: () -> FoxioDao,
    private val timeProvider: TimeProvider,
) : FoxioRepository {
    private val dao: FoxioDao
        get() = daoProvider()
    private val walletMutex = Mutex()

    override fun observeWallet(): Flow<TokenWalletEntity> = dao.observeWallet().map { it ?: TokenWalletEntity() }

    override suspend fun getWallet(): TokenWalletEntity = dao.getWallet() ?: TokenWalletEntity()

    override suspend fun recordFocusSeconds(
        addedFocusSec: Long,
        minutesPerToken: Int,
    ): TokenWalletEntity = walletMutex.withLock {
        val current = getWallet()
        val thresholdSec = minutesPerToken.coerceIn(10, 240) * 60L
        val next =
            FocusTokenCalculator.accumulateFocusSeconds(
                balance = current.balance,
                remainderSec = current.remainderFocusSec,
                addedFocusSec = addedFocusSec,
                earnThresholdSec = thresholdSec,
            )
        val updated =
            current.copy(
                balance = next.balance,
                remainderFocusSec = next.remainderSec,
            )
        dao.upsertWallet(updated)
        updated
    }

    override suspend fun spendToken(unlockMinutesPerToken: Int): FocusTokenCalculator.TokenSpendResult = walletMutex.withLock {
        val current = getWallet()
        val passMs = unlockMinutesPerToken.coerceIn(1, 30) * 60_000L
        val result =
            FocusTokenCalculator.spendToken(
                balance = current.balance,
                nowElapsedMs = timeProvider.elapsedRealtime(),
                passDurationMs = passMs,
            )
        if (result.granted) {
            dao.upsertWallet(
                current.copy(
                    balance = result.newBalance,
                    unlockStartedElapsedMs = result.unlockStartedElapsedMs,
                    unlockDurationMs = result.unlockDurationMs,
                ),
            )
        }
        result
    }

    override suspend fun currentUnlockRemainingMs(): Long = walletMutex.withLock {
        val wallet = getWallet()
        FocusTokenCalculator.unlockRemainingMs(
            unlockStartedElapsedMs = wallet.unlockStartedElapsedMs,
            nowElapsedMs = timeProvider.elapsedRealtime(),
            passDurationMs = wallet.unlockDurationMs,
        )
    }

    override suspend fun clearExpiredUnlock() = walletMutex.withLock {
        val wallet = getWallet()
        if (wallet.unlockStartedElapsedMs == 0L) return@withLock
        val remaining =
            FocusTokenCalculator.unlockRemainingMs(
                unlockStartedElapsedMs = wallet.unlockStartedElapsedMs,
                nowElapsedMs = timeProvider.elapsedRealtime(),
                passDurationMs = wallet.unlockDurationMs,
            )
        if (remaining == 0L) {
            dao.upsertWallet(wallet.copy(unlockStartedElapsedMs = 0L))
        }
    }

    override suspend fun upsertDailyUsage(usage: DailyAppUsageEntity) {
        dao.upsertDailyUsage(usage)
    }

    override suspend fun incrementBlockedAttempt(
        dateIso: String,
        packageName: String,
        appName: String,
    ) {
        val updated = dao.incrementBlockedCount(dateIso, packageName)
        if (updated == 0) {
            dao.upsertDailyUsage(
                DailyAppUsageEntity(
                    dateIso = dateIso,
                    packageName = packageName,
                    appName = appName,
                    wastedMinutes = 0,
                    blockedCount = 1,
                ),
            )
        }
    }

    override fun observeUsageSince(fromDateIso: String): Flow<List<DailyAppUsageEntity>> = dao.observeUsageSince(fromDateIso)

    override suspend fun logShieldEvent(
        packageName: String,
        appName: String,
        eventType: String,
        detail: String,
    ) {
        dao.insertShieldEvent(
            ShieldEventEntity(
                timestampMs = timeProvider.now(),
                packageName = packageName,
                appName = appName,
                eventType = eventType,
                detail = detail,
            ),
        )
    }

    override fun observeShieldEventsSince(sinceMs: Long): Flow<List<ShieldEventEntity>> = dao.observeShieldEventsSince(sinceMs)

    override fun observeStudyChannels(): Flow<List<StudyChannelEntity>> = dao.observeStudyChannels()

    override suspend fun approveStudyChannel(displayName: String) {
        val normalized = normalizeChannelKey(displayName)
        if (normalized.isEmpty()) return
        dao.upsertStudyChannel(
            StudyChannelEntity(
                channelKey = normalized,
                displayName = displayName.trim(),
                addedAtMs = timeProvider.now(),
            ),
        )
    }

    override suspend fun removeStudyChannel(channelKey: String) {
        dao.removeStudyChannel(channelKey)
    }

    override suspend fun isStudyChannelApproved(rawChannel: String): Boolean {
        val normalized = normalizeChannelKey(rawChannel)
        if (normalized.isEmpty()) return false
        return dao.isStudyChannelApproved(normalized)
    }

    companion object {
        fun normalizeChannelKey(raw: String): String = raw.trim().lowercase().replace(Regex("\\s+"), " ")
    }
}
