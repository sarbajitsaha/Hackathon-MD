package com.coredumped.project.common.utils

import android.content.Context
import androidx.core.content.edit
import org.json.JSONObject

private const val PREFS_ID_CARD = "twinkle_id_card"
private const val KEY_STUDENT_ID_CARD = "student_id_card"

data class StudentIdCard(
    val studentName: String = "",
    val guardianName: String = "",
    val phone: String = "",
    val address: String = "",
    val photoPath: String = "",
    val nameAudioPath: String = ""
) {
    fun hasAnyDetails(): Boolean =
        studentName.isNotBlank() || guardianName.isNotBlank() ||
            phone.isNotBlank() || address.isNotBlank() ||
            photoPath.isNotBlank() || nameAudioPath.isNotBlank()

    fun sanitizedPhoneForDial(): String =
        phone.filter { it.isDigit() || it == '+' }

    fun buildSpokenDetails(includeStudentName: Boolean = true): String {
        val parts = mutableListOf<String>()
        if (includeStudentName && studentName.isNotBlank()) parts.add(studentName.trim())
        if (guardianName.isNotBlank()) parts.add(guardianName.trim())
        if (phone.isNotBlank()) parts.add(phone.trim())
        if (address.isNotBlank()) parts.add(address.trim())
        return parts.joinToString(". ")
    }
}

object IdCardStore {

    fun getIdCard(context: Context): StudentIdCard {
        val prefs = context.getSharedPreferences(PREFS_ID_CARD, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_STUDENT_ID_CARD, null)
        if (!raw.isNullOrBlank()) {
            try {
                val obj = JSONObject(raw)
                return StudentIdCard(
                    studentName = obj.optString("studentName", ""),
                    guardianName = obj.optString("guardianName", ""),
                    phone = obj.optString("phone", ""),
                    address = obj.optString("address", ""),
                    photoPath = obj.optString("photoPath", ""),
                    nameAudioPath = obj.optString("nameAudioPath", "")
                )
            } catch (_: Exception) {
                // Fall back to empty
            }
        }
        return StudentIdCard()
    }

    fun saveIdCard(context: Context, card: StudentIdCard) {
        val obj = JSONObject().apply {
            put("studentName", card.studentName.trim())
            put("guardianName", card.guardianName.trim())
            put("phone", card.phone.trim())
            put("address", card.address.trim())
            put("photoPath", card.photoPath.trim())
            put("nameAudioPath", card.nameAudioPath.trim())
        }
        context.getSharedPreferences(PREFS_ID_CARD, Context.MODE_PRIVATE)
            .edit { putString(KEY_STUDENT_ID_CARD, obj.toString()) }
        runCatching {
            com.coredumped.project.widget.IdCardWidgetProvider.updateAllWidgets(context)
        }
    }
}
