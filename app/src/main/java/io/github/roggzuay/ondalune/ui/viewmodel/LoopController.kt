package io.github.roggzuay.ondalune.ui.viewmodel

import android.content.SharedPreferences
import android.os.SystemClock
import io.github.roggzuay.ondalune.audio.LoopState
import io.github.roggzuay.ondalune.audio.MomentPlayer
import io.github.roggzuay.ondalune.audio.beatsToMs
import io.github.roggzuay.ondalune.data.local.OndaluneDao
import io.github.roggzuay.ondalune.data.model.RememberedLoop
import io.github.roggzuay.ondalune.data.model.SongFeatures
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.model.asMoments
import io.github.roggzuay.ondalune.data.model.forgetRememberedLoop
import io.github.roggzuay.ondalune.data.model.rememberLoopWithinCap
import io.github.roggzuay.ondalune.data.recipe.Moment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.roundToLong

data class LoopSettings(val beats: Float = 4f, val seconds: Float = 2f, val repeats: Int = 4)

data class LoopUi(
    val available: Boolean = false,
    val running: LoopState? = null,
    val tempoBpm: Float? = null,
    val settings: LoopSettings = LoopSettings(),
    /** The stretch on the Loop card's bar: the loop last started or chosen there. */
    val startMs: Long = 0L,
    val lengthMs: Long = 0L,
    val remembered: Boolean = false,
    val message: String? = null
)

/** The small part of playback the Loop controls use; the app supplies its routed availability. */
interface LoopPlayback {
    val loopState: StateFlow<LoopState?>
    fun canLoop(): Boolean
    fun isPlaying(): Boolean
    fun audiblePositionMs(): Long
    fun triggerLoop(startSongMs: Long, lengthMs: Long, repeats: Int): Boolean
    /** Goes to [startSongMs], anywhere in the song, and loops from there. */
    fun loopAt(startSongMs: Long, lengthMs: Long, repeats: Int): Boolean
    fun rearmLoop(lengthMs: Long, repeats: Int)
    fun stopLoop()
    fun scheduleLoops(loops: List<Moment.Loop>)
}

