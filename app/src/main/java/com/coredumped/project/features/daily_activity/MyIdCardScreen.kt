package com.coredumped.project.features.daily_activity

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.AppIcons
import com.coredumped.project.common.components.TwinkleActivityScaffold
import com.coredumped.project.common.utils.IdCardMediaHelper
import com.coredumped.project.common.utils.IdCardStore
import com.coredumped.project.common.utils.SoundEffects
import com.coredumped.project.common.utils.SpeechHelper
import com.coredumped.project.common.utils.StudentIdCard
import com.coredumped.project.widget.IdCardWidgetProvider
import java.io.File
import com.coredumped.project.navigation.safePopBackStack

private const val TAG = "MyIdCardScreen"

/**
 * Offline Emergency & School ID Card screen.
 * Supports student photo (Camera or Gallery), recorded voice name, 1-tap emergency dial,
 * 1-tap Home-Screen widget pinning, and the "Wear ID Card" routine video.
 */
@Composable
fun MyIdCardScreen(navController: NavController) {
    val context = LocalContext.current
    var showVideo by remember { mutableStateOf(false) }
    var cardData by remember { mutableStateOf(IdCardStore.getIdCard(context)) }
    var showEditDialog by remember { mutableStateOf(false) }

    val canPinWidget = remember(context) {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            runCatching { AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported }
                .getOrDefault(false)
    }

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

    val notSetValue = stringResource(R.string.id_not_set_value)
    val notSetHint = stringResource(R.string.id_not_set_hint)

    val studentBitmap = remember(cardData.photoPath) {
        if (cardData.photoPath.isNotBlank()) {
            runCatching { BitmapFactory.decodeFile(cardData.photoPath)?.asImageBitmap() }.getOrNull()
        } else {
            null
        }
    }
    val hasRecordedName = remember(cardData.nameAudioPath) {
        cardData.nameAudioPath.isNotBlank() && File(cardData.nameAudioPath).let { it.exists() && it.length() > 0 }
    }

    fun playNameOnly() {
        SoundEffects.playTap(context)
        if (hasRecordedName || cardData.studentName.isNotBlank()) {
            SpeechHelper.playLocalFileOrSpeak(
                context = context,
                audioPath = cardData.nameAudioPath,
                fallbackText = cardData.studentName
            )
        } else {
            showEditDialog = true
        }
    }

    fun readFullId() {
        SoundEffects.playTap(context)
        if (!cardData.hasAnyDetails()) {
            SpeechHelper.speakRes(context, R.string.id_not_set_hint)
            return
        }
        if (hasRecordedName) {
            val restOfCard = cardData.buildSpokenDetails(includeStudentName = false)
            SpeechHelper.playLocalFileOrSpeak(
                context = context,
                audioPath = cardData.nameAudioPath,
                fallbackText = cardData.buildSpokenDetails(includeStudentName = true),
                onComplete = {
                    if (restOfCard.isNotBlank()) {
                        SpeechHelper.speak(context, restOfCard)
                    }
                }
            )
        } else {
            val summary = cardData.buildSpokenDetails(includeStudentName = true)
            if (summary.isBlank()) {
                SpeechHelper.speakRes(context, R.string.id_not_set_hint)
            } else {
                SpeechHelper.speak(context, summary)
            }
        }
    }

    val dialNumber = cardData.sanitizedPhoneForDial()

    Box(modifier = Modifier.fillMaxSize()) {
        TwinkleActivityScaffold(
            onBack = {
                SpeechHelper.stop()
                navController.safePopBackStack()
            },
            centerTitle = stringResource(R.string.id_card_title),
            endContent = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (canPinWidget) {
                        Button(
                            onClick = {
                                SoundEffects.playTap(context)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    runCatching {
                                        val mgr = AppWidgetManager.getInstance(context)
                                        val provider = ComponentName(context, IdCardWidgetProvider::class.java)
                                        mgr.requestPinAppWidget(provider, null, null)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00796B)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.id_pin_widget),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }

                    Button(
                        onClick = {
                            SoundEffects.playTap(context)
                            showEditDialog = true
                        },
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0)),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.id_edit),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .fillMaxHeight(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(3.dp, Color(0xFF1565C0)),
                elevation = CardDefaults.cardElevation(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left photo avatar + Hear Name trigger
                    Column(
                        modifier = Modifier
                            .weight(0.32f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(126.dp)
                                .clip(CircleShape)
                                .border(3.5.dp, Color(0xFF1565C0), CircleShape)
                                .background(Color(0xFFE3F2FD))
                                .clickable { playNameOnly() },
                            contentAlignment = Alignment.Center
                        ) {
                            if (studentBitmap != null) {
                                Image(
                                    bitmap = studentBitmap,
                                    contentDescription = stringResource(R.string.id_card_title),
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.wear_id),
                                    contentDescription = stringResource(R.string.id_card_title),
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (hasRecordedName || cardData.studentName.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xFFE8F5E9),
                                border = BorderStroke(1.5.dp, Color(0xFF43A047)),
                                modifier = Modifier.clickable { playNameOnly() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = AppIcons.VolumeUp,
                                        contentDescription = null,
                                        tint = Color(0xFF2E7D32),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.id_play_name),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2E7D32),
                                        maxLines = 1
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.id_card_title),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1565C0)
                            )
                        }
                    }

                    // Right details + action buttons
                    Column(
                        modifier = Modifier
                            .weight(0.68f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        IdFieldRow(
                            label = stringResource(R.string.id_student_name),
                            value = cardData.studentName.ifBlank { notSetValue },
                            isPlaceholder = cardData.studentName.isBlank()
                        )
                        IdFieldRow(
                            label = stringResource(R.string.id_guardian_name),
                            value = cardData.guardianName.ifBlank { notSetValue },
                            isPlaceholder = cardData.guardianName.isBlank()
                        )
                        IdFieldRow(
                            label = stringResource(R.string.id_phone),
                            value = cardData.phone.ifBlank { notSetValue },
                            isPlaceholder = cardData.phone.isBlank(),
                            highlight = true,
                            trailingAction = if (dialNumber.isNotEmpty()) {
                                {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFFC62828),
                                        modifier = Modifier.clickable {
                                            SoundEffects.playTap(context)
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialNumber"))
                                                )
                                            }
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Call,
                                                contentDescription = stringResource(R.string.id_call_btn),
                                                tint = Color.White,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.id_call_btn),
                                                color = Color.White,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            } else {
                                null
                            }
                        )
                        IdFieldRow(
                            label = stringResource(R.string.id_address),
                            value = cardData.address.ifBlank { notSetValue },
                            isPlaceholder = cardData.address.isBlank()
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { readFullId() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF43A047)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(AppIcons.VolumeUp, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.id_read_aloud),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = {
                                    SoundEffects.playTap(context)
                                    showVideo = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E88E5)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.id_watch_video),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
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
                    IdCardStore.saveIdCard(context, updated)
                    cardData = updated
                    showEditDialog = false
                }
            )
        }
    }
}

