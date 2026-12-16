package io.github.roggzuay.ondalune

import android.app.Activity
import android.app.Instrumentation.ActivityResult
import android.content.Context
import android.content.Intent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.local.ShareFileProvider
import io.github.roggzuay.ondalune.data.look.*
import io.github.roggzuay.ondalune.data.model.*
import io.github.roggzuay.ondalune.ui.screens.OndaluneLaunchIntroTracker
import io.github.roggzuay.ondalune.ui.viewmodel.*
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ThemesE2ETest {
    @get:Rule val compose = createEmptyComposeRule()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val prefs = context.getSharedPreferences("ondalune_prefs", Context.MODE_PRIVATE)
    private val dao = OndaluneDatabase.getInstance(context).dao()
    private val themeDir = File(context.filesDir, "themes")
    private val backupDir = File(context.cacheDir, "themes-e2e-original")
    private var previousPrefs: Map<String, *> = emptyMap<String, Any>()
    private var previousServer: SubsonicServerConfig? = null
    private var scenario: ActivityScenario<MainActivity>? = null
    private val server = SubsonicServerConfig(id = -996, name = "Theme E2E", baseUrl = "https://example.invalid", username = "", passwordOrToken = "", isDemoServer = true, isActive = true)
    @Before fun setup() = runBlocking {
        previousPrefs = prefs.all.toMap(); previousServer = dao.getActiveServer()
        backupDir.deleteRecursively(); if (themeDir.exists()) themeDir.copyRecursively(backupDir)
        themeDir.deleteRecursively()
        dao.insertServer(server); dao.setActiveServer(server.id)
        prefs.edit().putBoolean("onboarding_completed", true).putString("whats_new_seen", guideVersion).putBoolean("intro_home_learns_seen", true)
            .putBoolean("intro_lyric_search_seen", true).putBoolean("cfg_initialized", true).putBoolean("cfg_seen_dock_intro", true)
            .remove("cfg_active_theme").remove("cfg_previous_look").remove("cfg_previous_active").commit()
        OndaluneLaunchIntroTracker.markCompleted()
        if (android.os.Build.VERSION.SDK_INT >= 33) instrumentation.uiAutomation.grantRuntimePermission(context.packageName, android.Manifest.permission.POST_NOTIFICATIONS)
    }
    @After fun restore() = runBlocking<Unit> {
        scenario?.close()
        dao.updateServer(server.copy(isDemoServer = false, isActive = false)); dao.deleteServer(server.id)
        previousServer?.let { dao.setActiveServer(it.id) }
        themeDir.deleteRecursively(); if (backupDir.exists()) { backupDir.copyRecursively(themeDir); backupDir.deleteRecursively() }
        prefs.edit().clear().apply {
            previousPrefs.forEach { (key, value) -> when (value) {
                is Boolean -> putBoolean(key, value); is String -> putString(key, value); is Int -> putInt(key, value)
                is Long -> putLong(key, value); is Float -> putFloat(key, value)
                is Set<*> -> putStringSet(key, value.filterIsInstance<String>().toSet())
            } }
        }.commit()
    }
    private fun tap(tag: String) { compose.onNodeWithTag(tag).performScrollTo().performSemanticsAction(SemanticsActions.OnClick); compose.waitForIdle() }
    private fun launch(intent: Intent? = null) {
        scenario = if (intent == null) ActivityScenario.launch(MainActivity::class.java) else ActivityScenario.launch(intent)
        scenario!!.onActivity { ViewModelProvider(it)[PlayerLease::class.java].player.apply { audioEngine.pausePlayback(); settings.reload() } }
    }
    private fun appearance() {
        compose.waitUntil(60_000) { compose.onAllNodesWithTag("top_bar_settings_button").fetchSemanticsNodes(false).isNotEmpty() }
        compose.onNodeWithTag("top_bar_settings_button").performClick(); compose.waitForIdle()
        if (compose.onAllNodesWithTag("themes_panel").fetchSemanticsNodes(false).isEmpty()) tap("settings_section_appearance")
        compose.onNodeWithTag("themes_panel").assertExists()
    }
    @Test fun applyBuiltInUndoSaveShareAndRecreate() {
        launch(); appearance()
        val before = SettingsStore(prefs).customization.value
        tap("theme_card_builtin:atomic")
        assertEquals(HeroLayout.ORBIT, SettingsStore(prefs).customization.value.heroLayout)
        tap("theme_undo"); assertEquals(before, SettingsStore(prefs).customization.value)
        compose.onNodeWithTag("theme_cards").performScrollToNode(hasTestTag("theme_save"))
        tap("theme_save")
        compose.onNodeWithTag("look_name").performTextInput("Mine")
        compose.onNodeWithTag("look_save_confirm").performClick(); compose.waitForIdle()
        val saved = LookRepository(themeDir).list().single(); assertEquals("Mine", saved.name)
        scenario!!.recreate(); compose.waitForIdle()
        if (compose.onAllNodesWithTag("themes_panel").fetchSemanticsNodes(false).isEmpty()) appearance()
        compose.onNodeWithTag("theme_cards").performScrollToNode(hasTestTag("theme_menu_${saved.id}"))
        tap("theme_menu_${saved.id}")
        Intents.init()
        try {
            Intents.intending(hasAction(Intent.ACTION_CHOOSER)).respondWith(ActivityResult(Activity.RESULT_CANCELED, null))
            compose.onNodeWithText("Share", useUnmergedTree = true).performClick(); compose.waitForIdle()
            val chooser = Intents.getIntents().last { it.action == Intent.ACTION_CHOOSER }
            val send = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
            assertEquals(Intent.ACTION_SEND, send.action); assertEquals("application/json", send.type)
            assertTrue(LookCodec.decode(send.getStringExtra(Intent.EXTRA_TEXT)!!) is LookResult.Ok)
        } finally { Intents.release() }
    }
    private fun openFixture(name: String) {
        val file = File(context.cacheDir, "shared/themes/e2e.ondalune-theme.json").apply {
            parentFile!!.mkdirs(); writeBytes(instrumentation.context.assets.open("themes/$name").use { it.readBytes() })
        }
        val uri = ShareFileProvider.uriFor(context, file)
        launch(Intent(context, MainActivity::class.java).setAction(Intent.ACTION_VIEW).setDataAndType(uri, "application/json").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }
    @Test fun openWithTrySaveApplyPersistsGapsAndNewIdentity() {
        openFixture("full.json")
        compose.waitUntil(60_000) { compose.onAllNodesWithText("Save and apply").fetchSemanticsNodes(false).isNotEmpty() }
        scenario!!.recreate()
        compose.waitUntil(20_000) { compose.onAllNodesWithText("Save and apply").fetchSemanticsNodes(false).isNotEmpty() }
        compose.onNodeWithText("Try").performScrollTo().performClick()
        assertTrue(LookRepository(themeDir).list().isEmpty()); assertFalse(prefs.contains("cfg_active_theme"))
        compose.onNodeWithText("Save and apply").performScrollTo().performClick(); compose.waitForIdle()
        val saved = LookRepository(themeDir).list().single()
        assertNotEquals("11111111-1111-4111-8111-111111111111", saved.id)
        assertEquals(saved.id, prefs.getString("cfg_active_theme", null))
        assertEquals(saved.navigation!!.buttons, SettingsStore(prefs).customization.value.navigationLayout)
        assertEquals("artists", SettingsStore(prefs).customization.value.navigationLayout.ids.first())
        scenario!!.recreate(); compose.waitForIdle()
        assertEquals(saved.navigation!!.buttons, SettingsStore(prefs).customization.value.navigationLayout)
    }
    @Test fun invalidFileShowsNamedErrorAndDoesNotChangeSettings() {
        val before = SettingsStore(prefs).customization.value
        openFixture("seed-short.json")
        compose.waitUntil(60_000) { compose.onAllNodesWithText("colors.seed:", substring = true).fetchSemanticsNodes(false).isNotEmpty() }
        compose.onNodeWithText("Save and apply").assertDoesNotExist()
        assertEquals(before, SettingsStore(prefs).customization.value); assertTrue(LookRepository(themeDir).list().isEmpty())
    }    @Test fun filePickerSaveExportCopyRenameAndDelete() {
        launch(); appearance()
        val before = SettingsStore(prefs).customization.value
        val input = File(context.cacheDir, "shared/themes/picker.ondalune-theme.json").apply {
            parentFile!!.mkdirs(); writeBytes(instrumentation.context.assets.open("themes/full.json").use { it.readBytes() })
        }
        val output = File(context.cacheDir, "shared/themes/exported.ondalune-theme.json").apply { writeText("") }
        Intents.init()
        try {
            Intents.intending(hasAction(Intent.ACTION_OPEN_DOCUMENT)).respondWith(ActivityResult(Activity.RESULT_OK,
                Intent().setDataAndType(ShareFileProvider.uriFor(context, input), "application/octet-stream").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)))
            Intents.intending(hasAction(Intent.ACTION_CREATE_DOCUMENT)).respondWith(ActivityResult(Activity.RESULT_OK,
                Intent().setData(ShareFileProvider.uriFor(context, output)).addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)))
            compose.onNodeWithText("Import ▾").performScrollTo().performClick()
            compose.onNodeWithText("From file").performClick()
            compose.waitUntil(20_000) { compose.onAllNodesWithText("Save and apply").fetchSemanticsNodes(false).isNotEmpty() }
            compose.onNodeWithText("Save", useUnmergedTree = true).performScrollTo().performClick(); compose.waitForIdle()
            val saved = LookRepository(themeDir).list().single()
            assertEquals(before, SettingsStore(prefs).customization.value)
            fun menu() {
                compose.onNodeWithTag("theme_cards").performScrollToNode(hasTestTag("theme_menu_${saved.id}"))
                tap("theme_menu_${saved.id}")
            }
            menu(); compose.onNodeWithText("Export to file").performClick()
            compose.waitUntil(20_000) { output.length() > 0 }
            assertEquals(LookResult.Ok(saved), LookCodec.decode(output.readText()))
            clearSystemDialogs()
            menu(); compose.onNodeWithText("Copy as text").performClick(); compose.waitForIdle()
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            // Only the app in front may read it, and the menu's own window is still handing that back.
            compose.waitUntil(10_000) { clipboard.primaryClip != null }
            assertEquals(LookResult.Ok(saved), LookCodec.decode(clipboard.primaryClip!!.getItemAt(0).coerceToText(context).toString()))
            menu(); compose.onNodeWithText("Rename").performClick()
            compose.onNodeWithTag("look_name").performTextReplacement("Renamed")
            compose.onNodeWithTag("look_save_confirm").performClick(); compose.waitForIdle()
            assertEquals("Renamed", LookRepository(themeDir).get(saved.id)!!.name)
            menu(); compose.onNodeWithText("Delete", useUnmergedTree = true).performClick()
            compose.onNodeWithText("Delete", useUnmergedTree = true).performClick(); compose.waitForIdle()
            assertTrue(LookRepository(themeDir).list().isEmpty())
            assertEquals(before, SettingsStore(prefs).customization.value)
        } finally { Intents.release() }
    }
    @Test fun themeTapReachesFirstDrawWithinConfirmedBudget() {
        launch(); appearance()
        lateinit var decor: android.view.View
        scenario!!.onActivity { decor = it.window.decorView }
        val frame = java.util.concurrent.CountDownLatch(1)
        var elapsedMs = Double.NaN
        var appliedMs = Double.NaN
        compose.onNodeWithTag("theme_card_builtin:atomic").performSemanticsAction(SemanticsActions.OnClick) { click ->
            val start = android.os.SystemClock.elapsedRealtimeNanos()
            val listener = object : android.view.ViewTreeObserver.OnDrawListener {
                override fun onDraw() {
                    if (elapsedMs.isNaN()) {
                        elapsedMs = (android.os.SystemClock.elapsedRealtimeNanos() - start) / 1_000_000.0
                        decor.post { decor.viewTreeObserver.removeOnDrawListener(this); frame.countDown() }
                    }
                }
            }
            decor.viewTreeObserver.addOnDrawListener(listener)
            assertTrue(click())
            appliedMs = (android.os.SystemClock.elapsedRealtimeNanos() - start) / 1_000_000.0
            decor.invalidate()
        }
        assertTrue("No frame after theme tap", frame.await(10, java.util.concurrent.TimeUnit.SECONDS))
        android.util.Log.i("ThemesE2E", "theme tap appliedMs=$appliedMs firstDrawMs=$elapsedMs budgetMs=100.0")
        println("theme tap firstDrawMs=$elapsedMs budgetMs=100.0")
        assertEquals("builtin:atomic", prefs.getString("cfg_active_theme", null))
        assertEquals(HeroLayout.ORBIT, SettingsStore(prefs).customization.value.heroLayout)
        assertTrue("theme tap firstDrawMs=$elapsedMs exceeds confirmed 100 ms", elapsedMs <= 100.0)
    }

}