class LoopController(
    private val prefs: SharedPreferences,
    private val dao: OndaluneDao,
    private val scope: CoroutineScope,
    private val engine: LoopPlayback,
    private val currentTrack: () -> SubsonicTrack?,
    private val features: () -> SongFeatures? = { null }
) {
    private val beats = listOf(1f, 2f, 4f, 8f, 16f)
    private val seconds = listOf(.5f, 1f, 2f, 4f, 8f)
    private val _ui = MutableStateFlow(LoopUi(settings = LoopSettings(
        prefs.getFloat("cfg_loop_beats", 4f).takeIf { it in beats } ?: 4f,
        prefs.getFloat("cfg_loop_seconds", 2f).takeIf { it in seconds } ?: 2f,
        prefs.getInt("cfg_loop_repeats", 4).coerceIn(2, 16))))
    val ui: StateFlow<LoopUi> = _ui.asStateFlow()
    private data class Press(val track: Pair<Long, String>, val at: Long, val position: Long)
    private var pendingPress: Press? = null
    private var generation = 0L
    private var selected: LoopState? = null
    private var remembered = emptyList<RememberedLoop>()
    private var recipeLoops = emptyList<Moment.Loop>()
    private val writes = Mutex()
    private var moving: Job? = null
    /** Start of the remembered loop being moved on the bar; it's saved at its new place once it settles. */
    private var movedFrom: Long? = null

    init {
        scope.launch { engine.loopState.collect { refresh() } }
        refresh()
    }

    fun refresh() {
        val track = currentTrack()
        val running = engine.loopState.value
        // While the bar is moving it, the loop still running may be the one before.
        if (running != null && moving?.isActive != true) selected = running
        val tempo = track?.bpm?.takeIf { it > 0 }?.toFloat()
            ?: features()?.bpm?.takeIf { it.isFinite() && it > 0f }
        val settings = _ui.value.settings
        val playableBeats = if (tempo != null && beatsToMs(settings.beats, tempo) < MomentPlayer.MinLoopMs)
            beats.firstOrNull { beatsToMs(it, tempo) >= MomentPlayer.MinLoopMs } ?: settings.beats
            else settings.beats
        _ui.value = _ui.value.copy(available = track != null && engine.canLoop() && engine.isPlaying(),
            running = running, tempoBpm = tempo, settings = settings.copy(beats = playableBeats),
            startMs = selected?.startSongMs ?: 0L,
            lengthMs = running?.lengthMs ?: tempo?.let { beatsToMs(playableBeats, it) } ?: (settings.seconds * 1000).roundToLong(),
            remembered = movedFrom != null ||
                selected?.let { loop -> remembered.any { it.atMs == loop.startSongMs } } == true)
    }

    /**
     * Moves the loop to start at [startMs], heard at once. Dragging sends many of these: the bar
     * follows each one, while the engine gets the newest every [MoveEveryMs], and always the last.
     */
    fun moveTo(startMs: Long) {
        if (currentTrack() == null || !engine.canLoop() || !engine.isPlaying()) return
        if (_ui.value.remembered && movedFrom == null) movedFrom = selected?.startSongMs
        selected = LoopState(startMs.coerceAtLeast(0L), lengthMs(), _ui.value.settings.repeats, 1)
        _ui.value = _ui.value.copy(startMs = selected!!.startSongMs, message = null)
        if (moving?.isActive == true) return
        moving = scope.launch {
            do {
                val wanted = selected ?: break
                engine.loopAt(wanted.startSongMs, wanted.lengthMs, wanted.repeats)
                refresh()
                delay(MoveEveryMs)
            } while (selected != wanted)
            if (movedFrom != null) setRemember(true)
        }
    }

    /**
     * Loops from where the song is heard now, less [ReactionMs] for ear and finger, so a tap on a
     * part's first beat catches that beat. A remembered loop moves here.
     */
    fun loopHere(): Boolean {
        refresh()
        if (currentTrack() == null || !_ui.value.available) return false
        moving?.cancel()
        if (_ui.value.remembered && movedFrom == null) movedFrom = selected?.startSongMs
        val at = (engine.audiblePositionMs() - ReactionMs).coerceAtLeast(0L)
        val fired = engine.triggerLoop(at, lengthMs(), _ui.value.settings.repeats)
        if (fired) _ui.value = _ui.value.copy(message = null)
        refresh()
        if (fired && movedFrom != null) setRemember(true)
        return fired
    }

    private fun stopMoving() {
        moving?.cancel()
        moving = null
        movedFrom = null
    }

    fun press(nowMs: Long = SystemClock.elapsedRealtime()) {
        refresh()
        pendingPress = currentTrack()?.let { Press(it.serverId to it.id, nowMs, engine.audiblePositionMs()) }
    }

    fun fire(nowMs: Long = SystemClock.elapsedRealtime()): Boolean {
        refresh()
        val track = currentTrack() ?: return false
        val press = pendingPress
        pendingPress = null
        if (!_ui.value.available) return false
        val at = if (press != null && press.track == (track.serverId to track.id) && nowMs - press.at in 0L..8000L)
            press.position else engine.audiblePositionMs()
        val fired = engine.triggerLoop(at, lengthMs(), _ui.value.settings.repeats)
        if (fired) _ui.value = _ui.value.copy(message = null)
        refresh()
        return fired
    }

    fun setLength(value: Float) {
        refresh()
        if (value !in (if (_ui.value.tempoBpm != null) beats else seconds)) return
        if (_ui.value.tempoBpm?.let { beatsToMs(value, it) < MomentPlayer.MinLoopMs } == true) return
        val old = _ui.value.settings
        _ui.value = _ui.value.copy(settings = if (_ui.value.tempoBpm != null) old.copy(beats = value) else old.copy(seconds = value))
        settingsChanged()
    }

    fun setRepeats(n: Int) {
        _ui.value = _ui.value.copy(settings = _ui.value.settings.copy(repeats = n.coerceIn(2, 16)))
        settingsChanged()
    }

    private fun settingsChanged() {
        val settings = _ui.value.settings
        prefs.edit().putFloat("cfg_loop_beats", settings.beats).putFloat("cfg_loop_seconds", settings.seconds)
            .putInt("cfg_loop_repeats", settings.repeats).apply()
        if (moving?.isActive == true) {
            selected = selected?.copy(lengthMs = lengthMs(), repeats = settings.repeats)
            refresh()
            return
        }
        val keep = _ui.value.remembered
        if (engine.loopState.value != null) {
            engine.rearmLoop(lengthMs(), settings.repeats)
            refresh()
            if (keep) setRemember(true)
        }
    }

    private fun lengthMs(): Long = _ui.value.tempoBpm?.let { beatsToMs(_ui.value.settings.beats, it) }
        ?: (_ui.value.settings.seconds * 1000).roundToLong()

    fun stop() {
        val save = movedFrom != null
        moving?.cancel()
        engine.stopLoop()
        if (save) setRemember(true)
        refresh()
    }

    fun setRemember(on: Boolean) {
        val track = currentTrack() ?: return
        val loop = engine.loopState.value?.takeIf { moving?.isActive != true } ?: selected ?: return
        val row = RememberedLoop(track.serverId, track.id, loop.startSongMs, loop.lengthMs, loop.repeats)
        val from = movedFrom
        movedFrom = null
        if (from != null && on) remembered = remembered.filterNot { it.atMs == from } + row
        val expected = generation
        scope.launch {
            writes.withLock {
                if (from != null && from != row.atMs) {
                    forgetRememberedLoop(dao, row.serverId, row.trackId, from)
                    if (generation == expected) recipeLoops = recipeLoops.filterNot { it.atMs == from }
                }
                val saved = if (on) rememberLoopWithinCap(dao, row) else {
                    // Also out of the song's own profile, which may carry a copy of it.
                    forgetRememberedLoop(dao, row.serverId, row.trackId, row.atMs)
                    true
                }
                if (generation != expected) return@withLock
                // The profile's copy may already be scheduled for this play: drop it here too,
                // or a seek back would still start the loop just forgotten.
                if (!on) recipeLoops = recipeLoops.filterNot { it.atMs == row.atMs }
                remembered = dao.rememberedLoops(track.serverId, track.id)
                schedule()
                _ui.value = _ui.value.copy(message = if (!saved) "This song already has 64 loops" else null)
                refresh()
            }
        }
    }

    /** Called for every start, including replaying the same track. Remember never applies a sound. */
    fun onTrackChanged() {
        generation++
        stopMoving()
        val expected = generation
        engine.stopLoop()
        pendingPress = null
        selected = null
        remembered = emptyList()
        recipeLoops = emptyList()
        _ui.value = _ui.value.copy(remembered = false, message = null)
        engine.scheduleLoops(emptyList())
        refresh()
        val track = currentTrack() ?: return
        scope.launch {
            val rows = dao.rememberedLoops(track.serverId, track.id)
            if (generation != expected) return@launch
            remembered = rows
            schedule()
            refresh()
        }
    }

    /** Applied profile/preset moments only; offered sounds must not start their loops. */
    fun setRecipeMoments(trackId: String, moments: List<Moment>) {
        if (currentTrack()?.id != trackId) return
        recipeLoops = moments.filterIsInstance<Moment.Loop>().mapNotNull { loop ->
            val length = loop.lengthMs ?: loop.lengthBeats?.let { beats -> _ui.value.tempoBpm?.let { beatsToMs(beats, it) } }
            length?.let { loop.copy(lengthMs = it, lengthBeats = null) }
        }
        schedule()
    }

    private fun schedule() {
        engine.scheduleLoops((remembered.asMoments().filterIsInstance<Moment.Loop>() + recipeLoops)
            .distinct().sortedBy { it.atMs })
    }

    companion object {
        /** How often a moving loop is started again: each is a seek, and shorter than the shortest loop. */
        const val MoveEveryMs = 200L

        /**
         * Taken off where Loop here is tapped: between hearing a beat and the finger landing is
         * usually 0.1-0.2 s, and one landing on the beat it saw coming is early, not late. The
         * arrows fix the rest.
         */
        const val ReactionMs = 100L
    }
}
