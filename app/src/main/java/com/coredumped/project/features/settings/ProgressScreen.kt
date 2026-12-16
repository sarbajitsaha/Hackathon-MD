package com.coredumped.project.features.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.TwinkleActivityScaffold
import com.coredumped.project.common.utils.ModuleProgressStats
import com.coredumped.project.common.utils.ProgressModules
import com.coredumped.project.common.utils.ProgressTracker

@Composable
fun ProgressScreen(navController: NavController) {
    val context = LocalContext.current
    var profiles by remember { mutableStateOf(ProgressTracker.getProfiles(context)) }
    var activeProfile by remember { mutableStateOf(ProgressTracker.getActiveProfile(context)) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var newStudentName by remember { mutableStateOf("") }

    val stats = remember(activeProfile, refreshTick) {
        ProgressTracker.getAllStats(context, activeProfile)
    }
    val totalStars = remember(activeProfile, refreshTick) {
        ProgressTracker.getTotalStars(context, activeProfile)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        TwinkleActivityScaffold(
            onBack = { navController.popBackStack() },
            centerTitle = stringResource(R.string.progress_report_title),
            endContent = {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
                    border = BorderStroke(2.dp, Color(0xFFFFB300))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = Color(0xFFFFB300),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.progress_total_stars_format, totalStars),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE65100)
                        )
                    }
                }
            }
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Multi-student selector row for NGO classrooms
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    profiles.forEach { name ->
                        val selected = name == activeProfile
                        Card(
                            modifier = Modifier.clickable {
                                ProgressTracker.setActiveProfile(context, name)
                                activeProfile = name
                                refreshTick++
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) Color(0xFF1E88E5) else Color.White
                            ),
                            border = BorderStroke(1.dp, if (selected) Color(0xFF1565C0) else Color(0xFFBDBDBD))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = if (selected) Color.White else Color(0xFF455A64),
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else Color(0xFF263238)
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF43A047))
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.progress_add_student), fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (stats.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.progress_no_data),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF455A64),
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(stats, key = { it.moduleKey }) { stat ->
                            ModuleProgressCard(stat = stat)
                        }
                    }
                }
            }
        }

        if (showAddDialog) {
            AlertDialog(
                onDismissRequest = { showAddDialog = false },
                title = { Text(stringResource(R.string.progress_add_student), fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(
                        value = newStudentName,
                        onValueChange = { newStudentName = it },
                        label = { Text(stringResource(R.string.progress_student_name_hint)) },
                        singleLine = true
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val added = ProgressTracker.addProfile(context, newStudentName)
                            if (added != null) {
                                profiles = ProgressTracker.getProfiles(context)
                                activeProfile = added
                                refreshTick++
                            }
                            newStudentName = ""
                            showAddDialog = false
                        }
                    ) {
                        Text(stringResource(R.string.id_save))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddDialog = false }) {
                        Text(stringResource(R.string.id_cancel))
                    }
                }
            )
        }
    }
}

@Composable
private fun ModuleProgressCard(stat: ModuleProgressStats) {
    val labelRes = when (stat.moduleKey) {
        ProgressModules.EASY_MATHS -> R.string.maths_0
        ProgressModules.HARD_MATHS -> R.string.maths_1
        ProgressModules.VISUAL_IQ -> R.string.iq_test
        ProgressModules.MEMORY_MATCH -> R.string.iq_memory_match_title
        ProgressModules.BASKET_SORT -> R.string.iq_basket_sort_title
        ProgressModules.INDIAN_MONEY -> R.string.indian_money_title
        ProgressModules.TRAFFIC_SAFETY -> R.string.traffic_safety_title
        ProgressModules.TIME_DETECTIVE -> R.string.time_detective
        ProgressModules.ROUTINE_CHECKLIST -> R.string.routine_checklist_title
        else -> R.string.test
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(3.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1.3f)) {
                Text(
                    text = stringResource(labelRes),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF263238)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.progress_sessions_format, stat.sessions),
                        fontSize = 14.sp,
                        color = Color(0xFF546E7A)
                    )
                    Text(
                        text = stringResource(R.string.progress_best_format, stat.bestPercent),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF2E7D32)
                    )
                    Text(
                        text = "★ ${stat.totalStars}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFEF6C00)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                // Progress bar showing best percentage
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xFFECEFF1))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = (stat.bestPercent / 100f).coerceIn(0.05f, 1f))
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFF4CAF50))
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Sparkline chart of last 10 rounds
            Canvas(
                modifier = Modifier
                    .width(140.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF5F7FA))
                    .padding(6.dp)
            ) {
                val points = stat.recentPercents
                if (points.size == 1) {
                    val y = size.height * (1f - points[0] / 100f)
                    drawCircle(
                        color = Color(0xFF1E88E5),
                        radius = 5.dp.toPx(),
                        center = Offset(size.width / 2f, y)
                    )
                } else if (points.size > 1) {
                    val path = Path()
                    val stepX = size.width / (points.size - 1)
                    points.forEachIndexed { i, pct ->
                        val x = i * stepX
                        val y = size.height * (1f - pct.coerceIn(0, 100) / 100f)
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = Color(0xFF1E88E5),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                    points.forEachIndexed { i, pct ->
                        val x = i * stepX
                        val y = size.height * (1f - pct.coerceIn(0, 100) / 100f)
                        drawCircle(
                            color = Color(0xFFFFB300),
                            radius = 3.5.dp.toPx(),
                            center = Offset(x, y)
                        )
                    }
                }
            }
        }
    }
}
