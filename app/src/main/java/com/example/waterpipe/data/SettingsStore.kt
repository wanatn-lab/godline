package com.example.waterpipe.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.waterpipe.domain.Progress
import com.example.waterpipe.domain.progressFromRaw
import com.example.waterpipe.domain.tracing.TracingProgress
import com.example.waterpipe.domain.tracing.WordProgress
import com.example.waterpipe.domain.tracing.wordProgressFromRaw
import com.example.waterpipe.domain.tracing.tracingProgressFromRaw
import com.example.waterpipe.domain.tracing.NumberProgress
import com.example.waterpipe.domain.tracing.numberProgressFromRaw
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "waterpipe")

/** Persists progress and settings (SPEC §8). Missing or corrupt data falls back to defaults. */
class SettingsStore(context: Context) {
    private val store = context.applicationContext.dataStore

    private object Keys {
        val completed = stringSetPreferencesKey("completed")
        val music = booleanPreferencesKey("music")
        val sfx = booleanPreferencesKey("sfx")
        val voice = booleanPreferencesKey("voice")
        val seenTutorial = booleanPreferencesKey("seenTutorial")
        // tracing game: separate keys, never shared with the pipe game (see StoreKeys)
        val traceCompleted = stringSetPreferencesKey("letter_completed")
        val traceSeenTutorial = booleanPreferencesKey("letter_seen_tutorial")
        val traceDifficulty = intPreferencesKey("letter_difficulty")
        val wordCompleted = stringSetPreferencesKey("word_completed")
        val numberCompleted = stringSetPreferencesKey("number_completed")
        val formsUnlocked = stringSetPreferencesKey("forms_unlocked")
    }

    val progress: Flow<Progress> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p -> progressFromRaw(p[Keys.completed], p[Keys.music], p[Keys.sfx], p[Keys.voice], p[Keys.seenTutorial]) }

    val tracing: Flow<TracingProgress> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p -> tracingProgressFromRaw(p[Keys.traceCompleted], p[Keys.traceSeenTutorial], p[Keys.traceDifficulty]) }

    val words: Flow<WordProgress> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p -> wordProgressFromRaw(p[Keys.wordCompleted]) }

    val numbers: Flow<NumberProgress> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p -> numberProgressFromRaw(p[Keys.numberCompleted]) }

    suspend fun saveNumbers(p: NumberProgress) {
        store.edit { it[Keys.numberCompleted] = p.completed.map(Int::toString).toSet() }
    }

    val forms: Flow<Set<String>> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p -> p[Keys.formsUnlocked] ?: emptySet() }

    suspend fun saveForms(s: Set<String>) { store.edit { it[Keys.formsUnlocked] = s } }

    suspend fun saveWords(p: WordProgress) {
        store.edit { it[Keys.wordCompleted] = p.completed.map(Int::toString).toSet() }
    }

    suspend fun saveTracing(p: TracingProgress) {
        store.edit {
            it[Keys.traceCompleted] = p.completed.map(Int::toString).toSet()
            it[Keys.traceSeenTutorial] = p.seenTutorial
            it[Keys.traceDifficulty] = p.difficulty.ordinal
        }
    }

    suspend fun save(p: Progress) {
        store.edit {
            it[Keys.completed] = p.completed.map(Int::toString).toSet()
            it[Keys.music] = p.music
            it[Keys.sfx] = p.sfx
            it[Keys.voice] = p.voice
            it[Keys.seenTutorial] = p.seenTutorial
        }
    }
}
