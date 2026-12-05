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

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "foxioTokenWallet")
data class TokenWalletEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    @ColumnInfo(defaultValue = "0")
    val balance: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val remainderFocusSec: Long = 0L,
    @ColumnInfo(defaultValue = "0")
    val unlockStartedElapsedMs: Long = 0L,
    @ColumnInfo(defaultValue = "300000")
    val unlockDurationMs: Long = 300_000L,
) {
    companion object {
        const val SINGLETON_ID = 0
    }
}

@Entity(
    tableName = "foxioDailyAppUsage",
    primaryKeys = ["dateIso", "packageName"],
)
data class DailyAppUsageEntity(
    val dateIso: String,
    val packageName: String,
    val appName: String,
    @ColumnInfo(defaultValue = "0")
    val wastedMinutes: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val blockedCount: Int = 0,
)

@Entity(
    tableName = "foxioShieldEvent",
    indices = [Index(value = ["timestampMs"])],
)
data class ShieldEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMs: Long,
    val packageName: String,
    val appName: String,
    val eventType: String,
    @ColumnInfo(defaultValue = "''")
    val detail: String = "",
)

@Entity(tableName = "foxioStudyChannel")
data class StudyChannelEntity(
    @PrimaryKey val channelKey: String,
    val displayName: String,
    val addedAtMs: Long,
)
