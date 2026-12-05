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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FoxioRepositoryTest {
    private class FakeTimeProvider : TimeProvider {
        var currentNowMs = 1_764_920_000_000L
        var currentElapsedMs = 10_000L

        override fun now(): Long = currentNowMs

        override fun elapsedRealtime(): Long = currentElapsedMs
    }

    private class FakeFoxioDao : FoxioDao {
        private val wallet = MutableStateFlow<TokenWalletEntity?>(null)
        private val usages = MutableStateFlow<List<DailyAppUsageEntity>>(emptyList())
        private val events = MutableStateFlow<List<ShieldEventEntity>>(emptyList())
        private val channels = MutableStateFlow<List<StudyChannelEntity>>(emptyList())
        private var nextEventId = 1L

        override fun observeWallet(): Flow<TokenWalletEntity?> = wallet

        override suspend fun getWallet(): TokenWalletEntity? = wallet.value

        override suspend fun upsertWallet(wallet: TokenWalletEntity) {
            this.wallet.value = wallet
        }

        override suspend fun upsertDailyUsage(usage: DailyAppUsageEntity) {
            val remaining = usages.value.filterNot { it.dateIso == usage.dateIso && it.packageName == usage.packageName }
            usages.value = remaining + usage
        }

        override suspend fun selectUsageForDate(dateIso: String): List<DailyAppUsageEntity> = usages.value.filter { it.dateIso == dateIso }.sortedByDescending { it.wastedMinutes }

        override fun observeUsageSince(fromDateIso: String): Flow<List<DailyAppUsageEntity>> = usages.map { list -> list.filter { it.dateIso >= fromDateIso } }

        override suspend fun incrementBlockedCount(dateIso: String, packageName: String): Int {
            val idx = usages.value.indexOfFirst { it.dateIso == dateIso && it.packageName == packageName }
            if (idx < 0) return 0
            val mutable = usages.value.toMutableList()
            mutable[idx] = mutable[idx].copy(blockedCount = mutable[idx].blockedCount + 1)
            usages.value = mutable
            return 1
        }

        override suspend fun insertShieldEvent(event: ShieldEventEntity) {
            events.value = listOf(event.copy(id = nextEventId++)) + events.value
        }

        override fun selectRecentShieldEvents(limit: Int): Flow<List<ShieldEventEntity>> = events.map { it.take(limit) }

        override fun observeShieldEventsSince(sinceMs: Long): Flow<List<ShieldEventEntity>> = events.map { list -> list.filter { it.timestampMs >= sinceMs } }

        override suspend fun upsertStudyChannel(channel: StudyChannelEntity) {
            channels.value = channels.value.filterNot { it.channelKey == channel.channelKey } + channel
        }

        override fun observeStudyChannels(): Flow<List<StudyChannelEntity>> = channels

        override suspend fun isStudyChannelApproved(channelKey: String): Boolean = channels.value.any { it.channelKey == channelKey }

        override suspend fun removeStudyChannel(channelKey: String) {
            channels.value = channels.value.filterNot { it.channelKey == channelKey }
        }
    }

    @Test
    fun `wallet earns tokens, spends monotonically, and clears expired unlock`() = runTest {
        val fakeDao = FakeFoxioDao()
        val time = FakeTimeProvider()
        val repo =
            object {
                fun createRepo(): FoxioRepository = FoxioRepositoryFromDao(
                    daoProvider = { fakeDao },
                    timeProvider = time,
                )
            }.createRepo()

        val after30m = repo.recordFocusSeconds(addedFocusSec = 1800L, minutesPerToken = 60)
        assertEquals(0, after30m.balance)
        assertEquals(1800L, after30m.remainderFocusSec)

        val after60m = repo.recordFocusSeconds(addedFocusSec = 1800L, minutesPerToken = 60)
        assertEquals(1, after60m.balance)
        assertEquals(0L, after60m.remainderFocusSec)

        val spend = repo.spendToken(unlockMinutesPerToken = 5)
        assertTrue(spend.granted)
        assertEquals(0, spend.newBalance)

        // Wall-clock jumps +1 day forward -> monotonic elapsedRealtime still has full 5 minutes!
        time.currentNowMs += 86_400_000L
        assertEquals(300_000L, repo.currentUnlockRemainingMs())

        // Advance monotonic uptime by 5 minutes -> expires cleanly
        time.currentElapsedMs += 300_000L
        assertEquals(0L, repo.currentUnlockRemainingMs())
        repo.clearExpiredUnlock()
        assertEquals(0L, repo.getWallet().unlockStartedElapsedMs)
    }

    @Test
    fun `study channels normalize whitespace and casing`() = runTest {
        val fakeDao = FakeFoxioDao()
        val time = FakeTimeProvider()
        val repo = FoxioRepositoryFromDao(daoProvider = { fakeDao }, timeProvider = time)

        repo.approveStudyChannel("  Physics   Wallah ")
        assertTrue(repo.isStudyChannelApproved("physics wallah"))
        assertFalse(repo.isStudyChannelApproved("MrBeast"))

        repo.incrementBlockedAttempt("2026-12-05", "com.instagram.android", "Instagram")
        repo.incrementBlockedAttempt("2026-12-05", "com.instagram.android", "Instagram")
        assertEquals(2, repo.observeUsageSince("2026-12-01").first().first().blockedCount)
    }

    @Test
    fun `concurrent spendToken calls with 1 token balance grant only one unlock pass`() = runTest {
        val fakeDao =
            object : FoxioDao by FakeFoxioDao() {
                private var walletState: TokenWalletEntity? = null

                override suspend fun getWallet(): TokenWalletEntity? {
                    delay(10)
                    return walletState
                }

                override suspend fun upsertWallet(wallet: TokenWalletEntity) {
                    walletState = wallet
                }
            }
        val time = FakeTimeProvider()
        val repo = FoxioRepositoryFromDao(daoProvider = { fakeDao }, timeProvider = time)
        repo.recordFocusSeconds(addedFocusSec = 3_600L, minutesPerToken = 60)

        val results =
            (1..2).map {
                async(Dispatchers.Default) {
                    repo.spendToken(unlockMinutesPerToken = 5)
                }
            }.awaitAll()

        assertEquals(1, results.count { it.granted })
        assertEquals(0, repo.getWallet().balance)
    }
}
