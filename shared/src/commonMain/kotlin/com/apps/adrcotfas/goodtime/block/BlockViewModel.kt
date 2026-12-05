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
package com.apps.adrcotfas.goodtime.block

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apps.adrcotfas.goodtime.bl.TimeProvider
import com.apps.adrcotfas.goodtime.data.foxio.FocusTokenCalculator
import com.apps.adrcotfas.goodtime.data.foxio.FoxioBlockerSettings
import com.apps.adrcotfas.goodtime.data.foxio.FoxioRepository
import com.apps.adrcotfas.goodtime.data.foxio.StudyChannelEntity
import com.apps.adrcotfas.goodtime.data.settings.SettingsRepository
import com.apps.adrcotfas.goodtime.platform.BlockerBridge
import com.apps.adrcotfas.goodtime.platform.BlockerPermissionStatus
import com.apps.adrcotfas.goodtime.platform.InstalledAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BlockUiState(
    val tokenBalance: Int = 0,
    val progressMinutes: Int = 0,
    val minutesPerToken: Int = 60,
    val unlockMinutesPerToken: Int = 5,
    val unlockRemainingMs: Long = 0L,
    val settings: FoxioBlockerSettings = FoxioBlockerSettings(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val studyChannels: List<StudyChannelEntity> = emptyList(),
    val permissions: BlockerPermissionStatus = BlockerPermissionStatus(),
)

class BlockViewModel(
    private val foxioRepository: FoxioRepository,
    private val settingsRepository: SettingsRepository,
    private val blockerBridge: BlockerBridge,
    private val timeProvider: TimeProvider,
) : ViewModel() {
    private val installedAppsFlow = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val permissionFlow = MutableStateFlow(BlockerPermissionStatus())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val tickerFlow =
        foxioRepository.observeWallet()
            .distinctUntilChanged { old, new -> old.unlockStartedElapsedMs == new.unlockStartedElapsedMs }
            .flatMapLatest { wallet ->
                if (wallet.unlockStartedElapsedMs == 0L) {
                    flowOf(Unit)
                } else {
                    flow {
                        while (true) {
                            emit(Unit)
                            delay(1_000L)
                        }
                    }
                }
            }

    val uiState: StateFlow<BlockUiState> =
        combine(
            foxioRepository.observeWallet(),
            settingsRepository.settings,
            foxioRepository.observeStudyChannels(),
            installedAppsFlow,
            permissionFlow,
            tickerFlow,
        ) { values ->
            val wallet = values[0] as com.apps.adrcotfas.goodtime.data.foxio.TokenWalletEntity
            val appSettings = values[1] as com.apps.adrcotfas.goodtime.data.settings.AppSettings

            @Suppress("UNCHECKED_CAST")
            val channels = values[2] as List<StudyChannelEntity>

            @Suppress("UNCHECKED_CAST")
            val apps = values[3] as List<InstalledAppInfo>
            val perms = values[4] as BlockerPermissionStatus
            val blocker = appSettings.foxioBlocker
            val remaining =
                FocusTokenCalculator.unlockRemainingMs(
                    unlockStartedElapsedMs = wallet.unlockStartedElapsedMs,
                    nowElapsedMs = timeProvider.elapsedRealtime(),
                    passDurationMs = wallet.unlockDurationMs,
                )
            if (wallet.unlockStartedElapsedMs != 0L && remaining == 0L) {
                foxioRepository.clearExpiredUnlock()
            }
            BlockUiState(
                tokenBalance = wallet.balance,
                progressMinutes = (wallet.remainderFocusSec / 60L).toInt(),
                minutesPerToken = blocker.minutesPerToken,
                unlockMinutesPerToken = blocker.unlockMinutesPerToken,
                unlockRemainingMs = remaining,
                settings = blocker,
                installedApps = apps,
                studyChannels = channels,
                permissions = perms,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BlockUiState())

    init {
        refreshAppsAndPermissions()
    }

    fun refreshAppsAndPermissions() {
        viewModelScope.launch {
            val perms = withContext(Dispatchers.IO) { blockerBridge.getPermissionStatus() }
            permissionFlow.value = perms
            installedAppsFlow.value = blockerBridge.getInstalledUserApps()
        }
    }

    fun spendToken() {
        viewModelScope.launch {
            val unlockMins = uiState.value.unlockMinutesPerToken
            foxioRepository.spendToken(unlockMins)
        }
    }

    fun updateBlockerSettings(transform: (FoxioBlockerSettings) -> FoxioBlockerSettings) {
        viewModelScope.launch {
            settingsRepository.update { app ->
                app.copy(foxioBlocker = transform(app.foxioBlocker).validated())
            }
            blockerBridge.syncMonitoringState()
        }
    }

    fun toggleDistractingPackage(packageName: String) {
        updateBlockerSettings { current ->
            val next =
                if (packageName in current.distractingPackages) {
                    current.distractingPackages - packageName
                } else {
                    current.distractingPackages + packageName
                }
            current.copy(distractingPackages = next)
        }
    }

    fun addStudyChannel(name: String) {
        viewModelScope.launch {
            foxioRepository.approveStudyChannel(name)
        }
    }

    fun removeStudyChannel(channelKey: String) {
        viewModelScope.launch {
            foxioRepository.removeStudyChannel(channelKey)
        }
    }

    fun openUsageAccessSettings() = blockerBridge.openUsageAccessSettings()

    fun openAccessibilitySettings() = blockerBridge.openAccessibilitySettings()

    fun openOverlaySettings() = blockerBridge.openOverlaySettings()

    fun openBatterySettings() = blockerBridge.openBatteryOptimizationSettings()

    fun openAppInfoSettings() = blockerBridge.openAppInfoSettings()
}
