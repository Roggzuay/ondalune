package io.github.roggzuay.ondalune

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.model.*
import io.github.roggzuay.ondalune.data.recipe.*
import io.github.roggzuay.ondalune.ui.viewmodel.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SoundShortcutsTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test fun isOnMatchesLabCards() {
        val off = RecipeSound()
        SoundShortcut.entries.forEach { assertFalse(off.isOn(it)) }
        for (shortcut in SoundShortcut.entries.filter { it != SoundShortcut.LOOP }) {
            assertTrue(off.withShortcutDefault(shortcut).isOn(shortcut))
        }
        assertFalse(off.copy(filter = FilterSettings(FilterMode.OFF, 1000f, .707f)).isOn(SoundShortcut.FILTER))
        assertEquals(off, off.withShortcutDefault(SoundShortcut.LOOP))
    }

    @Test fun withShortcutDefaultMatchesLabEnable() {
        assertEquals(FilterSettings(FilterMode.LOW_PASS, 1000f, .707f), RecipeSound().withShortcutDefault(SoundShortcut.FILTER).filter)
        assertEquals(EchoSettings(250f, null, .3f, .25f, false, 12000f), RecipeSound().withShortcutDefault(SoundShortcut.ECHO).echo)
        assertEquals(LofiSettings(12, 2, .3f), RecipeSound().withShortcutDefault(SoundShortcut.LOFI).lofi)
        assertEquals(.25f, RecipeSound().withShortcutDefault(SoundShortcut.PUNCH).punch)
    }

    @Test fun resetShortcutTouchesOnlyThatEffect() {
        val vm = OndaluneViewModel(app)
        val all = RecipeSound(filter = FilterSettings(FilterMode.HIGH_PASS, 200f, 1f),
            echo = EchoSettings(250f, null, .3f, .5f, false, 12000f),
            movement = MovementSettings(MovementKind.CHORUS, 1f, .5f, .5f, 0f),
            pan8d = AutoPanSettings(8f, .5f), width = 1.5f, warmth = .3f,
            lofi = LofiSettings(8, 2, .5f), punch = .5f)
        vm.sound.updateLiveSound { all }
        val before = vm.sound.liveSound.value
        vm.sound.resetShortcut(SoundShortcut.ECHO)
        assertEquals(before.copy(echo = null), vm.sound.liveSound.value)
        vm.sound.resetShortcut(SoundShortcut.LOOP)
        assertEquals(before.copy(echo = null), vm.sound.liveSound.value)
    }

    @Test fun resetAllFlattensEqAndEffectsAndKeepsSpeedPitchReverbAndCurves() {
        val vm = OndaluneViewModel(app)
        vm.sound.selectEqualizerPreset(EqualizerPreset.FLAT_STUDIO)
        vm.sound.updateBassDb(5f)
        vm.sound.updateTrebleDb(-4f)
        vm.sound.saveEqCurve("Kept")
        vm.sound.setPlaybackSpeed(.8f)
        vm.sound.setIndependentSemitones(3f)
        vm.sound.selectReverbPreset(ReverbPreset.STUDIO_ROOM)
        vm.sound.updateLiveSound { it.copy(vinyl = VinylMode.entries.last(), punch = .5f, lofi = LofiSettings(8, 2, .5f),
            echo = EchoSettings(250f, null, .3f, .5f, false, 12000f),
            filter = FilterSettings(FilterMode.LOW_PASS, 800f, 1f),
            movement = MovementSettings(MovementKind.CHORUS, 1f, .5f, .5f, 0f),
            pan8d = AutoPanSettings(8f, .5f), width = 1.5f, warmth = .4f) }
        vm.setCrossfeed(CrossfeedLevel.entries.last())
        vm.setVinylMode(VinylMode.entries.last())
        val snapshot = vm.sound.currentSnapshot()
        val curves = vm.sound.savedEqCurves.value
        vm.resetAllSound()
        val after = vm.sound.currentSnapshot()
        assertEquals(EqualizerPreset.FLAT_STUDIO, after.eqPreset)
        assertEquals(List(5) { 0f }, after.eqBandsDb)
        assertEquals(0f, after.bassDb)
        assertEquals(0f, after.trebleDb)
        assertEquals(RecipeSound(), after.effects)
        assertEquals(snapshot.speedPitch, after.speedPitch)
        assertEquals(snapshot.reverb, after.reverb)
        assertEquals(curves, vm.sound.savedEqCurves.value)
        assertEquals(CrossfeedLevel.OFF, vm.settings.customization.value.crossfeed)
        assertEquals(VinylMode.OFF, vm.settings.customization.value.vinylMode)
        assertNull(vm.audioEngine.loopState.value)
        val prefs = app.getSharedPreferences("ondalune_prefs", Context.MODE_PRIVATE)
        assertEquals("0.0,0.0,0.0,0.0,0.0", prefs.getString("eq_bands", ""))
    }
}
