package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.Participant
import org.json.JSONArray
import org.json.JSONObject

data class CachedPlayerSet(
    val title: String,
    val format: String,
    val participants: List<Participant>,
    val savedAtMillis: Long
)

data class ActiveSessionLog(
    val gameTitle: String,
    val format: String,
    val participants: List<String>,
    val timestampMillis: Long
)

object PlayerCacheManager {
    private const val PREFS_NAME = "player_cache_prefs"
    private const val KEY_LAST_SESSION = "last_session_data"
    private const val KEY_GROUP_1 = "group_1_data"
    private const val KEY_GROUP_2 = "group_2_data"
    private const val KEY_ACTIVE_SESSION_LOG = "active_session_log"
    
    // Retention times
    private const val RETENTION_30_DAYS = 30L * 24L * 60L * 60L * 1000L
    private const val RETENTION_1_HOUR = 60L * 60L * 1000L

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun saveActiveSessionLog(context: Context, gameTitle: String, format: String, participants: List<String>) {
        if (participants.isEmpty()) return
        try {
            val root = JSONObject()
            root.put("gameTitle", gameTitle)
            root.put("format", format)
            root.put("timestamp", System.currentTimeMillis())
            val array = JSONArray()
            participants.forEach { array.put(it) }
            root.put("participants", array)
            getPrefs(context).edit().putString(KEY_ACTIVE_SESSION_LOG, root.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun getActiveSessionLog(context: Context): ActiveSessionLog? {
        val jsonStr = getPrefs(context).getString(KEY_ACTIVE_SESSION_LOG, null) ?: return null
        return try {
            val root = JSONObject(jsonStr)
            val timestamp = root.optLong("timestamp", 0L)
            if (System.currentTimeMillis() - timestamp > RETENTION_1_HOUR) {
                clearActiveSessionLog(context)
                return null
            }
            val gameTitle = root.optString("gameTitle", "Jogo em Aberto")
            val format = root.optString("format", "Sessão")
            val array = root.getJSONArray("participants")
            val list = mutableListOf<String>()
            for (i in 0 until array.length()) {
                list.add(array.getString(i))
            }
            ActiveSessionLog(gameTitle, format, list, timestamp)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun clearActiveSessionLog(context: Context) {
        getPrefs(context).edit().remove(KEY_ACTIVE_SESSION_LOG).apply()
    }

    fun saveLastSession(context: Context, format: String, participants: List<Participant>) {
        if (participants.isEmpty()) return
        savePlayerSet(context, KEY_LAST_SESSION, "Última Sessão", format, participants)
    }

    fun getLastSession(context: Context): CachedPlayerSet? {
        return getPlayerSet(context, KEY_LAST_SESSION)
    }

    fun saveGroup(context: Context, groupSlot: Int, groupName: String, format: String, participants: List<Participant>) {
        if (participants.isEmpty()) return
        val key = if (groupSlot == 1) KEY_GROUP_1 else KEY_GROUP_2
        val title = if (groupName.isBlank()) "Grupo $groupSlot" else groupName
        savePlayerSet(context, key, title, format, participants)
    }

    fun getGroup(context: Context, groupSlot: Int): CachedPlayerSet? {
        val key = if (groupSlot == 1) KEY_GROUP_1 else KEY_GROUP_2
        return getPlayerSet(context, key)
    }

    fun clearLastSession(context: Context) {
        getPrefs(context).edit().remove(KEY_LAST_SESSION).apply()
    }

    fun clearGroup(context: Context, groupSlot: Int) {
        val key = if (groupSlot == 1) KEY_GROUP_1 else KEY_GROUP_2
        getPrefs(context).edit().remove(key).apply()
    }

    fun clearAll(context: Context) {
        getPrefs(context).edit().clear().apply()
    }

    private fun savePlayerSet(
        context: Context,
        key: String,
        title: String,
        format: String,
        participants: List<Participant>
    ) {
        try {
            val root = JSONObject()
            root.put("title", title)
            root.put("format", format)
            root.put("timestamp", System.currentTimeMillis())

            val array = JSONArray()
            participants.forEach { p ->
                val item = JSONObject()
                item.put("id", p.id)
                item.put("nickname", p.nickname)
                item.put("avatarColor", p.avatarColor)
                item.put("genderOptional", p.genderOptional ?: "")
                item.put("relationshipRoleOptional", p.relationshipRoleOptional ?: "")
                item.put("physicalPreference", p.physicalPreference)
                array.put(item)
            }
            root.put("participants", array)

            getPrefs(context).edit().putString(key, root.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun getPlayerSet(context: Context, key: String): CachedPlayerSet? {
        val jsonStr = getPrefs(context).getString(key, null) ?: return null
        return try {
            val root = JSONObject(jsonStr)
            val timestamp = root.optLong("timestamp", 0L)
            
            // Check if expired (> 30 days)
            if (System.currentTimeMillis() - timestamp > RETENTION_30_DAYS) {
                // Clear expired cache entry
                getPrefs(context).edit().remove(key).apply()
                return null
            }

            val title = root.optString("title", "Grupo")
            val format = root.optString("format", "Casal")
            val array = root.getJSONArray("participants")
            val list = mutableListOf<Participant>()

            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                list.add(
                    Participant(
                        id = item.optString("id", (i + 1).toString()),
                        nickname = item.optString("nickname", "Jogador ${i + 1}"),
                        avatarColor = item.optString("avatarColor", "#FF4081"),
                        genderOptional = item.optString("genderOptional").ifEmpty { null },
                        relationshipRoleOptional = item.optString("relationshipRoleOptional").ifEmpty { null },
                        physicalPreference = item.optString("physicalPreference", "🟪")
                    )
                )
            }

            if (list.isEmpty()) null else CachedPlayerSet(title, format, list, timestamp)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
