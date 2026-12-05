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
package com.apps.adrcotfas.goodtime.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apps.adrcotfas.goodtime.platform.FoxioUpdateState

@Composable
fun FoxioUpdateDialog(
    state: FoxioUpdateState,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (state == FoxioUpdateState.Idle) return
    val palette = LocalFoxioPalette.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceElevated,
        titleContentColor = palette.foreground,
        textContentColor = palette.foreground,
        title = {
            val title =
                when (state) {
                    FoxioUpdateState.Checking -> "Checking for Updates"
                    is FoxioUpdateState.UpToDate -> "Foxio is Up to Date"
                    is FoxioUpdateState.UpdateAvailable -> "Foxio ${state.latestVersion} Available"
                    is FoxioUpdateState.Downloading -> "Downloading Update"
                    is FoxioUpdateState.ReadyToInstall -> "Ready to Install"
                    is FoxioUpdateState.Failed -> "Update Check Failed"
                    FoxioUpdateState.Idle -> ""
                }
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (state) {
                    FoxioUpdateState.Checking -> {
                        Text("Fetching latest release from GitHub…", fontSize = 13.5.sp, color = palette.muted)
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    is FoxioUpdateState.UpToDate -> {
                        Text(
                            "You are running the latest version (${state.currentVersion}).",
                            fontSize = 13.5.sp,
                            color = palette.muted,
                        )
                    }

                    is FoxioUpdateState.UpdateAvailable -> {
                        val sizeMb = (state.sizeBytes / (1024f * 1024f))
                        val sizeStr = ((sizeMb * 10).toInt() / 10f).toString()
                        Text("Size: ~$sizeStr MB", fontSize = 12.sp, color = palette.muted)
                        if (state.notes.isNotBlank()) {
                            Text(state.notes.take(400), fontSize = 13.sp, color = palette.foreground)
                        }
                    }

                    is FoxioUpdateState.Downloading -> {
                        val pct = (state.progress * 100).toInt().coerceIn(0, 100)
                        Text("Downloading & verifying APK ($pct%)…", fontSize = 13.5.sp, color = palette.muted)
                        LinearProgressIndicator(
                            progress = { state.progress.coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    is FoxioUpdateState.ReadyToInstall -> {
                        val msg =
                            if (state.shaVerified) {
                                "SHA-256 checksum & package signature verified for ${state.version}."
                            } else {
                                "Package ID & signing certificate verified for ${state.version}."
                            }
                        Text(
                            msg,
                            fontSize = 13.5.sp,
                            color = palette.muted,
                        )
                    }

                    is FoxioUpdateState.Failed -> {
                        Text(state.message, fontSize = 13.5.sp, color = palette.accentWasted)
                    }

                    FoxioUpdateState.Idle -> Unit
                }
            }
        },
        confirmButton = {
            when (state) {
                is FoxioUpdateState.UpdateAvailable ->
                    TextButton(onClick = onDownload) { Text("Download") }

                is FoxioUpdateState.ReadyToInstall ->
                    TextButton(onClick = onInstall) { Text("Install APK") }

                else ->
                    TextButton(onClick = onDismiss) { Text("Close") }
            }
        },
        dismissButton = {
            if (state is FoxioUpdateState.UpdateAvailable || state is FoxioUpdateState.ReadyToInstall) {
                TextButton(onClick = onDismiss) { Text("Later") }
            }
        },
    )
}
