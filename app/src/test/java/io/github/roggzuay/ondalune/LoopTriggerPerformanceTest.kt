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
}
