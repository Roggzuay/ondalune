package io.github.roggzuay.ondalune.data.lyrics

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.model.TrackLyricsResult
import io.github.roggzuay.ondalune.data.repository.OndaluneRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.TimeUnit

/** How far the server's lyrics have been collected, for the row in Settings. */
data class LyricIndexProgress(
    /** Songs whose lyrics are now on this phone (the server's, for this server). */
    val saved: Int = 0,
    /** Songs still to ask about. */
    val remaining: Int = 0,
    val running: Boolean = false,
    /** A pass has run to the end at least once, so [saved] is the whole answer, not a start. */
    val finished: Boolean = false
)

/**
 * Asking your own server for the lyrics of songs nobody has played yet.
 *
 * Lyric search can only find words it has. Playing a song fetches its lyrics, so on a server
 * library the words of everything unplayed are missing. This walks the library and asks the
 * server for each one, saving them where [LyricsIndex] already looks.
 *
 * Only the server the library is showing is asked, and only when the user switched this on. It is
 * one request per song, so a pass is deliberately slow and resumable: a run takes [Budget] songs,
 * reports back, and WorkManager starts the next one.
 */
object ServerLyricsIndexer {
    /** The most songs one run will ask about, whatever time is left. */
    const val Budget = 5_000

    /**
     * How long one run keeps asking. WorkManager stops a worker at ten minutes; a run leaves
     * itself room to save what it has and report how much is left.
     */
    const val RunWindowMs = 8L * 60 * 1000

    /** A song the server had no lyrics for is asked about again after a month, not every pass. */
    const val RetryMissAfterMs = 30L * 24 * 60 * 60 * 1000

    /** Between requests, so a pass over thousands of songs doesn't read as a flood to the server. */
    const val PauseBetweenMs = 60L

    /** What one run did. [remaining] above 0 means there is more to ask about. */
    data class Run(val asked: Int, val saved: Int, val remaining: Int)

    /** The songs this pass still has to ask about, in library order. */
    fun pending(
        tracks: List<SubsonicTrack>,
        store: LyricsStore,
        now: Long = System.currentTimeMillis()
    ): List<SubsonicTrack> = tracks.filter { track ->
        if (track.syncedLyricsRaw.isNotBlank()) return@filter false
        val key = lyricsKey(track.serverId, track.id)
        if (store.hasServerCopy(key)) return@filter false
        // Lyrics the user picked or dismissed are their decision; don't go behind it.
        if (store.hasOverlay(key)) return@filter false
        val missed = store.serverMissAt(key) ?: return@filter true
        now - missed >= RetryMissAfterMs
    }

    /**
     * Asks for up to [budget] songs' lyrics. Saves what came back and marks what didn't, so the
     * next run carries on instead of starting over. The search index is told once, at the end.
     */
    suspend fun run(
        tracks: List<SubsonicTrack>,
        store: LyricsStore,
        budget: Int = Budget,
        now: () -> Long = System::currentTimeMillis,
        pause: suspend (Long) -> Unit = { delay(it) },
        /** True when this run is out of time and should leave the rest to the next one. */
        outOfTime: () -> Boolean = { false },
        onProgress: (saved: Int, remaining: Int) -> Unit = { _, _ -> },
        fetch: suspend (SubsonicTrack) -> TrackLyricsResult
    ): Run {
        val queue = pending(tracks, store, now())
        var asked = 0
        var saved = 0
        try {
            for (track in queue.take(budget)) {
                if (outOfTime()) break
                val key = lyricsKey(track.serverId, track.id)
                val result = try {
                    fetch(track)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // The server may be asleep or off the network: leave the song for the next run.
                    break
                }
                asked++
                if (result.quality() != LyricsQuality.NONE) {
                    store.saveServerCopy(key, result, notify = false)
                    saved++
                } else {
                    store.markServerMiss(key, now())
                }
                onProgress(saved, queue.size - asked)
                if (asked < budget) pause(PauseBetweenMs)
            }
        } finally {
            // Even a cancelled run leaves lyrics worth searching; one bump, never one per song.
            if (saved > 0) store.notifyChanged()
        }
        return Run(asked = asked, saved = saved, remaining = queue.size - asked)
    }
}

