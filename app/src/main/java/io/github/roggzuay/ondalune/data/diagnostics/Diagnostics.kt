package io.github.roggzuay.ondalune.data.diagnostics

import android.content.Context
import android.net.Uri
import android.os.Build
import android.util.Log
import io.github.roggzuay.ondalune.BuildConfig
import io.github.roggzuay.ondalune.data.local.OndaluneCredentialSecurity
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.ytm.YouTubeMusic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Bug reports without tracking: nothing here sends anything anywhere. A crash is written to a file
 * on the phone; a report is a text file the user reads and shares themselves, with every address,
 * name, password, token and cookie taken out first.
 */
object Diagnostics {
    private const val TAG = "Ondalune"
    private const val CRASH_FILE = "last_crash.txt"
    private const val PREVIOUS_CRASH_FILE = "previous_crash.txt"
    const val REPO = "Roggzuay/ondalune"
    const val ISSUES_URL = "https://github.com/$REPO/issues"

    /** Which Ondalune this is, as the issue form asks for it. */
    val buildKind: String
        get() = when {
            BuildConfig.PLAY_STORE -> "Google Play"
            !BuildConfig.SELF_UPDATE -> "F-Droid"
            else -> "GitHub"
        }

    private fun dir(context: Context) = File(context.filesDir, "diagnostics").apply { mkdirs() }

