package com.coredumped.project.features.settings

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.AppIcons
import com.coredumped.project.common.components.TwinkleBarBackButton
import com.coredumped.project.common.components.TwinkleTitlePill
import com.coredumped.project.common.components.TwinkleTopBar
import com.coredumped.project.common.utils.BackgroundMusic
import com.coredumped.project.common.utils.ProgressTracker
import com.coredumped.project.common.utils.SensoryPreferences
import com.coredumped.project.common.utils.SpeechHelper
import com.coredumped.project.common.utils.findActivity
import com.coredumped.project.features.daily_activity.EditIdCardDialog

@Composable
fun SettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val activity = context.findActivity()
    var isMusicMuted by remember { mutableStateOf(BackgroundMusic.isMuted(context)) }
    var isVoiceMuted by remember { mutableStateOf(SpeechHelper.isVoiceMuted(context)) }
    var isSfxMuted by remember { mutableStateOf(SensoryPreferences.isSfxMuted(context)) }
    var isSlowVoice by remember { mutableStateOf(SensoryPreferences.isSlowVoice(context)) }
    var showIdDialog by remember { mutableStateOf(false) }
    val currentLang = remember { SpeechHelper.getCurrentLanguage(context) }

    val canPop = navController.previousBackStackEntry != null

    fun selectLanguage(langCode: String) {
        saveLanguagePreference(context, langCode)
        navController.navigate("home") {
            popUpTo("settings") { inclusive = true }
            launchSingleTop = true
        }
        activity?.recreate()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.homescreen),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.42f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (canPop) {
                TwinkleTopBar(
                    startContent = { TwinkleBarBackButton(onClick = { navController.popBackStack() }) },
                    centerContent = { TwinkleTitlePill(title = stringResource(R.string.settings_title)) }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Choose Language / ভাষা নির্বাচন করুন / भाषा चुनें",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Language selector row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LanguageButton(
                        label = "English",
                        containerColor = Color(0xFF4CAF50),
                        contentColor = Color.White,
                        isSelected = canPop && currentLang == "en",
                        onClick = { selectLanguage("en") },
                        modifier = Modifier.weight(1f)
                    )
                    LanguageButton(
                        label = "বাংলা",
                        containerColor = Color(0xFFFFC107),
                        contentColor = Color.Black,
                        isSelected = canPop && currentLang == "bn",
                        onClick = { selectLanguage("bn") },
                        modifier = Modifier.weight(1f)
                    )
                    LanguageButton(
                        label = "हिंदी",
                        containerColor = Color(0xFF2196F3),
                        contentColor = Color.White,
                        isSelected = canPop && currentLang == "hi",
                        onClick = { selectLanguage("hi") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Audio & Voice controls row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { isMusicMuted = BackgroundMusic.toggleMute(context) },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isMusicMuted) Color(0xFFD32F2F) else Color(0xFF6D4C41),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = if (isMusicMuted) AppIcons.MusicOff else AppIcons.MusicNote,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isMusicMuted) {
                                stringResource(R.string.unmute)
                            } else {
                                stringResource(R.string.mute)
                            },
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = { isVoiceMuted = SpeechHelper.toggleVoiceMute(context) },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isVoiceMuted) Color(0xFFD32F2F) else Color(0xFF00897B),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = if (isVoiceMuted) AppIcons.VolumeOff else AppIcons.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isVoiceMuted) {
                                stringResource(R.string.voice_off)
                            } else {
                                stringResource(R.string.voice_on)
                            },
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Game Sounds & Voice Speed customization row
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { isSfxMuted = SensoryPreferences.toggleSfxMute(context) },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSfxMuted) Color(0xFFD32F2F) else Color(0xFF00796B),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = if (isSfxMuted) AppIcons.VolumeOff else AppIcons.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isSfxMuted) {
                                stringResource(R.string.sfx_off)
                            } else {
                                stringResource(R.string.sfx_on)
                            },
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = { isSlowVoice = SensoryPreferences.toggleSlowVoice(context) },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSlowVoice) Color(0xFF5E35B1) else Color(0xFF0288D1),
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = if (isSlowVoice) {
                                stringResource(R.string.voice_speed_slow)
                            } else {
                                stringResource(R.string.voice_speed_normal)
                            },
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }

                // Parent tools (Progress Report, Edit ID Card & Exit) shown after initial setup
                if (canPop) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { navController.navigate("progress_report") },
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF1565C0),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = AppIcons.BarChart,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.progress_report_title),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = { showIdDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF2E7D32),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.id_edit),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = {
                                SpeechHelper.shutdown()
                                BackgroundMusic.release()
                                activity?.finish()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF455A64),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = AppIcons.ExitToApp,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.exit_app),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        if (showIdDialog) {
            EditIdCardDialog(
                initial = remember { ProgressTracker.getIdCard(context) },
                onDismiss = { showIdDialog = false },
                onSave = { updated ->
                    ProgressTracker.saveIdCard(context, updated)
                    showIdDialog = false
                }
            )
        }
    }
}

@Composable
private fun LanguageButton(
    label: String,
    containerColor: Color,
    contentColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(60.dp),
        shape = RoundedCornerShape(16.dp),
        border = if (isSelected) BorderStroke(4.dp, Color.White) else null,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        )
    ) {
        Text(
            text = label,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun saveLanguagePreference(context: Context, lang: String) {
    val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    prefs.edit { putString("preferred_language", lang) }
}
