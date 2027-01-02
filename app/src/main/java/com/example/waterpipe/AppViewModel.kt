package com.example.waterpipe

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.waterpipe.audio.Music
import com.example.waterpipe.audio.Sfx
import com.example.waterpipe.audio.Voice
import com.example.waterpipe.data.SettingsStore
import com.example.waterpipe.domain.Level
import com.example.waterpipe.domain.LevelRepository
import com.example.waterpipe.domain.Progress
import com.example.waterpipe.domain.tracing.Letter
import com.example.waterpipe.domain.tracing.Letters
import com.example.waterpipe.domain.tracing.TraceLevel
import com.example.waterpipe.domain.tracing.TraceDifficulty
import com.example.waterpipe.domain.tracing.TracingProgress
import com.example.waterpipe.domain.tracing.WordBank
import com.example.waterpipe.domain.tracing.WordProgress
import com.example.waterpipe.domain.tracing.toLetter
import com.example.waterpipe.domain.tracing.RoundState
import com.example.waterpipe.domain.tracing.WordRounds
import com.example.waterpipe.domain.tracing.pickWeighted
import com.example.waterpipe.ui.art.MonsterKind
import com.example.waterpipe.ui.art.rarityWeight
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SettingsStore(app)
    val levels: List<Level> = app.assets.open("levels.json").bufferedReader(Charsets.UTF_8).use { LevelRepository.parse(it.readText()) }

    val sfx = Sfx()
    val voice = Voice(app)
    val music = Music()

    private val _progress = MutableStateFlow(Progress())
    val progress: StateFlow<Progress> = _progress.asStateFlow()
    private val _tracing = MutableStateFlow(TracingProgress())
    val tracing: StateFlow<TracingProgress> = _tracing.asStateFlow()
    private val _words = MutableStateFlow(WordProgress())
    val words: StateFlow<WordProgress> = _words.asStateFlow()
    private val _numbers = MutableStateFlow(com.example.waterpipe.domain.tracing.NumberProgress())
    val numbers: StateFlow<com.example.waterpipe.domain.tracing.NumberProgress> = _numbers.asStateFlow()
    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()
    private val _forms = MutableStateFlow<Set<String>>(emptySet())
    /** Monster forms the hero has already become (by enum name). */
    val forms: StateFlow<Set<String>> = _forms.asStateFlow()

    init {
        viewModelScope.launch {
            combine(store.progress, store.tracing, store.numbers) { pipe, trace, numbers -> Triple(pipe, trace, numbers) }.collect { (pipe, trace, numbers) ->
                _progress.value = pipe
                _tracing.value = trace
                _numbers.value = numbers
                apply(pipe)
                _loaded.value = true
            }
        }
    }

    init {
        viewModelScope.launch { store.words.collect { _words.value = it } }
        viewModelScope.launch { store.forms.collect { _forms.value = it } }
    }

    /** The 5-word chapter in progress (null when a single word is opened from the list). */
    var round: RoundState? = null
        private set
    private val recentWords = ArrayDeque<Int>()
    /** Form the hero wears for the current chapter (won from the last mystery fruit). */
    var form: MonsterKind? = null
        private set

    /** Starts a new random chapter and returns the first word id. [theme] null = every theme. */
    fun startRound(theme: Int?): Int {
        val ids = WordRounds.pick(theme, _words.value.completed, recentWords, kotlin.random.Random.Default)
        round = RoundState(ids)
        return ids.first()
    }
    fun roundFailed() { round = round?.fail() }
    /** Moves to the next word; returns it, or null when the chapter is finished. */
    fun roundNext(): Int? {
        val r = round?.advance() ?: return null
        round = r
        if (!r.done) return r.current
        r.ids.forEach { recentWords.addLast(it) }
        while (recentWords.size > 15) recentWords.removeFirst()
        form = null
        return null
    }
    fun roundPerfect(): Boolean = round?.perfect == true
    fun endRound() { round = null }

    /** Rolls the mystery fruit: rarer monsters are less likely. The result is kept for the next chapter. */
    fun rollForm(): MonsterKind {
        val k = pickWeighted(com.example.waterpipe.ui.art.legacyRewardPool, { it.rarityWeight }, kotlin.random.Random.Default)
        form = k
        val next = _forms.value + k.name
        _forms.value = next
        viewModelScope.launch { store.saveForms(next) }
        return k
    }

    fun wordLetter(id: Int): Letter = WordBank.byId(id).toLetter()
    fun completeWord(id: Int) {
        val next = _words.value.complete(id)
        _words.value = next
        viewModelScope.launch { store.saveWords(next) }
    }

    fun completeNumber(n: Int) {
        val next = _numbers.value.complete(n)
        _numbers.value = next
        viewModelScope.launch { store.saveNumbers(next) }
    }

    private fun apply(p: Progress) {
        sfx.enabled = p.sfx
        voice.enabled = p.voice
        music.setEnabled(p.music)
    }

    private fun update(change: (Progress) -> Progress) {
        val next = change(_progress.value)
        _progress.value = next
        apply(next)
        viewModelScope.launch { store.save(next) }
    }

    fun level(id: Int): Level = levels.first { it.id == id }
    fun completeLevel(id: Int) = update { it.complete(id) }
    fun setMusic(on: Boolean) = update { it.copy(music = on) }
    fun setSfx(on: Boolean) = update { it.copy(sfx = on) }
    fun setVoice(on: Boolean) = update { it.copy(voice = on) }
    fun markTutorialSeen() = update { it.copy(seenTutorial = true) }
    fun clearProgress() {
        com.example.waterpipe.data.RailStore(getApplication(), MonsterKind.entries.map { it.name }.toSet()).clear()
        com.example.waterpipe.data.BattleStore(getApplication(), MonsterKind.entries.map { it.name }.toSet()).clearAll()
        update { it.clearProgress() }
        updateTracing { it.clearProgress() }
        _words.value = _words.value.clearProgress()
        _numbers.value = com.example.waterpipe.domain.tracing.NumberProgress()
        _forms.value = emptySet(); form = null; round = null
        viewModelScope.launch { store.saveForms(emptySet()) }
        viewModelScope.launch { store.saveWords(_words.value) }
        viewModelScope.launch { store.saveNumbers(_numbers.value) }
    }

    private fun updateTracing(change: (TracingProgress) -> TracingProgress) {
        val next = change(_tracing.value)
        _tracing.value = next
        viewModelScope.launch { store.saveTracing(next) }
    }

    fun letter(id: Int): Letter = Letters.byId(id)
    fun completeTrace(id: Int) = updateTracing { it.complete(id) }

    /** Letters traced cleanly in a row (kept in memory: resets on a mistake or when the app restarts). */
    var traceStreak: Int = 0
        private set
    fun traceWon() { traceStreak++ }
    fun traceFailed() { traceStreak = 0 }
    fun setTraceDifficulty(d: TraceDifficulty) = updateTracing { it.copy(difficulty = d) }
    fun markTraceTutorialSeen() = updateTracing { it.copy(seenTutorial = true) }

    /** The in-game sound button mutes or restores music and effects together. */
    fun toggleSound() = update {
        val on = !(it.sfx || it.music)
        it.copy(sfx = on, music = on)
    }

    override fun onCleared() {
        music.release()
        sfx.release()
        voice.release()
    }
}
