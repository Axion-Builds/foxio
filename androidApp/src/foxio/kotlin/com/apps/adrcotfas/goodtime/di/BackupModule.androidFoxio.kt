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
package com.apps.adrcotfas.goodtime.di

import com.apps.adrcotfas.goodtime.DistributionScreens
import com.apps.adrcotfas.goodtime.backup.FoxioBackupScreen
import com.apps.adrcotfas.goodtime.billing.FoxioProScreen
import com.apps.adrcotfas.goodtime.billing.FoxioPurchaseManager
import com.apps.adrcotfas.goodtime.billing.PurchaseManager
import com.apps.adrcotfas.goodtime.platform.AppUpdaterBridge
import com.apps.adrcotfas.goodtime.platform.BlockerBridge
import com.foxio.focus.blocker.AndroidFoxioBlockerBridge
import com.foxio.focus.updater.AndroidFoxioUpdaterBridge
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module

val distributionModule: Module =
    module {
        includes(androidCommonBackupModule)

        single<PurchaseManager> {
            FoxioPurchaseManager(
                settingsRepository = get(),
                dataRepository = get(),
                ioScope = get(named(IO_SCOPE)),
                log = getWith("PurchaseManager"),
            )
        }

        single<BlockerBridge> {
            AndroidFoxioBlockerBridge(
                context = get(),
                timerManager = get(),
                settingsRepository = get(),
                foxioRepository = get(),
                localDataRepository = get(),
                ioScope = get(named(IO_SCOPE)),
            )
        }

        single<AppUpdaterBridge> {
            AndroidFoxioUpdaterBridge(
                context = get(),
                ioScope = get(named(IO_SCOPE)),
            )
        }

        single<DistributionScreens> {
            DistributionScreens(
                backupScreen = { onNavigateToPro, onNavigateBack, onNavigateToMainAndReset ->
                    FoxioBackupScreen(onNavigateToPro, onNavigateBack, onNavigateToMainAndReset)
                },
                proScreen = { onNavigateBack -> FoxioProScreen(onNavigateBack) },
            )
        }
    }