/** The pass itself: the active server's library, asked about in [ServerLyricsIndexer.Budget] steps. */
class LyricsIndexWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences("ondalune_prefs", Context.MODE_PRIVATE)
        if (!prefs.getBoolean(PREF_KEY, false)) return finish(Result.success(), remaining = 0)
        val repository = OndaluneRepository.from(applicationContext)
        val server = repository.activeServer()?.takeUnless { it.isDemoServer } ?: return finish(Result.success(), remaining = 0)
        val store = LyricsStore(applicationContext)
        progressState.value = progressState.value.copy(running = true)
        val startedAt = System.currentTimeMillis()
        val run = ServerLyricsIndexer.run(
            tracks = repository.tracksOf(server),
            store = store,
            outOfTime = { System.currentTimeMillis() - startedAt > ServerLyricsIndexer.RunWindowMs },
            onProgress = { saved, remaining ->
                progressState.value = LyricIndexProgress(saved = indexed(prefs) + saved, remaining = remaining, running = true)
            }
        ) { track -> repository.fetchLyricsResult(server, track) }
        prefs.edit().putInt(PREF_SAVED, indexed(prefs) + run.saved).apply()
        // Songs left over: either the run ran out of time or the server went quiet. Either way the
        // next attempt picks up where this one stopped, since saved lyrics are skipped.
        return finish(if (run.remaining > 0) Result.retry() else Result.success(), run.remaining)
    }

    private fun finish(result: Result, remaining: Int): Result {
        progressState.value = progressState.value.copy(
            remaining = remaining,
            running = false,
            finished = progressState.value.finished || remaining == 0
        )
        return result
    }

    companion object {
        const val PREF_KEY = "cfg_index_server_lyrics"
        private const val PREF_SAVED = "lyric_index_saved"
        private const val NAME = "ondalune-lyric-index"

        private val progressState = MutableStateFlow(LyricIndexProgress())

        /** How far the pass has got, for the Settings row. */
        val progress: StateFlow<LyricIndexProgress> = progressState.asStateFlow()

        private fun indexed(prefs: android.content.SharedPreferences) = prefs.getInt(PREF_SAVED, 0)

        /** Seeds the Settings row after a restart, when no run has happened in this process yet. */
        fun load(context: Context) {
            val prefs = context.getSharedPreferences("ondalune_prefs", Context.MODE_PRIVATE)
            if (progressState.value.saved == 0) progressState.value = progressState.value.copy(saved = indexed(prefs))
        }

        /**
         * Starts the pass, or stops it. Switching it off keeps the lyrics already saved: they are
         * also what a played song shows offline.
         */
        fun schedule(context: Context, enabled: Boolean) {
            // Absent only where Android's startup didn't run (unit tests); never stop the app for it.
            val work = runCatching { WorkManager.getInstance(context) }.getOrNull() ?: return
            if (!enabled) {
                work.cancelUniqueWork(NAME)
                progressState.value = progressState.value.copy(running = false)
                return
            }
            val request = OneTimeWorkRequestBuilder<LyricsIndexWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .setRequiresBatteryNotLow(true)
                        .build()
                )
                .setBackoffCriteria(BackoffPolicy.LINEAR, 5, TimeUnit.MINUTES)
                .build()
            // KEEP leaves a pass that is still working (or waiting to retry) alone; once one has
            // finished, opening the app starts a fresh pass, which is how songs added on the
            // server since last time get their lyrics.
            work.enqueueUniqueWork(NAME, ExistingWorkPolicy.KEEP, request)
        }
    }
}
