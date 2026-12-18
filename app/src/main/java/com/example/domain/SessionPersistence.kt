package com.example.domain

import android.content.Context

object SessionPersistence {
    private const val PREFS_NAME = "duo_connect_session_prefs"
    private const val KEY_MODE = "session_mode"
    private const val KEY_HUMAN_CONTEXT = "human_context"
    private const val KEY_PARTICIPANTS = "participants"
    private const val KEY_RELATIONSHIP = "relationship_context"
    private const val KEY_PRIVACY = "privacy_level"
    private const val KEY_DURATION = "estimated_duration"
    private const val KEY_EXP_MODE = "active_experience_mode"
    private const val KEY_INTENSITY = "intensity"
    private const val KEY_HAS_SESSION = "has_session"

    fun saveSession(context: Context, session: SessionContext?) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (session == null) {
            prefs.edit().clear().apply()
            return
        }
        prefs.edit()
            .putBoolean(KEY_HAS_SESSION, true)
            .putString(KEY_MODE, session.sessionMode.name)
            .putString(KEY_HUMAN_CONTEXT, session.humanContext.name)
            .putString(KEY_PARTICIPANTS, session.participants.joinToString(","))
            .putString(KEY_RELATIONSHIP, session.relationshipContext)
            .putString(KEY_PRIVACY, session.privacyLevel.name)
            .putInt(KEY_DURATION, session.estimatedDuration)
            .putString(KEY_EXP_MODE, session.activeExperienceMode)
            .putInt(KEY_INTENSITY, session.intensity)
            .apply()
    }

    fun loadSession(context: Context): SessionContext? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_HAS_SESSION, false)) return null
        
        return try {
            val modeStr = prefs.getString(KEY_MODE, null) ?: return null
            val humanStr = prefs.getString(KEY_HUMAN_CONTEXT, null) ?: return null
            val participantsStr = prefs.getString(KEY_PARTICIPANTS, "") ?: ""
            val relContext = prefs.getString(KEY_RELATIONSHIP, "") ?: ""
            val privacyStr = prefs.getString(KEY_PRIVACY, null) ?: return null
            val duration = prefs.getInt(KEY_DURATION, 30)
            val expMode = prefs.getString(KEY_EXP_MODE, "") ?: ""
            val intensity = prefs.getInt(KEY_INTENSITY, 2)

            SessionContext(
                sessionMode = SessionMode.valueOf(modeStr),
                humanContext = HumanContext.valueOf(humanStr),
                participants = if (participantsStr.isEmpty()) emptyList() else participantsStr.split(","),
                relationshipContext = relContext,
                privacyLevel = SessionPrivacy.valueOf(privacyStr),
                estimatedDuration = duration,
                activeExperienceMode = expMode,
                intensity = intensity
            )
        } catch (e: Exception) {
            null
        }
    }

    // =========================================================================
    // MICRO-SPRINT 2.1 — PERSISTÊNCIA DURÁVEL DA PARTIDA ATIVA & HISTÓRICO
    // =========================================================================

    private const val ACTIVE_MATCH_PREFS = "vd_active_match_persistence_v1"
    private const val KEY_ACTIVE_MATCH_JSON = "active_match_json"

    fun saveActiveGameSession(
        context: Context,
        session: com.example.ui.gameengine.GameSession?
    ) {
        val prefs = context.applicationContext.getSharedPreferences(ACTIVE_MATCH_PREFS, Context.MODE_PRIVATE)
        if (session == null) {
            prefs.edit().remove(KEY_ACTIVE_MATCH_JSON).apply()
            return
        }
        try {
            val root = org.json.JSONObject()
            root.put("gameId", session.gameId)
            root.put("currentRound", session.currentRound)
            root.put("activeTurnIndex", session.activeTurnIndex)
            root.put("historyAcceptedCount", session.historyAcceptedCount)
            root.put("historySkippedCount", session.historySkippedCount)

            val cfg = session.config
            val cfgObj = org.json.JSONObject()
            cfgObj.put("whoStarts", cfg.whoStarts)
            cfgObj.put("rounds", cfg.rounds)
            cfgObj.put("timeLimitSeconds", cfg.timeLimitSeconds)
            cfgObj.put("penaltiesEnabled", cfg.penaltiesEnabled)
            cfgObj.put("rewardsEnabled", cfg.rewardsEnabled)
            cfgObj.put("allowSkip", cfg.allowSkip)
            cfgObj.put("groupVoting", cfg.groupVoting)
            cfgObj.put("randomOrder", cfg.randomOrder)
            cfgObj.put("gameplayMode", cfg.gameplayMode.name)
            cfgObj.put("modeId", cfg.modeId ?: "")
            cfgObj.put("sessionProfile", cfg.sessionProfile)
            cfgObj.put("baseIntensity", cfg.baseIntensity)
            cfgObj.put("mestre", cfg.mestre)
            cfgObj.put("autoEscalateAuthorized", cfg.autoEscalateAuthorized)

            val orderArr = org.json.JSONArray()
            cfg.playerOrder.forEach { orderArr.put(it) }
            cfgObj.put("playerOrder", orderArr)

            val packsArr = org.json.JSONArray()
            cfg.activePackIds.forEach { packsArr.put(it) }
            cfgObj.put("activePackIds", packsArr)

            val playersArr = org.json.JSONArray()
            cfg.players.forEach { p ->
                val pObj = org.json.JSONObject()
                pObj.put("id", p.id)
                pObj.put("name", p.name)
                pObj.put("nickname", p.nickname)
                pObj.put("gender", p.gender)
                pObj.put("photoUri", p.photoUri ?: "")
                pObj.put("coupleId", p.coupleId ?: "")
                pObj.put("avatarColor", p.avatarColor)
                pObj.put("physicalPreference", p.physicalPreference)
                pObj.put("playerLevel", p.playerLevel)
                playersArr.put(pObj)
            }
            cfgObj.put("players", playersArr)
            root.put("config", cfgObj)

            fun mapToJson(map: Map<String, Int>): org.json.JSONObject {
                val obj = org.json.JSONObject()
                map.forEach { (k, v) -> obj.put(k, v) }
                return obj
            }

            root.put("scores", mapToJson(session.scores))
            root.put("historicalParticipation", mapToJson(session.historicalParticipation))
            root.put("refusalsCount", mapToJson(session.refusalsCount))
            root.put("successesCount", mapToJson(session.successesCount))
            root.put("chaosTriggers", mapToJson(session.chaosTriggers))

            val (sessionHistory, crossMatchHistory) = com.example.ui.gameengine.ContentDirectorAI.exportHistoryState()
            val shArr = org.json.JSONArray()
            sessionHistory.forEach { shArr.put(it) }
            root.put("sessionCardHistory", shArr)

            val cmArr = org.json.JSONArray()
            crossMatchHistory.forEach { cmArr.put(it) }
            root.put("crossMatchCardHistory", cmArr)

            prefs.edit().putString(KEY_ACTIVE_MATCH_JSON, root.toString()).apply()
        } catch (_: Exception) {
            // Evita falha fatal se serialização falhar em dispositivo restrito
        }
    }

    fun loadActiveGameSession(context: Context): com.example.ui.gameengine.GameSession? {
        val prefs = context.applicationContext.getSharedPreferences(ACTIVE_MATCH_PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ACTIVE_MATCH_JSON, null) ?: return null
        return try {
            val root = org.json.JSONObject(raw)
            val gameId = root.optString("gameId", "truth_or_dare_couples")
            val currentRound = root.optInt("currentRound", 1).coerceAtLeast(1)
            val activeTurnIndex = root.optInt("activeTurnIndex", 0).coerceAtLeast(0)
            val acceptedCount = root.optInt("historyAcceptedCount", 0)
            val skippedCount = root.optInt("historySkippedCount", 0)

            val cfgObj = root.getJSONObject("config")
            val playersArr = cfgObj.optJSONArray("players") ?: org.json.JSONArray()
            val players = mutableListOf<com.example.ui.gameengine.PlayerConfig>()
            for (i in 0 until playersArr.length()) {
                val pObj = playersArr.getJSONObject(i)
                players.add(
                    com.example.ui.gameengine.PlayerConfig(
                        id = pObj.optString("id", "p_${i + 1}"),
                        name = pObj.optString("name", "Jogador ${i + 1}"),
                        nickname = pObj.optString("nickname", "Jogador ${i + 1}"),
                        gender = pObj.optString("gender", "Outro"),
                        photoUri = pObj.optString("photoUri", "").ifBlank { null },
                        coupleId = pObj.optString("coupleId", "").ifBlank { null },
                        avatarColor = pObj.optString("avatarColor", "#FF4081"),
                        physicalPreference = pObj.optString("physicalPreference", "🟪"),
                        playerLevel = pObj.optInt("playerLevel", 1).coerceAtLeast(1)
                    )
                )
            }
            if (players.isEmpty()) return null

            val orderArr = cfgObj.optJSONArray("playerOrder")
            val playerOrder = mutableListOf<String>()
            if (orderArr != null) {
                for (i in 0 until orderArr.length()) {
                    playerOrder.add(orderArr.getString(i))
                }
            }
            val finalOrder = playerOrder.ifEmpty { players.map { it.id } }

            val packsArr = cfgObj.optJSONArray("activePackIds")
            val packIds = mutableListOf<String>()
            if (packsArr != null) {
                for (i in 0 until packsArr.length()) {
                    packIds.add(packsArr.getString(i))
                }
            }

            val gameplayMode = try {
                com.example.ui.gameengine.GameplayMode.valueOf(
                    cfgObj.optString("gameplayMode", com.example.ui.gameengine.GameplayMode.CASAL.name)
                )
            } catch (_: Exception) {
                com.example.ui.gameengine.GameplayMode.CASAL
            }

            val baseIntensity = cfgObj.optInt("baseIntensity", 2).coerceIn(1, 5)
            val rawModeId = cfgObj.optString("modeId", "").ifBlank { null }
            val normalizedModeId = GameIdentityContract.normalizeModeId(
                gameId = gameId,
                rawModeId = rawModeId,
                legacyGameId = gameId,
                gameplayMode = gameplayMode,
                baseIntensity = baseIntensity,
                activePackIds = packIds
            )

            val config = com.example.ui.gameengine.GameSessionConfig(
                players = players,
                playerOrder = finalOrder,
                whoStarts = cfgObj.optString("whoStarts", finalOrder.first()),
                rounds = cfgObj.optInt("rounds", 0),
                timeLimitSeconds = cfgObj.optInt("timeLimitSeconds", 45),
                penaltiesEnabled = cfgObj.optBoolean("penaltiesEnabled", true),
                rewardsEnabled = cfgObj.optBoolean("rewardsEnabled", true),
                allowSkip = cfgObj.optBoolean("allowSkip", true),
                groupVoting = cfgObj.optBoolean("groupVoting", false),
                randomOrder = cfgObj.optBoolean("randomOrder", false),
                gameplayMode = gameplayMode,
                modeId = normalizedModeId,
                sessionProfile = cfgObj.optString("sessionProfile", "Equilibrado"),
                baseIntensity = baseIntensity,
                activePackIds = packIds,
                mestre = cfgObj.optString("mestre", "Mestre Elegante"),
                autoEscalateAuthorized = cfgObj.optBoolean("autoEscalateAuthorized", false)
            )

            fun jsonToMap(obj: org.json.JSONObject?): MutableMap<String, Int> {
                val res = mutableMapOf<String, Int>()
                if (obj != null) {
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        res[k] = obj.optInt(k, 0)
                    }
                }
                return res
            }

            val restored = com.example.ui.gameengine.GameSession(
                gameId = gameId,
                config = config,
                currentRound = currentRound,
                activeTurnIndex = activeTurnIndex,
                scores = jsonToMap(root.optJSONObject("scores")),
                historyAcceptedCount = acceptedCount,
                historySkippedCount = skippedCount
            )
            restored.historicalParticipation.putAll(jsonToMap(root.optJSONObject("historicalParticipation")))
            restored.refusalsCount.putAll(jsonToMap(root.optJSONObject("refusalsCount")))
            restored.successesCount.putAll(jsonToMap(root.optJSONObject("successesCount")))
            restored.chaosTriggers.putAll(jsonToMap(root.optJSONObject("chaosTriggers")))

            // Restaura histórico de cartas para retomar sem repetição
            val shArr = root.optJSONArray("sessionCardHistory")
            val sessionCards = mutableListOf<String>()
            if (shArr != null) {
                for (i in 0 until shArr.length()) sessionCards.add(shArr.getString(i))
            }
            val cmArr = root.optJSONArray("crossMatchCardHistory")
            val crossCards = mutableListOf<String>()
            if (cmArr != null) {
                for (i in 0 until cmArr.length()) crossCards.add(cmArr.getString(i))
            }
            if (sessionCards.isNotEmpty() || crossCards.isNotEmpty()) {
                com.example.ui.gameengine.ContentDirectorAI.restoreHistoryState(sessionCards, crossCards)
            }

            restored
        } catch (_: Exception) {
            null
        }
    }

    fun clearActiveGameSession(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(ACTIVE_MATCH_PREFS, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_ACTIVE_MATCH_JSON).apply()
    }

    fun buildSessionContextSummary(session: com.example.ui.gameengine.GameSession): SessionContext {
        val canonicalGame = session.canonicalGameId
        val canonicalMode = session.canonicalModeId
        val isGroup = session.config.gameplayMode == com.example.ui.gameengine.GameplayMode.FESTA ||
            session.config.gameplayMode == com.example.ui.gameengine.GameplayMode.CASUAL ||
            session.config.players.size > 2
        val gameLabel = GameIdentityContract.displayNameForGame(canonicalGame)
        val modeLabel = GameIdentityContract.displayNameForMode(canonicalMode)
        val relationshipLabel = if (modeLabel != null) {
            "$gameLabel • $modeLabel • Rodada ${session.currentRound}"
        } else {
            "$gameLabel • Rodada ${session.currentRound}"
        }
        return SessionContext(
            sessionMode = if (isGroup) SessionMode.GROUP else SessionMode.LOCAL,
            humanContext = if (isGroup) HumanContext.FRIENDS else HumanContext.LOCAL_COUPLE,
            participants = session.config.players.map { it.nickname.ifBlank { it.name } },
            relationshipContext = relationshipLabel,
            privacyLevel = if (isGroup) SessionPrivacy.PARTY_PUBLIC else SessionPrivacy.COUPLE_ONLY,
            estimatedDuration = 0,
            activeExperienceMode = modeLabel ?: gameLabel,
            intensity = session.config.baseIntensity
        )
    }
}