@Composable
private fun IdFieldRow(
    label: String,
    value: String,
    isPlaceholder: Boolean = false,
    highlight: Boolean = false,
    trailingAction: (@Composable () -> Unit)? = null
) {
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
        Spacer(modifier = Modifier.width(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Text(
                text = value,
                fontSize = if (highlight && !isPlaceholder) 18.sp else 16.sp,
                fontWeight = if (isPlaceholder) FontWeight.Medium else FontWeight.Bold,
                color = when {
                    isPlaceholder -> Color(0xFF90A4AE)
                    highlight -> Color(0xFFC62828)
                    else -> Color(0xFF212121)
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            trailingAction?.invoke()
        }
    }
}

/**
 * Landscape-optimized 2-column ID Card editor supporting Camera capture, Gallery picker,
 * recorded voice name, and spacious 2x2 text fields so fields are never crushed in landscape.
 */
@Composable
fun EditIdCardDialog(
    initial: StudentIdCard,
    onDismiss: () -> Unit,
    onSave: (StudentIdCard) -> Unit
) {
    val context = LocalContext.current
    var student by remember { mutableStateOf(initial.studentName) }
    var guardian by remember { mutableStateOf(initial.guardianName) }
    var phone by remember { mutableStateOf(initial.phone) }
    var address by remember { mutableStateOf(initial.address) }
    var photoPath by remember { mutableStateOf(initial.photoPath) }
    var nameAudioPath by remember { mutableStateOf(initial.nameAudioPath) }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }

    fun stopRecordingSafe() {
        val current = recorder ?: return
        try {
            current.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Recorder stop error", e)
        } finally {
            runCatching { current.release() }
            recorder = null
            isRecording = false
        }
    }

    fun startRecording() {
        val outFile = IdCardMediaHelper.createVoiceFile(context)
        try {
            val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mediaRecorder.setAudioEncodingBitRate(32000)
            mediaRecorder.setAudioSamplingRate(22050)
            mediaRecorder.setOutputFile(outFile.absolutePath)
            mediaRecorder.prepare()
            mediaRecorder.start()
            recorder = mediaRecorder
            nameAudioPath = outFile.absolutePath
            isRecording = true
        } catch (e: Exception) {
            Log.e(TAG, "Unable to start ID name voice recording", e)
            isRecording = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            stopRecordingSafe()
            SpeechHelper.stop()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            IdCardMediaHelper.savePhotoFromUri(context, uri)?.let { saved ->
                photoPath = saved
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            IdCardMediaHelper.savePhotoFromUri(context, uri)?.let { saved ->
                photoPath = saved
            }
        }
        pendingCameraFile?.let { runCatching { it.delete() } }
        pendingCameraFile = null
        pendingCameraUri = null
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startRecording()
    }

    val previewBitmap = remember(photoPath) {
        if (photoPath.isNotBlank()) {
            runCatching { BitmapFactory.decodeFile(photoPath)?.asImageBitmap() }.getOrNull()
        } else {
            null
        }
    }
    val hasVoiceClip = remember(nameAudioPath, isRecording) {
        !isRecording && nameAudioPath.isNotBlank() &&
            File(nameAudioPath).let { it.exists() && it.length() > 0 }
    }

    Dialog(
        onDismissRequest = {
            stopRecordingSafe()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.92f),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(2.dp, Color(0xFF1565C0)),
            elevation = CardDefaults.cardElevation(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header row with title + Cancel / Save always visible in landscape
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.id_edit),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF1A237E)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                stopRecordingSafe()
                                onDismiss()
                            }
                        ) {
                            Text(
                                text = stringResource(R.string.id_cancel),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Button(
                            onClick = {
                                stopRecordingSafe()
                                SoundEffects.playSuccess(context)
                                onSave(
                                    StudentIdCard(
                                        studentName = student.trim(),
                                        guardianName = guardian.trim(),
                                        phone = phone.trim(),
                                        address = address.trim(),
                                        photoPath = photoPath,
                                        nameAudioPath = nameAudioPath
                                    )
                                )
                            },
                            enabled = !isRecording,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.id_save),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // 2-column landscape body
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // Left column: Photo (Camera / Gallery) + Record Name Voice
                    Column(
                        modifier = Modifier
                            .weight(0.36f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .border(2.5.dp, Color(0xFF1565C0), CircleShape)
                                .background(Color(0xFFE3F2FD)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (previewBitmap != null) {
                                Image(
                                    bitmap = previewBitmap,
                                    contentDescription = stringResource(R.string.id_card_title),
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.wear_id),
                                    contentDescription = stringResource(R.string.id_card_title),
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    runCatching {
                                        val (file, uri) = IdCardMediaHelper.createCameraCaptureUri(context)
                                        pendingCameraFile = file
                                        pendingCameraUri = uri
                                        cameraLauncher.launch(uri)
                                    }.onFailure { e ->
                                        Log.w(TAG, "Camera launch unavailable", e)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(AppIcons.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.id_take_photo),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = { galleryLauncher.launch("image/*") },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = stringResource(R.string.id_pick_photo),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    if (isRecording) {
                                        stopRecordingSafe()
                                    } else {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) startRecording()
                                        else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isRecording) Color(0xFFD32F2F) else Color(0xFF00897B)
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(AppIcons.Mic, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = when {
                                        isRecording -> stringResource(R.string.custom_stop_recording)
                                        hasVoiceClip -> stringResource(R.string.custom_voice_ready)
                                        else -> stringResource(R.string.id_record_name)
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (hasVoiceClip) {
                                OutlinedButton(
                                    onClick = {
                                        SpeechHelper.playLocalFileOrSpeak(context, nameAudioPath, student)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = AppIcons.VolumeUp,
                                        contentDescription = stringResource(R.string.id_play_name),
                                        tint = Color(0xFF2E7D32),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Right column: Spacious scrollable 2x2 grid of inputs (no squashed lines!)
                    Column(
                        modifier = Modifier
                            .weight(0.64f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = student,
                                onValueChange = { student = it },
                                label = { Text(stringResource(R.string.id_student_name)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = guardian,
                                onValueChange = { guardian = it },
                                label = { Text(stringResource(R.string.id_guardian_name)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text(stringResource(R.string.id_phone)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = address,
                                onValueChange = { address = it },
                                label = { Text(stringResource(R.string.id_address)) },
                                placeholder = { Text(stringResource(R.string.id_address_hint)) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
