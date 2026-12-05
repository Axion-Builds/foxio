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

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FoxioDao {
    @Query("SELECT * FROM foxioTokenWallet WHERE id = 0 LIMIT 1")
    fun observeWallet(): Flow<TokenWalletEntity?>

    @Query("SELECT * FROM foxioTokenWallet WHERE id = 0 LIMIT 1")
    suspend fun getWallet(): TokenWalletEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWallet(wallet: TokenWalletEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyUsage(usage: DailyAppUsageEntity)

    @Query("SELECT * FROM foxioDailyAppUsage WHERE dateIso = :dateIso ORDER BY wastedMinutes DESC")
    suspend fun selectUsageForDate(dateIso: String): List<DailyAppUsageEntity>

    @Query("SELECT * FROM foxioDailyAppUsage WHERE dateIso >= :fromDateIso ORDER BY dateIso DESC, wastedMinutes DESC")
    fun observeUsageSince(fromDateIso: String): Flow<List<DailyAppUsageEntity>>

    @Query(
        """
        UPDATE foxioDailyAppUsage
        SET blockedCount = blockedCount + 1
        WHERE dateIso = :dateIso AND packageName = :packageName
        """,
    )
    suspend fun incrementBlockedCount(dateIso: String, packageName: String): Int

    @Insert
    suspend fun insertShieldEvent(event: ShieldEventEntity)

    @Query("SELECT * FROM foxioShieldEvent ORDER BY timestampMs DESC LIMIT :limit")
    fun selectRecentShieldEvents(limit: Int): Flow<List<ShieldEventEntity>>

    @Query("SELECT * FROM foxioShieldEvent WHERE timestampMs >= :sinceMs ORDER BY timestampMs DESC")
    fun observeShieldEventsSince(sinceMs: Long): Flow<List<ShieldEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyChannel(channel: StudyChannelEntity)

    @Query("SELECT * FROM foxioStudyChannel ORDER BY addedAtMs DESC")
    fun observeStudyChannels(): Flow<List<StudyChannelEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM foxioStudyChannel WHERE channelKey = :channelKey)")
    suspend fun isStudyChannelApproved(channelKey: String): Boolean

    @Query("DELETE FROM foxioStudyChannel WHERE channelKey = :channelKey")
    suspend fun removeStudyChannel(channelKey: String)
}
