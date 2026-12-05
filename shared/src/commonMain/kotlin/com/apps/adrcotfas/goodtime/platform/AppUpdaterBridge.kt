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

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

sealed interface FoxioUpdateState {
    data object Idle : FoxioUpdateState

    data object Checking : FoxioUpdateState

    data class UpToDate(val currentVersion: String) : FoxioUpdateState

    data class UpdateAvailable(
        val latestVersion: String,
        val notes: String,
        val sizeBytes: Long,
        val downloadUrl: String,
        val expectedSha256: String?,
    ) : FoxioUpdateState

    data class Downloading(val progress: Float) : FoxioUpdateState

    data class ReadyToInstall(
        val apkPath: String,
        val version: String,
        val shaVerified: Boolean = true,
    ) : FoxioUpdateState

    data class Failed(val message: String) : FoxioUpdateState
}

interface AppUpdaterBridge {
    val state: StateFlow<FoxioUpdateState>

    fun checkForUpdates()

    fun downloadAndVerify()

    fun installVerifiedApk()

    fun dismiss()
}

object NoOpAppUpdaterBridge : AppUpdaterBridge {
    override val state: StateFlow<FoxioUpdateState> = MutableStateFlow(FoxioUpdateState.Idle)

    override fun checkForUpdates() = Unit

    override fun downloadAndVerify() = Unit

    override fun installVerifiedApk() = Unit

    override fun dismiss() = Unit
}
