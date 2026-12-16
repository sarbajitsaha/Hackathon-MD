package com.coredumped.project.features.daily_activity

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.QuizCelebrationDialog
import com.coredumped.project.common.components.TwinkleActivityScaffold
import com.coredumped.project.common.components.TwinkleAutoFitText
import com.coredumped.project.common.components.TwinkleQuizProgressPill
import com.coredumped.project.common.utils.SoundEffects
import com.coredumped.project.common.utils.SpeechHelper
import java.util.Calendar
import com.coredumped.project.navigation.safePopBackStack

private data class ChecklistStep(
    val id: String,
    @StringRes val labelRes: Int,
    @DrawableRes val imageRes: Int
)

private val checklistSteps = listOf(
    ChecklistStep("wake_up", R.string.routine_wake_up_name, R.drawable.wake_up),
    ChecklistStep("brush", R.string.routine_brush_teeth_name, R.drawable.brush_teeth),
    ChecklistStep("handwash", R.string.routine_handwash_name, R.drawable.handwash),
    ChecklistStep("wear_id", R.string.routine_wear_id_name, R.drawable.wear_id),
    ChecklistStep("school", R.string.routine_go_to_school_name, R.drawable.go_to_school),
    ChecklistStep("lunch", R.string.routine_eat_lunch_name, R.drawable.eat_lunch),
    ChecklistStep("play", R.string.routine_play_name, R.drawable.play),
    ChecklistStep("sleep", R.string.routine_sleep_name, R.drawable.sleep)
)

private fun todayKey(): String {
    val cal = Calendar.getInstance()
    return "${cal.get(Calendar.YEAR)}_${cal.get(Calendar.DAY_OF_YEAR)}"
}

private fun loadCompletedToday(context: Context): Set<String> {
    val prefs = context.getSharedPreferences("twinkle_routine", Context.MODE_PRIVATE)
    val savedDate = prefs.getString("routine_date", "")
    val currentDate = todayKey()
    if (savedDate != currentDate) {
        return emptySet()
    }
    return prefs.getStringSet("routine_done", emptySet())?.toSet() ?: emptySet()
}

private fun saveCompletedToday(context: Context, completed: Set<String>) {
    context.getSharedPreferences("twinkle_routine", Context.MODE_PRIVATE).edit {
        putString("routine_date", todayKey())
        putStringSet("routine_done", completed)
    }
}

@Composable
fun RoutineChecklistScreen(navController: NavController) {
    val context = LocalContext.current
    var completedIds by remember { mutableStateOf(loadCompletedToday(context)) }
    var showCelebration by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { SpeechHelper.stop() }
    }

    fun toggleStep(step: ChecklistStep) {
        val wasDone = step.id in completedIds
        val updated = if (wasDone) completedIds - step.id else completedIds + step.id
        completedIds = updated
        saveCompletedToday(context, updated)

        if (!wasDone) {
            SoundEffects.playCorrect(context)
            if (updated.size == checklistSteps.size) {
                SpeechHelper.speakRes(context, R.string.routine_all_done)
                showCelebration = true
            } else {
                SpeechHelper.speakRes(context, step.labelRes)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        TwinkleActivityScaffold(
            onBack = {
                SpeechHelper.stop()
                navController.safePopBackStack()
            },
            centerContent = {
                TwinkleQuizProgressPill(
                    progressText = stringResource(R.string.routine_checklist_prompt),
                    scoreText = stringResource(R.string.stars_earned_format, completedIds.size, checklistSteps.size)
                )
            },
            endContent = if (completedIds.isNotEmpty()) {
                {
                    Button(
                        // Ask first: one stray tap used to wipe the child's whole day of ticks.
                        onClick = { showResetConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9800)),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.reset_button),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else null
        ) {
            // 2x4 Grid fitting cleanly without scroll
            val rows = remember { checklistSteps.chunked(4) }
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rows.forEach { rowSteps ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowSteps.forEach { step ->
                            val isDone = step.id in completedIds
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clickable { toggleStep(step) },
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isDone) Color(0xFFC8E6C9) else Color.White
                                ),
                                border = BorderStroke(
                                    width = if (isDone) 3.dp else 1.5.dp,
                                    color = if (isDone) Color(0xFF2E7D32) else Color(0xFFE2E8F0)
                                ),
                                elevation = CardDefaults.cardElevation(if (isDone) 5.dp else 3.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(7.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Image(
                                            painter = painterResource(id = step.imageRes),
                                            contentDescription = stringResource(step.labelRes),
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        TwinkleAutoFitText(
                                            text = stringResource(step.labelRes),
                                            maxFontSize = 15.sp,
                                            singleLineMinFontSize = 11.5.sp,
                                            minFontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDone) Color(0xFF1B5E20) else Color(0xFF1E293B),
                                            maxLines = 2,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    if (isDone) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF2E7D32)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showResetConfirm) {
            AlertDialog(
                onDismissRequest = { showResetConfirm = false },
                shape = RoundedCornerShape(24.dp),
                text = {
                    Text(
                        text = stringResource(R.string.routine_reset_confirm),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            completedIds = emptySet()
                            saveCompletedToday(context, emptySet())
                            showResetConfirm = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9800)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(text = stringResource(R.string.reset_button), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { showResetConfirm = false },
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(text = stringResource(R.string.id_cancel), fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        if (showCelebration) {
            QuizCelebrationDialog(
                score = checklistSteps.size,
                totalQuestions = checklistSteps.size,
                // No "Play again": it used to clear and save an empty set, wiping today's progress.
                onPlayAgain = null,
                onDone = {
                    showCelebration = false
                    navController.safePopBackStack()
                }
            )
        }
    }
}
