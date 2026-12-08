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
package com.apps.adrcotfas.goodtime.platform

import androidx.compose.runtime.Immutable

@Immutable
data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
)

data class AppScreenTimeInfo(
    val packageName: String,
    val appName: String,
    val minutes: Int,
)

@Immutable
data class BlockerPermissionStatus(
    val usageAccessGranted: Boolean = false,
    val accessibilityEnabled: Boolean = false,
    val overlayGranted: Boolean = false,
    val ignoringBatteryOptimizations: Boolean = false,
)

interface BlockerBridge {
    fun getPermissionStatus(): BlockerPermissionStatus

    suspend fun getInstalledUserApps(): List<InstalledAppInfo>

    suspend fun syncTodayUsageStats()

    suspend fun getTodayScreenTime(): List<AppScreenTimeInfo> = emptyList()

    suspend fun getScreenTimeForRange(
        startMs: Long,
        endMs: Long,
    ): List<AppScreenTimeInfo> = emptyList()

    fun openUsageAccessSettings()

    fun openAccessibilitySettings()

    fun openOverlaySettings()

    fun openBatteryOptimizationSettings()

    fun openAppInfoSettings()

    fun setAppForeground(inForeground: Boolean)

    fun syncMonitoringState()
}

object NoOpBlockerBridge : BlockerBridge {
    override fun getPermissionStatus(): BlockerPermissionStatus = BlockerPermissionStatus()

    override suspend fun getInstalledUserApps(): List<InstalledAppInfo> = emptyList()

    override suspend fun syncTodayUsageStats() = Unit

    override fun openUsageAccessSettings() = Unit

    override fun openAccessibilitySettings() = Unit

    override fun openOverlaySettings() = Unit

    override fun openBatteryOptimizationSettings() = Unit

    override fun openAppInfoSettings() = Unit

    override fun setAppForeground(inForeground: Boolean) = Unit

    override fun syncMonitoringState() = Unit
}
