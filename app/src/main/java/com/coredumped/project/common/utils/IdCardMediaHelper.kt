package com.coredumped.project.common.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

private const val TAG = "IdCardMediaHelper"

object IdCardMediaHelper {

    fun mediaDir(context: Context): File =
        File(context.filesDir, "id_cards").apply { mkdirs() }

    fun createCameraCaptureUri(context: Context): Pair<File, Uri> {
        val cacheDir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(cacheDir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return file to uri
    }

    fun createVoiceFile(context: Context): File =
        File(mediaDir(context), "id_name_${System.currentTimeMillis()}.m4a")

    fun savePhotoFromUri(context: Context, uri: Uri): String? {
        return try {
            val orientation = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                }
            }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while (bounds.outWidth / sampleSize > 640 || bounds.outHeight / sampleSize > 640) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val rotated = applyExifOrientation(decoded, orientation)
            if (rotated !== decoded) {
                decoded.recycle()
            }

            val outFile = File(mediaDir(context), "id_photo_${System.currentTimeMillis()}.webp")
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            FileOutputStream(outFile).use { fos ->
                rotated.compress(format, 84, fos)
            }
            rotated.recycle()
            outFile.absolutePath
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save ID card photo", e)
            null
        }
    }

    /**
     * Loads a compact center-cropped rounded bitmap (<= 176x176 px) safe for Android RemoteViews
     * Binder transaction limits.
     */
    fun loadWidgetSafeBitmap(photoPath: String, maxPx: Int = 176): Bitmap? {
        if (photoPath.isBlank()) return null
        val file = File(photoPath)
        if (!file.exists() || file.length() == 0L) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sample = 1
            while (bounds.outWidth / sample > maxPx * 2 && bounds.outHeight / sample > maxPx * 2) {
                sample *= 2
            }
            val raw = BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            ) ?: return null

            val minSide = minOf(raw.width, raw.height)
            val cropX = (raw.width - minSide) / 2
            val cropY = (raw.height - minSide) / 2
            val square = Bitmap.createBitmap(raw, cropX, cropY, minSide, minSide)
            if (square !== raw) raw.recycle()

            val scaled = Bitmap.createScaledBitmap(square, maxPx, maxPx, true)
            if (scaled !== square) square.recycle()

            val output = Bitmap.createBitmap(maxPx, maxPx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val rect = Rect(0, 0, maxPx, maxPx)
            val rectF = RectF(rect)
            canvas.drawRoundRect(rectF, maxPx * 0.22f, maxPx * 0.22f, paint)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            canvas.drawBitmap(scaled, rect, rect, paint)
            scaled.recycle()
            output
        } catch (e: Exception) {
            Log.w(TAG, "Failed loading widget bitmap", e)
            null
        }
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return try {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: Exception) {
            bitmap
        }
    }
}
