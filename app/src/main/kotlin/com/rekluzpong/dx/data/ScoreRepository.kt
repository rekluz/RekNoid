package com.rekluzpong.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Extension property to create the DataStore
private val Context.dataStore by preferencesDataStore(name = "rekluzpong_scores")

private val SCORES_KEY = stringPreferencesKey("high_scores")

class ScoreRepository(private val context: Context) {

    val highScores: Flow<List<Int>> = context.dataStore.data.map { prefs ->
        val raw = prefs[SCORES_KEY] ?: "[]"
        try {
            raw.trimStart('[').trimEnd(']')
                .split(',')
                .filter { it.isNotBlank() }
                .map { it.trim().toInt() }
                .sortedDescending()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun saveScore(score: Int) {
        context.dataStore.edit { prefs ->
            val raw = prefs[SCORES_KEY] ?: "[]"
            val scores = raw.trimStart('[').trimEnd(']')
                .split(',')
                .filter { it.isNotBlank() }
                .map { it.trim().toInt() }
                .toMutableList()
            scores.add(score)
            scores.sortDescending()
            prefs[SCORES_KEY] = "[${scores.take(10).joinToString(",")}]"
        }
    }

    suspend fun getBestScore(): Int {
        var best = 0
        context.dataStore.data.map { prefs ->
            val raw = prefs[SCORES_KEY] ?: "[]"
            raw.trimStart('[').trimEnd(']')
                .split(',')
                .filter { it.isNotBlank() }
                .map { it.trim().toInt() }
                .maxOrNull() ?: 0
        }.collect { best = it }
        return best
    }

    suspend fun clearScores() {
        context.dataStore.edit { prefs ->
            prefs[SCORES_KEY] = "[]"
        }
    }
}
