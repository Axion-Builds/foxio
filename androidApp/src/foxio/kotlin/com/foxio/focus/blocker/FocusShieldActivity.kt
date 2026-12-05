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
package com.foxio.focus.blocker

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.apps.adrcotfas.goodtime.MainActivity
import com.apps.adrcotfas.goodtime.data.foxio.FoxioRepository
import com.apps.adrcotfas.goodtime.data.settings.SettingsRepository
import com.apps.adrcotfas.goodtime.ui.FoxioHourglassMark
import com.apps.adrcotfas.goodtime.ui.FoxioTheme
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

private data class ShieldArgs(
    val blockedApp: String,
    val activeTag: String,
    val mode: String,
    val channelName: String,
    val videoTitle: String,
)

class FocusShieldActivity : ComponentActivity() {
    private val foxioRepository: FoxioRepository by inject()
    private val settingsRepository: SettingsRepository by inject()
    private var shieldArgs by mutableStateOf(ShieldArgs("Distraction", "Focus", "", "", ""))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        shieldArgs = parseIntent(intent)

        setContent {
            val appSettings by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = null)
            val wallet by foxioRepository.observeWallet().collectAsStateWithLifecycle(initialValue = null)
            val scope = rememberCoroutineScope()
            var isSpendingToken by remember { mutableStateOf(false) }

            val appearance = appSettings?.foxioAppearance ?: com.apps.adrcotfas.goodtime.data.foxio.FoxioAppearanceSettings()
            val unlockMins = appSettings?.foxioBlocker?.unlockMinutesPerToken ?: 5
            val tokens = wallet?.balance ?: 0
            val args = shieldArgs

            val returnToFocus = {
                startActivity(
                    Intent(this@FocusShieldActivity, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_NEW_TASK
                    },
                )
                finish()
            }

            BackHandler(enabled = true) {
                returnToFocus()
            }

            FoxioTheme(appearance = appearance) {
                ShieldScreenContent(
                    activeTag = args.activeTag,
                    blockedApp = args.blockedApp,
                    mode = args.mode,
                    channelName = args.channelName,
                    videoTitle = args.videoTitle,
                    tokenBalance = tokens,
                    unlockMinutes = unlockMins,
                    isSpendingToken = isSpendingToken,
                    onBackToFocus = returnToFocus,
                    onSpendToken = {
                        if (isSpendingToken) return@ShieldScreenContent
                        isSpendingToken = true
                        scope.launch {
                            try {
                                val result = foxioRepository.spendToken(unlockMins)
                                if (result.granted) finish()
                            } finally {
                                isSpendingToken = false
                            }
                        }
                    },
                    onApproveStudyChannel = {
                        scope.launch {
                            if (args.channelName.isNotBlank()) {
                                foxioRepository.approveStudyChannel(args.channelName)
                            }
                            finish()
                        }
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        shieldArgs = parseIntent(intent)
    }

    private fun parseIntent(source: Intent?): ShieldArgs = ShieldArgs(
        blockedApp = source?.getStringExtra(EXTRA_APP_NAME).orEmpty().ifBlank { "Distraction" },
        activeTag = source?.getStringExtra(EXTRA_TAG_NAME).orEmpty().ifBlank { "Focus" },
        mode = source?.getStringExtra(EXTRA_MODE).orEmpty(),
        channelName = source?.getStringExtra(EXTRA_CHANNEL_NAME).orEmpty(),
        videoTitle = source?.getStringExtra(EXTRA_VIDEO_TITLE).orEmpty(),
    )

    companion object {
        const val EXTRA_APP_NAME = "extra_app_name"
        const val EXTRA_TAG_NAME = "extra_tag_name"
        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_CHANNEL_NAME = "extra_channel_name"
        const val EXTRA_VIDEO_TITLE = "extra_video_title"
        const val MODE_APP = "APP"
        const val MODE_SHORTS = "SHORTS"
        const val MODE_TAMPER = "TAMPER"
        const val MODE_YOUTUBE_CHECK = "YOUTUBE_CHECK"
    }
}

@Composable
private fun ShieldScreenContent(
    activeTag: String,
    blockedApp: String,
    mode: String,
    channelName: String,
    videoTitle: String,
    tokenBalance: Int,
    unlockMinutes: Int,
    isSpendingToken: Boolean,
    onBackToFocus: () -> Unit,
    onSpendToken: () -> Unit,
    onApproveStudyChannel: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xFF09090B)).padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FoxioHourglassMark(modifier = Modifier.size(64.dp), color = Color(0xFFFAFAFA))
            Spacer(Modifier.height(4.dp))
            Text(
                text =
                when (mode) {
                    FocusShieldActivity.MODE_TAMPER -> "Focus Shield Protected"
                    FocusShieldActivity.MODE_SHORTS -> "Short-Form Shield Active"
                    FocusShieldActivity.MODE_YOUTUBE_CHECK -> "Non-Study Video Detected"
                    else -> "Stay in $activeTag"
                },
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFFAFAFA),
                textAlign = TextAlign.Center,
            )
            Text(
                text =
                when (mode) {
                    FocusShieldActivity.MODE_TAMPER ->
                        "Focus is locked. Finish or reset your session in Foxio before changing app protections."

                    FocusShieldActivity.MODE_SHORTS ->
                        "$blockedApp short feeds are blocked to keep your attention intact."

                    FocusShieldActivity.MODE_YOUTUBE_CHECK ->
                        videoTitle.ifBlank { "This YouTube video looks distracting during $activeTag." }

                    else ->
                        "$blockedApp is locked during $activeTag (staying locked even when paused)."
                },
                fontSize = 14.sp,
                color = Color(0xFF94A3B8),
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(10.dp))

            Button(
                onClick = onBackToFocus,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFAFAFA), contentColor = Color(0xFF09090B)),
            ) {
                Text("Back to Foxio", fontWeight = FontWeight.SemiBold)
            }

            if (mode == FocusShieldActivity.MODE_YOUTUBE_CHECK && channelName.isNotBlank()) {
                OutlinedButton(
                    onClick = onApproveStudyChannel,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Mark \"$channelName\" as Study", color = Color(0xFF38BDF8))
                }
            }

            if (mode != FocusShieldActivity.MODE_TAMPER && tokenBalance > 0) {
                OutlinedButton(
                    onClick = onSpendToken,
                    enabled = !isSpendingToken,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(
                        "Spend 1 Token · Unlock ${unlockMinutes}m ($tokenBalance left)",
                        color = Color(0xFFF97316),
                    )
                }
            }
        }
    }
}
