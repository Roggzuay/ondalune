package io.github.roggzuay.ondalune

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.ui.viewmodel.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LoopTriggerPerformanceTest {
    @Test fun fireToEngineTriggerUnder30ms() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val db = Room.inMemoryDatabaseBuilder(app, OndaluneDatabase::class.java).build()
        val prefs = app.getSharedPreferences("loop_perf", Context.MODE_PRIVATE)
        val track = SubsonicTrack("one", 1, "Song", "Artist", "a", "Album", "al", 100, 320, "FLAC")
        var reached = 0L
        val playback = object : LoopPlayback by FakeLoopPlayback() {
            override fun triggerLoop(startSongMs: Long, lengthMs: Long, repeats: Int): Boolean {
                reached = System.nanoTime()
                return true
            }
        }
        try {
            val controller = LoopController(prefs, db.dao(), scope, playback, { track })
            repeat(20) { controller.press(0); assertTrue(controller.fire(500)) }
            val timings = List(20) {
                controller.press(0)
                val started = System.nanoTime()
                assertTrue(controller.fire(500))
                (reached - started) / 1_000_000.0
            }.sorted()
            val median = (timings[9] + timings[10]) / 2
            println("Loop choice → engine trigger median: $median ms (budget 30 ms)")
            assertTrue("Loop trigger median $median ms exceeds 30 ms", median <= 30.0)
        } finally { scope.cancel(); db.close() }
    }

    /** A drag sends one of these for every frame, so each must leave nearly all of the frame free. */
    @Test fun movingTheLoopUnder4ms() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val db = Room.inMemoryDatabaseBuilder(app, OndaluneDatabase::class.java).build()
        val prefs = app.getSharedPreferences("loop_move_perf", Context.MODE_PRIVATE)
        val track = SubsonicTrack("one", 1, "Song", "Artist", "a", "Album", "al", 100, 320, "FLAC")
        try {
            val controller = LoopController(prefs, db.dao(), scope, FakeLoopPlayback(), { track })
            repeat(200) { controller.moveTo(it * 10L) }
            val timings = List(200) {
                val started = System.nanoTime()
                controller.moveTo(5000 + it * 10L)
                (System.nanoTime() - started) / 1_000_000.0
            }.sorted()
            assertEquals(6990L, controller.ui.value.startMs)
            println("Loop move: median ${timings[100]} ms, p95 ${timings[190]} ms (budget 4 ms)")
            assertTrue("Loop move p95 ${timings[190]} ms exceeds 4 ms", timings[190] <= 4.0)
        } finally { scope.cancel(); db.close() }
    }

    @Test fun loopHereUnder4ms() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val db = Room.inMemoryDatabaseBuilder(app, OndaluneDatabase::class.java).build()
        val prefs = app.getSharedPreferences("loop_here_perf", Context.MODE_PRIVATE)
        val track = SubsonicTrack("one", 1, "Song", "Artist", "a", "Album", "al", 100, 320, "FLAC")
        try {
            val playback = FakeLoopPlayback()
            val controller = LoopController(prefs, db.dao(), scope, playback, { track })
            repeat(200) { playback.position = 1000L + it; controller.loopHere() }
            val timings = List(200) {
                playback.position = 50_000L + it
                val started = System.nanoTime()
                controller.loopHere()
                (System.nanoTime() - started) / 1_000_000.0
            }.sorted()
            assertEquals(50_199L - LoopController.ReactionMs, playback.fired!!.startSongMs)
            println("Loop here: median ${timings[100]} ms, p95 ${timings[190]} ms (budget 4 ms)")
            assertTrue("Loop here p95 ${timings[190]} ms exceeds 4 ms", timings[190] <= 4.0)
        } finally { scope.cancel(); db.close() }
    }
}
