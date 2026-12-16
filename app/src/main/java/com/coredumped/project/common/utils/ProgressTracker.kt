package com.coredumped.project.common.utils

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

private const val PREFS_PROGRESS = "twinkle_progress"
private const val KEY_PROFILES = "profiles"
private const val KEY_ACTIVE_PROFILE = "active_profile"
private const val DEFAULT_PROFILE = "Student 1"

object ProgressModules {
    const val EASY_MATHS = "easy_maths"
    const val HARD_MATHS = "hard_maths"
    const val VISUAL_IQ = "visual_iq"
    const val MEMORY_MATCH = "memory_match"
    const val BASKET_SORT = "basket_sort"
    const val INDIAN_MONEY = "indian_money"
    const val TRAFFIC_SAFETY = "traffic_safety"
    const val TIME_DETECTIVE = "time_detective"
    const val ROUTINE_CHECKLIST = "routine_checklist"
}

data class ModuleProgressStats(
    val moduleKey: String,
    val sessions: Int,
    val totalStars: Int,
    val bestPercent: Int,
    val recentPercents: List<Int>
)

data class StudentIdCard(
    val studentName: String,
    val guardianName: String,
    val phone: String,
    val address: String
)

/**
 * Fully offline local progress & multi-student profile store backed by SharedPreferences + JSON.
 * Lets low-income parents and NGO teachers (e.g. HUPPK) track learning trends per student.
 */
object ProgressTracker {

    fun getProfiles(context: Context): List<String> {
        val prefs = context.getSharedPreferences(PREFS_PROGRESS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_PROFILES, null)
        if (raw.isNullOrBlank()) {
            return listOf(DEFAULT_PROFILE)
        }
        return try {
            val arr = JSONArray(raw)
            val list = (0 until arr.length()).mapNotNull { i ->
                arr.optString(i).takeIf { it.isNotBlank() }
            }
            if (list.isEmpty()) listOf(DEFAULT_PROFILE) else list
        } catch (_: Exception) {
            listOf(DEFAULT_PROFILE)
        }
    }

    fun getActiveProfile(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_PROGRESS, Context.MODE_PRIVATE)
        val profiles = getProfiles(context)
        val active = prefs.getString(KEY_ACTIVE_PROFILE, DEFAULT_PROFILE)
        return if (active != null && active in profiles) active else profiles.first()
    }

    fun setActiveProfile(context: Context, name: String) {
        val prefs = context.getSharedPreferences(PREFS_PROGRESS, Context.MODE_PRIVATE)
        prefs.edit { putString(KEY_ACTIVE_PROFILE, name) }
    }

    fun addProfile(context: Context, rawName: String): String? {
        val name = rawName.trim()
        if (name.isEmpty()) return null
        val current = getProfiles(context).toMutableList()
        if (name !in current) {
            current.add(name)
            val arr = JSONArray()
            current.forEach { arr.put(it) }
            context.getSharedPreferences(PREFS_PROGRESS, Context.MODE_PRIVATE)
                .edit { putString(KEY_PROFILES, arr.toString()) }
        }
        setActiveProfile(context, name)
        return name
    }

    fun recordSession(
        context: Context,
        moduleKey: String,
        starsEarned: Int,
        maxStars: Int
    ) {
        if (maxStars <= 0) return
        val profile = getActiveProfile(context)
        val pct = ((starsEarned.toFloat() / maxStars) * 100f).toInt().coerceIn(0, 100)
        val prefs = context.getSharedPreferences(PREFS_PROGRESS, Context.MODE_PRIVATE)
        val root = loadProfileJson(prefs, profile)

        val obj = root.optJSONObject(moduleKey) ?: JSONObject()
        val sessions = obj.optInt("sessions", 0) + 1
        val totalStars = obj.optInt("totalStars", 0) + starsEarned.coerceAtLeast(0)
        val bestPercent = maxOf(obj.optInt("bestPercent", 0), pct)
        val historyArr = obj.optJSONArray("recent") ?: JSONArray()

        val recent = mutableListOf<Int>()
        for (i in 0 until historyArr.length()) {
            recent.add(historyArr.optInt(i))
        }
        recent.add(pct)
        while (recent.size > 10) {
            recent.removeAt(0)
        }

        val updatedArr = JSONArray()
        recent.forEach { updatedArr.put(it) }

        obj.put("sessions", sessions)
        obj.put("totalStars", totalStars)
        obj.put("bestPercent", bestPercent)
        obj.put("recent", updatedArr)
        root.put(moduleKey, obj)

        prefs.edit { putString(statsKey(profile), root.toString()) }
    }

    fun getAllStats(context: Context, profile: String = getActiveProfile(context)): List<ModuleProgressStats> {
        val prefs = context.getSharedPreferences(PREFS_PROGRESS, Context.MODE_PRIVATE)
        val root = loadProfileJson(prefs, profile)
        val result = mutableListOf<ModuleProgressStats>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val obj = root.optJSONObject(key) ?: continue
            val arr = obj.optJSONArray("recent") ?: JSONArray()
            val recent = (0 until arr.length()).map { arr.optInt(it) }
            result.add(
                ModuleProgressStats(
                    moduleKey = key,
                    sessions = obj.optInt("sessions", 0),
                    totalStars = obj.optInt("totalStars", 0),
                    bestPercent = obj.optInt("bestPercent", 0),
                    recentPercents = recent
                )
            )
        }
        return result.sortedByDescending { it.sessions }
    }

    fun getTotalStars(context: Context, profile: String = getActiveProfile(context)): Int {
        return getAllStats(context, profile).sumOf { it.totalStars }
    }

    fun getIdCard(context: Context, profile: String = getActiveProfile(context)): StudentIdCard {
        val prefs = context.getSharedPreferences(PREFS_PROGRESS, Context.MODE_PRIVATE)
        val raw = prefs.getString("id_card_$profile", null)
        if (!raw.isNullOrBlank()) {
            try {
                val obj = JSONObject(raw)
                return StudentIdCard(
                    studentName = obj.optString("studentName", ""),
                    guardianName = obj.optString("guardianName", ""),
                    phone = obj.optString("phone", ""),
                    address = obj.optString("address", "")
                )
            } catch (_: Exception) {
                // Fall back to empty
            }
        }
        return StudentIdCard("", "", "", "")
    }

    fun saveIdCard(context: Context, card: StudentIdCard, profile: String = getActiveProfile(context)) {
        val obj = JSONObject().apply {
            put("studentName", card.studentName.trim())
            put("guardianName", card.guardianName.trim())
            put("phone", card.phone.trim())
            put("address", card.address.trim())
        }
        context.getSharedPreferences(PREFS_PROGRESS, Context.MODE_PRIVATE)
            .edit { putString("id_card_$profile", obj.toString()) }
    }

    private fun statsKey(profile: String) = "stats_$profile"

    private fun loadProfileJson(
        prefs: android.content.SharedPreferences,
        profile: String
    ): JSONObject {
        val raw = prefs.getString(statsKey(profile), null) ?: return JSONObject()
        return try {
            JSONObject(raw)
        } catch (_: Exception) {
            JSONObject()
        }
    }
}