    /**
     * Writes an uncaught crash to a file before the app dies, then lets the previous handler (Android's,
     * which closes the app) run as before. Installed once, from the Application.
     */
    fun installCrashHandler(context: Context) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        if (previous is CrashWriter) return
        Thread.setDefaultUncaughtExceptionHandler(CrashWriter(app, previous))
    }

    private class CrashWriter(
        private val context: Context,
        private val previous: Thread.UncaughtExceptionHandler?
    ) : Thread.UncaughtExceptionHandler {
        override fun uncaughtException(thread: Thread, error: Throwable) {
            runCatching { writeCrash(context, thread, error) }
            previous?.uncaughtException(thread, error)
        }
    }

    internal fun writeCrash(context: Context, thread: Thread, error: Throwable) {
        val trace = StringWriter().also { error.printStackTrace(PrintWriter(it)) }.toString()
        File(dir(context), CRASH_FILE).writeText(
            "Crashed ${timestamp()} on thread \"${thread.name}\"\n" +
                "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})\n\n" + trace.take(64_000)
        )
    }

    /** The crash from the last run that hasn't been reported or dismissed yet. */
    fun pendingCrash(context: Context): String? =
        File(dir(context), CRASH_FILE).takeIf { it.isFile }?.let { runCatching { it.readText() }.getOrNull() }

    /**
     * Stops asking about the crash, but keeps it (as the previous crash) so a report made later
     * from Settings still holds it.
     */
    fun dismissCrash(context: Context) {
        val d = dir(context)
        File(d, CRASH_FILE).takeIf { it.isFile }?.let { crash ->
            val kept = File(d, PREVIOUS_CRASH_FILE)
            kept.delete()
            if (!crash.renameTo(kept)) crash.delete()
        }
    }

    private fun lastCrash(context: Context): String? = pendingCrash(context)
        ?: File(dir(context), PREVIOUS_CRASH_FILE).takeIf { it.isFile }?.let { runCatching { it.readText() }.getOrNull() }

    /** A problem worth seeing in a report: goes to this app's own log, which the report collects. */
    fun note(where: String, message: String, error: Throwable? = null) {
        runCatching { Log.w(TAG, "$where: $message", error) }
    }

    /** Device and build lines, with nothing that identifies the user. */
    fun summary(sourceKinds: Collection<String>): String = buildString {
        appendLine("Ondalune ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}), $buildKind")
        appendLine("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine("Device ${Build.MANUFACTURER} ${Build.MODEL}")
        if (sourceKinds.isNotEmpty()) appendLine("Sources: ${sourceKinds.sorted().joinToString()}")
    }

    /**
     * Writes a report to share: the build, the last crash and the app's recent log, all through
     * [Redactor] with this phone's own server addresses, user names and passwords added to what it
     * removes. Returns the file, which lives in the cache and is replaced by the next report.
     */
    suspend fun writeReport(context: Context, log: String? = null): File = withContext(Dispatchers.IO) {
        // One row at a time: a row that can't be decrypted still gives its address and name.
        val servers = runCatching {
            OndaluneDatabase.getInstance(context).dao().getAllServersOnce().filterNot { it.isDemoServer }
        }.getOrDefault(emptyList()).map { row -> runCatching { OndaluneCredentialSecurity.decryptServerConfig(row) }.getOrDefault(row) }
        val secrets = servers.flatMap { s ->
            // YouTube Music's address and placeholder user name are public; its secret is the cookie
            // jar, removed whole and cookie by cookie, so one logged alone goes too.
            if (s.sourceType == io.github.roggzuay.ondalune.data.model.SourceType.YOUTUBE_MUSIC.name) Redactor.cookieValues(s.passwordOrToken) + s.passwordOrToken
            else listOfNotNull(s.baseUrl.trimEnd('/'), Uri.parse(s.baseUrl).host, s.name, s.username, s.passwordOrToken, s.remoteUserId)
        }
        val raw = buildString {
            appendLine("Ondalune diagnostic report, ${timestamp()}")
            appendLine("Read it before sharing: addresses, names, passwords, tokens and cookies are removed.")
            appendLine()
            append(summary(servers.map { it.sourceType }.toSet()))
            appendLine()
            appendLine("== Last crash ==")
            appendLine(lastCrash(context) ?: "None recorded.")
            appendLine()
            appendLine("== Recent log ==")
            appendLine(log ?: readOwnLog())
        }
        val out = File(context.cacheDir, "shared").apply { mkdirs() }.resolve("ondalune-report.txt")
        out.writeText(Redactor.clean(raw, secrets))
        out
    }

    /** The kinds of source in use (Subsonic, YouTube Music…), for the issue form. Never names or addresses. */
    suspend fun sourceKinds(context: Context): Set<String> = withContext(Dispatchers.IO) {
        runCatching {
            OndaluneDatabase.getInstance(context).dao().getAllServersOnce()
                .filterNot { it.isDemoServer }.map { it.sourceType }.toSet()
        }.getOrDefault(emptySet())
    }

    /**
     * The newest lines of this app's own log. Android shows an app only its own lines, so this
     * needs no permission and holds nothing from other apps.
     */
    private fun readOwnLog(lines: Int = 1500): String = runCatching {
        val process = ProcessBuilder("logcat", "-d", "-v", "threadtime", "-t", lines.toString())
            .redirectErrorStream(true)
            .start()
        val text = try {
            process.inputStream.bufferedReader().use { it.readText() }
        } finally {
            process.destroy()
        }
        text.ifBlank { "The log is empty." }
    }.getOrElse { "The log couldn't be read (${it.javaClass.simpleName})." }

    /**
     * GitHub's bug form, filled in with what can be known without asking. The field ids match
     * .github/ISSUE_TEMPLATE/bug_report.yml; GitHub fills only those, and only for its own form.
     */
    fun newIssueUrl(sourceKinds: Collection<String> = emptyList()): String {
        fun q(s: String) = Uri.encode(s)
        return "https://github.com/$REPO/issues/new?template=bug_report.yml" +
            "&version=${q("${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}), $buildKind")}" +
            "&device=${q("${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}")}" +
            if (sourceKinds.isEmpty()) "" else "&sources=${q(sourceKinds.sorted().joinToString())}"
    }

    private fun timestamp(): String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date())
}

/**
 * Takes personal and secret values out of log text: server addresses, user names, passwords and
 * tokens in Subsonic and Jellyfin requests, auth headers, Google's sign-in cookies and the signed
 * addresses YouTube streams from. What it can't recognise by shape it removes by value, from
 * the extra secrets (this phone's own servers).
 */
object Redactor {
    const val MARK = "<removed>"

    /** Hosts that say nothing about the user and help read a report. */
    private val publicHosts = setOf(
        "music.youtube.com", "www.youtube.com", "youtube.com", "youtubei.googleapis.com", "accounts.google.com",
        "lrclib.net", "github.com", "api.github.com", "objects.githubusercontent.com", "demo.navidrome.org"
    )

