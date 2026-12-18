package com.example.ui.customdecks

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import org.json.JSONArray
import org.json.JSONObject

/**
 * Representa uma carta customizada criada pelo usuário
 */
data class CustomCard(
    val id: String,
    val text: String,
    val type: String, // "Verdade" ou "Desafio"
    val intensity: Int = 2,
    val author: String = "Você"
)

/**
 * Representa um baralho customizado pelo usuário
 */
data class CustomDeck(
    val id: String,
    val title: String,
    val description: String,
    val icon: String = "✍️",
    val colorHex: String = "#FF2A6D",
    val cards: List<CustomCard> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Gerenciador de Baralhos Customizados (Sprint 85 - Customização e Criação)
 */
object CustomDeckManager {
    private const val PREFS_NAME = "custom_decks_prefs"
    private const val KEY_DECKS = "user_saved_decks"

    private var prefs: SharedPreferences? = null
    val customDecks: SnapshotStateList<CustomDeck> = mutableStateListOf()

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            loadDecks()
        }
    }

    private fun loadDecks() {
        val jsonString = prefs?.getString(KEY_DECKS, null) ?: return
        try {
            val jsonArray = JSONArray(jsonString)
            customDecks.clear()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val cardsArray = obj.optJSONArray("cards") ?: JSONArray()
                val cardList = mutableListOf<CustomCard>()
                for (j in 0 until cardsArray.length()) {
                    val cObj = cardsArray.getJSONObject(j)
                    cardList.add(
                        CustomCard(
                            id = cObj.optString("id", "card_$j"),
                            text = cObj.optString("text", ""),
                            type = cObj.optString("type", "Verdade"),
                            intensity = cObj.optInt("intensity", 2),
                            author = cObj.optString("author", "Você")
                        )
                    )
                }
                customDecks.add(
                    CustomDeck(
                        id = obj.optString("id", "deck_$i"),
                        title = obj.optString("title", "Baralho Criado"),
                        description = obj.optString("description", ""),
                        icon = obj.optString("icon", "✍️"),
                        colorHex = obj.optString("colorHex", "#FF2A6D"),
                        cards = cardList,
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun saveDeck(deck: CustomDeck) {
        val existingIndex = customDecks.indexOfFirst { it.id == deck.id }
        if (existingIndex >= 0) {
            customDecks[existingIndex] = deck
        } else {
            customDecks.add(0, deck)
        }
        persistToDisk()
    }

    fun deleteDeck(deckId: String) {
        customDecks.removeAll { it.id == deckId }
        persistToDisk()
    }

    private fun persistToDisk() {
        try {
            val jsonArray = JSONArray()
            for (deck in customDecks) {
                val obj = JSONObject()
                obj.put("id", deck.id)
                obj.put("title", deck.title)
                obj.put("description", deck.description)
                obj.put("icon", deck.icon)
                obj.put("colorHex", deck.colorHex)
                obj.put("createdAt", deck.createdAt)

                val cardsArray = JSONArray()
                for (c in deck.cards) {
                    val cObj = JSONObject()
                    cObj.put("id", c.id)
                    cObj.put("text", c.text)
                    cObj.put("type", c.type)
                    cObj.put("intensity", c.intensity)
                    cObj.put("author", c.author)
                    cardsArray.put(cObj)
                }
                obj.put("cards", cardsArray)
                jsonArray.put(obj)
            }
            prefs?.edit()?.putString(KEY_DECKS, jsonArray.toString())?.apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Retorna todas as cartas customizadas de todos os baralhos ativos
     */
    fun getAllCustomCards(): List<CustomCard> {
        return customDecks.flatMap { it.cards }
    }
}
