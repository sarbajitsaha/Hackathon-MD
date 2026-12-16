package com.coredumped.project.features.learning

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import com.coredumped.project.R
import com.coredumped.project.common.components.AppIcons
import com.coredumped.project.common.components.ParentGateButton
import com.coredumped.project.common.components.TwinkleActivityScaffold
import com.coredumped.project.common.components.TwinkleAutoFitText
import com.coredumped.project.common.utils.SoundEffects
import com.coredumped.project.common.utils.SpeechHelper
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import com.coredumped.project.navigation.safePopBackStack

private const val TAG = "CustomCardsScreen"

data class CustomFlashCard(
    val id: String,
    val label: String,
    val imagePath: String,
    val audioPath: String?
)

private object CustomCardStore {
    private const val DIR_NAME = "custom_cards"
    private const val INDEX_FILE = "cards.json"

    fun rootDir(context: Context): File = File(context.filesDir, DIR_NAME).apply { mkdirs() }

    fun loadAll(context: Context): List<CustomFlashCard> {
        val file = File(rootDir(context), INDEX_FILE)
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            List(arr.length()) { idx ->
                val obj = arr.getJSONObject(idx)
                CustomFlashCard(
                    id = obj.getString("id"),
                    label = obj.getString("label"),
                    imagePath = obj.getString("imagePath"),
                    audioPath = obj.optString("audioPath").ifBlank { null }
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed loading custom cards", e)
            emptyList()
        }
    }

    fun saveAll(context: Context, cards: List<CustomFlashCard>) {
        val arr = JSONArray()
        cards.forEach { card ->
            arr.put(
                JSONObject()
                    .put("id", card.id)
                    .put("label", card.label)
                    .put("imagePath", card.imagePath)
                    .put("audioPath", card.audioPath.orEmpty())
            )
        }
        File(rootDir(context), INDEX_FILE).writeText(arr.toString())
    }

    fun saveDownscaledWebP(context: Context, uri: Uri, id: String): String? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > 640 || bounds.outHeight / sampleSize > 640) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val outFile = File(rootDir(context), "card_$id.webp")
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(format, 82, fos)
            }
            bitmap.recycle()
            outFile.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Failed saving custom card image", e)
            null
        }
    }

    fun deleteCard(context: Context, card: CustomFlashCard, current: List<CustomFlashCard>): List<CustomFlashCard> {
        runCatching { File(card.imagePath).delete() }
        card.audioPath?.let { path -> runCatching { File(path).delete() } }
        return current.filterNot { it.id == card.id }.also { saveAll(context, it) }
    }
}