    private val header = Regex(
        """(?i)\b(authorization|proxy-authorization|cookie|set-cookie|x-emby-token|x-emby-authorization|x-mediabrowser-token|x-goog-authuser|x-goog-visitor-id|x-youtube-identity-token)(\s*[:=]\s*)[^\n]+"""
    )
    private val sapisidHash = Regex("""(?i)\b(SAPISID1PHASH|SAPISID3PHASH|SAPISIDHASH)\s+\S+""")
    private val bearer = Regex("""(?i)\b(bearer|mediabrowser)\s+[^\n]+""")
    private val cookie = Regex(
        """(?i)\b(__Secure-[\w-]+|__Host-[\w-]+|SAPISID|APISID|HSID|SSID|SID|SIDCC|LOGIN_INFO|PREF|VISITOR_INFO1_LIVE|VISITOR_PRIVACY_METADATA|YSC|NID|AEC|SOCS)=[^;\s"']+"""
    )
    private val url = Regex("""(?i)\b([a-z][a-z0-9+.-]*)://([^/\s"'<>?#]+)([^\s"'<>?#]*)(\?[^\s"'<>#]*)?""")
    private val secretParam = Regex(
        """(?i)(^|[?&;\s(,])(u|t|s|p|c|apikey|api_key|token|access_token|auth|key|sig|signature|lsig|ip|ei|pot|sid|sessionid|userid|username|user|password|pass|pw)=([^&\s"'<>,)]+)"""
    )
    private val email = Regex("""[\w.+-]+@[\w-]+(\.[\w-]+)+""")
    // Not version numbers such as 1.8.1.2-preview.
    private val ipv4 = Regex("""(?<![\w.])(?:\d{1,3}\.){3}\d{1,3}(?![\w.-])""")
    private val ipv6 = Regex("""(?i)\b(?:[0-9a-f]{1,4}:){4,7}[0-9a-f]{1,4}\b""")

    // Host names Java and OkHttp put in errors without an address around them.
    private val hostInError = Regex(
        """(?i)\b(resolve host|connect to|connection to|host|hostname)(\s+"?)([a-z0-9-]+(?:\.[a-z0-9-]+)+)"""
    )

    /** Each value in a cookie jar ("a=1; b=2"), long enough not to be a common word. */
    fun cookieValues(jar: String): List<String> =
        jar.split(';').mapNotNull { it.substringAfter('=', "").trim().takeIf { v -> v.length >= 8 } }

    fun clean(text: String, extraSecrets: Collection<String> = emptyList()): String {
        var out = text
        // Known values first, longest first, so a host inside an address goes with the address.
        extraSecrets.map { it.trim() }.filter { it.length >= 3 }.distinct().sortedByDescending { it.length }
            .forEach { out = out.replace(it, MARK, ignoreCase = true) }
        out = header.replace(out) { "${it.groupValues[1]}${it.groupValues[2]}$MARK" }
        out = sapisidHash.replace(out) { "${it.groupValues[1]} $MARK" }
        out = bearer.replace(out) { "${it.groupValues[1]} $MARK" }
        out = cookie.replace(out) { "${it.groupValues[1]}=$MARK" }
        out = url.replace(out) { m ->
            val scheme = m.groupValues[1]
            val bareHost = m.groupValues[2].substringAfterLast('@').substringBefore(':').lowercase()
            val shownHost = when {
                bareHost in publicHosts -> bareHost
                bareHost.endsWith(".googlevideo.com") -> "googlevideo.com"
                else -> "server"
            }
            // The path stays (it says which request failed); the query goes, whatever it holds.
            val query = if (m.groupValues[4].isEmpty()) "" else "?$MARK"
            "$scheme://$shownHost${m.groupValues[3]}$query"
        }
        out = hostInError.replace(out) { m ->
            val host = m.groupValues[3].lowercase()
            if (host in publicHosts || host.endsWith(".googlevideo.com") || host.first().isDigit()) m.value
            else "${m.groupValues[1]}${m.groupValues[2]}server"
        }
        out = secretParam.replace(out) { "${it.groupValues[1]}${it.groupValues[2]}=$MARK" }
        out = email.replace(out, "<email>")
        out = ipv4.replace(out) { if (it.value.startsWith("127.") || it.value == "0.0.0.0") it.value else "<ip>" }
        out = ipv6.replace(out, "<ip>")
        return out
    }
}
