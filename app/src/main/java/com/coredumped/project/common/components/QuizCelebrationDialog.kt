package com.coredumped.project.common.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.coredumped.project.R
import com.coredumped.project.features.learning.time.components.ConfettiParticle

/**
 * Positive, encouraging end-of-round celebration dialog replacing "Game Over!"
 * with golden stars, gentle confetti, and localized Play Again / Done actions.
 */
@Composable
fun QuizCelebrationDialog(
    score: Int,
    totalQuestions: Int,
    onPlayAgain: (() -> Unit)?,
    onDone: () -> Unit
) {
    val ratio = if (totalQuestions > 0) score.toFloat() / totalQuestions else 1f
    val starsEarned = when {
        ratio >= 0.8f -> 3
        ratio >= 0.5f -> 2
        else -> 1
    }

    val confetti = remember { List(60) { ConfettiParticle() } }
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos {
                confetti.forEach { it.update() }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            confetti.forEach { p ->
                drawCircle(color = p.color, radius = p.size, center = Offset(p.x, p.y))
            }
        }

        AlertDialog(
            // A stray tap outside the dialog must not exit the activity; system Back still means Done.
            onDismissRequest = onDone,
            properties = DialogProperties(dismissOnClickOutside = false),
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = stringResource(R.string.well_done_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF2E7D32),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in 1..3) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = if (i <= starsEarned) Color(0xFFFFC107) else Color(0xFFE0E0E0),
                                modifier = Modifier.size(if (i == 2) 56.dp else 44.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.stars_earned_format, score, totalQuestions),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                if (onPlayAgain == null) {
                    // No replay for this activity (e.g. the daily routine): Done is the only action.
                    Button(
                        onClick = onDone,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.done_button),
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Button(
                        onClick = onPlayAgain,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.play_again),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            dismissButton = if (onPlayAgain == null) null else {
                {
                    OutlinedButton(
                        onClick = onDone,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.done_button),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        )
    }
}