@Composable
fun CustomCardsScreen(navController: NavController) {
    val context = LocalContext.current
    var cards by remember { mutableStateOf(CustomCardStore.loadAll(context)) }
    var parentModeUnlocked by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { SpeechHelper.stop() }
    }

    if (showAddDialog) {
        AddCustomCardDialog(
            onDismiss = { showAddDialog = false },
            onCardSaved = { newCard ->
                val updated = cards + newCard
                cards = updated
                CustomCardStore.saveAll(context, updated)
                showAddDialog = false
            }
        )
    }

    TwinkleActivityScaffold(
        onBack = {
            SpeechHelper.stop()
            navController.safePopBackStack()
        },
        centerTitle = stringResource(R.string.custom_cards_title),
        endContent = {
            if (!parentModeUnlocked) {
                ParentGateButton(
                    onUnlocked = {
                        parentModeUnlocked = true
                        showAddDialog = true
                    },
                    icon = Icons.Default.Add,
                    contentDescription = stringResource(R.string.custom_add_title),
                    buttonSize = 52.dp,
                    iconSize = 26.dp,
                    outerPadding = 0.dp
                )
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.custom_add_title), fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { parentModeUnlocked = false },
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text(text = stringResource(R.string.done_button), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) {
        if (cards.isEmpty()) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(4.dp),
                modifier = Modifier.fillMaxWidth(0.68f)
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.PhotoCamera,
                        contentDescription = null,
                        tint = Color(0xFFEF6C00),
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = stringResource(R.string.custom_cards_empty),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF455A64),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(cards, key = { it.id }) { card ->
                    CustomCardTile(
                        card = card,
                        showDelete = parentModeUnlocked,
                        onTap = {
                            SpeechHelper.playLocalFileOrSpeak(context, card.audioPath, card.label)
                        },
                        onDelete = {
                            cards = CustomCardStore.deleteCard(context, card, cards)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomCardTile(
    card: CustomFlashCard,
    showDelete: Boolean,
    onTap: () -> Unit,
    onDelete: () -> Unit
) {
    val scale = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val bitmap = remember(card.imagePath) {
        runCatching { BitmapFactory.decodeFile(card.imagePath)?.asImageBitmap() }.getOrNull()
    }

    Box {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
                .scale(scale.value)
                .clickable {
                    onTap()
                    scope.launch {
                        scale.snapTo(1.05f)
                        scale.animateTo(
                            1f,
                            spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                    }
                },
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(2.dp, Color(0xFFFFB74D)),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFFFF8E1)),
                    contentAlignment = Alignment.Center
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = card.label,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            imageVector = AppIcons.PhotoCamera,
                            contentDescription = null,
                            tint = Color(0xFFEF6C00),
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                TwinkleAutoFitText(
                    text = card.label,
                    maxFontSize = 17.sp,
                    singleLineMinFontSize = 12.sp,
                    minFontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF263238),
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (showDelete) {
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFD32F2F))
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.custom_delete_card),
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AddCustomCardDialog(
    onDismiss: () -> Unit,
    onCardSaved: (CustomFlashCard) -> Unit
) {
    val context = LocalContext.current
    val cardId = remember { System.currentTimeMillis().toString() }
    var label by remember { mutableStateOf("") }
    var savedImagePath by remember { mutableStateOf<String?>(null) }
    var savedAudioPath by remember { mutableStateOf<String?>(null) }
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
        val outFile = File(CustomCardStore.rootDir(context), "voice_$cardId.m4a")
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
            savedAudioPath = outFile.absolutePath
            isRecording = true
        } catch (e: Exception) {
            Log.e(TAG, "Unable to start audio recording", e)
            isRecording = false
            savedAudioPath = null
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopRecordingSafe() }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            savedImagePath = CustomCardStore.saveDownscaledWebP(context, uri, cardId)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startRecording()
    }

    AlertDialog(
        onDismissRequest = {
            stopRecordingSafe()
            onDismiss()
        },
        title = {
            Text(text = stringResource(R.string.custom_add_title), fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(stringResource(R.string.custom_card_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { imagePicker.launch("image/*") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = AppIcons.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (savedImagePath != null) stringResource(R.string.custom_photo_selected)
                            else stringResource(R.string.custom_pick_photo),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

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
                                else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRecording) Color(0xFFD32F2F) else Color(0xFF00897B)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = AppIcons.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isRecording -> stringResource(R.string.custom_stop_recording)
                                savedAudioPath != null -> stringResource(R.string.custom_voice_ready)
                                else -> stringResource(R.string.custom_record_voice)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    stopRecordingSafe()
                    val cleanLabel = label.trim()
                    if (cleanLabel.isNotEmpty() && savedImagePath != null) {
                        SoundEffects.playSuccess(context)
                        onCardSaved(
                            CustomFlashCard(
                                id = cardId,
                                label = cleanLabel,
                                imagePath = savedImagePath!!,
                                audioPath = savedAudioPath
                            )
                        )
                    }
                },
                enabled = label.isNotBlank() && savedImagePath != null && !isRecording
            ) {
                Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.custom_save_card))
            }
        },
        dismissButton = {
            TextButton(onClick = {
                stopRecordingSafe()
                onDismiss()
            }) {
                Text(stringResource(R.string.id_cancel))
            }
        }
    )
}
