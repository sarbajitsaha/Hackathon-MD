package com.coredumped.project.features.daily_activity

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.AppIcons
import com.coredumped.project.common.components.TwinkleActivityScaffold
import com.coredumped.project.common.utils.ProgressTracker
import com.coredumped.project.common.utils.SpeechHelper
import com.coredumped.project.common.utils.StudentIdCard

/**
 * Offline Emergency & School ID Card screen.
 * Displays real student/guardian/emergency details (editable by parents in Settings)
 * and includes a 1-tap toggle to watch the "Wear ID Card" instructional video.
 */
@Composable
fun MyIdCardScreen(navController: NavController) {
    val context = LocalContext.current
    var showVideo by remember { mutableStateOf(false) }
    var cardData by remember { mutableStateOf(ProgressTracker.getIdCard(context)) }
    var showEditDialog by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { SpeechHelper.stop() }
    }

    if (showVideo) {
        Box(modifier = Modifier.fillMaxSize()) {
            DailyActivityVideoPlayer(
                videoAssetPath = "idcard_video.mp4",
                navController = navController
            )
            Button(
                onClick = { showVideo = false },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E88E5)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            ) {
                Text(stringResource(R.string.id_card_title), fontWeight = FontWeight.Bold)
            }
        }
        return
    }

    val defaultStudent = stringResource(R.string.id_default_student)
    val defaultGuardian = stringResource(R.string.id_default_guardian)
    val defaultAddress = stringResource(R.string.id_default_address)

    val studentDisplay = cardData.studentName.ifBlank { defaultStudent }
    val guardianDisplay = cardData.guardianName.ifBlank { defaultGuardian }
    val phoneDisplay = cardData.phone.ifBlank { "—" }
    val addressDisplay = cardData.address.ifBlank { defaultAddress }

    val spokenSummary = buildString {
        append(studentDisplay).append(". ")
        append(guardianDisplay).append(". ")
        if (cardData.phone.isNotBlank()) {
            append(cardData.phone).append(". ")
        }
        append(addressDisplay)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        TwinkleActivityScaffold(
            onBack = {
                SpeechHelper.stop()
                navController.popBackStack()
            },
            centerTitle = stringResource(R.string.id_card_title)
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(3.dp, Color(0xFF1565C0)),
                elevation = CardDefaults.cardElevation(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left badge & photo avatar
                    Column(
                        modifier = Modifier
                            .weight(0.34f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.wear_id),
                            contentDescription = stringResource(R.string.id_card_title),
                            modifier = Modifier
                                .size(132.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.id_card_title),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1565C0)
                        )
                    }

                    // Right details + action buttons
                    Column(
                        modifier = Modifier
                            .weight(0.66f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        IdFieldRow(stringResource(R.string.id_student_name), studentDisplay)
                        IdFieldRow(stringResource(R.string.id_guardian_name), guardianDisplay)
                        IdFieldRow(stringResource(R.string.id_phone), phoneDisplay, highlight = true)
                        IdFieldRow(stringResource(R.string.id_address), addressDisplay)

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { SpeechHelper.speak(context, spokenSummary) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF43A047)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(AppIcons.VolumeUp, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.id_read_aloud), fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { showVideo = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E88E5)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.id_watch_video), fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { showEditDialog = true },
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.id_edit), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        if (showEditDialog) {
            EditIdCardDialog(
                initial = cardData,
                onDismiss = { showEditDialog = false },
                onSave = { updated ->
                    ProgressTracker.saveIdCard(context, updated)
                    cardData = updated
                    showEditDialog = false
                }
            )
        }
    }
}

@Composable
private fun IdFieldRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (highlight) Color(0xFFFFEBEE) else Color(0xFFF5F7FA))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF546E7A)
        )
        Text(
            text = value,
            fontSize = if (highlight) 19.sp else 16.sp,
            fontWeight = FontWeight.Bold,
            color = if (highlight) Color(0xFFC62828) else Color(0xFF212121)
        )
    }
}

@Composable
fun EditIdCardDialog(
    initial: StudentIdCard,
    onDismiss: () -> Unit,
    onSave: (StudentIdCard) -> Unit
) {
    var student by remember { mutableStateOf(initial.studentName) }
    var guardian by remember { mutableStateOf(initial.guardianName) }
    var phone by remember { mutableStateOf(initial.phone) }
    var address by remember { mutableStateOf(initial.address) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.id_edit), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = student,
                    onValueChange = { student = it },
                    label = { Text(stringResource(R.string.id_student_name)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = guardian,
                    onValueChange = { guardian = it },
                    label = { Text(stringResource(R.string.id_guardian_name)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(stringResource(R.string.id_phone)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(stringResource(R.string.id_address)) },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(StudentIdCard(student, guardian, phone, address)) }) {
                Text(stringResource(R.string.id_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.id_cancel))
            }
        }
    )
}
