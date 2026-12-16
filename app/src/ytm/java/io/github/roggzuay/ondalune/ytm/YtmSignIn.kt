package io.github.roggzuay.ondalune.ytm

import io.github.roggzuay.ondalune.data.model.deviceWord
import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

private const val SIGN_IN_URL =
    "https://accounts.google.com/ServiceLogin?ltmpl=music&service=youtube&passive=true&continue=https%3A%2F%2Fmusic.youtube.com%2F"

/**
 * What the person is told before they sign in. It has to cover three things: this is not YouTube's
 * own interface, it plays through their own account, and using it this way goes against YouTube's
 * terms, which puts that account — not the app — at risk.
 */
internal val SIGN_IN_NOTICE get() =
    "Sign in on Google's page. Ondalune saves session cookies encrypted on this $deviceWord; " +
        "it does not save your Google password. Session cookies grant account access, so " +
        "only sign in if you trust this app.\n\n" +
        "Ondalune reaches YouTube Music through an unofficial interface, using your own Google " +
        "account. That is against YouTube's terms of service, so it may stop working at any time, " +
        "and Google could limit or close your account over it. You are signing in at your own risk."

@Composable
internal fun YtmSignInButton(onSignedIn: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Column {
        Text(
            SIGN_IN_NOTICE,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = { open = true },
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("ytm_sign_in_button")
        ) {
            Icon(Icons.Filled.MusicNote, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Sign in to YouTube Music")
        }
    }
    if (open) YtmSignInDialog(
        onDismiss = { open = false },
        onCookies = { open = false; onSignedIn(it) }
    )
}

/**
 * Google refuses some sign-in steps (the 2-Step "check your phone" prompt among them) in what it
 * recognises as an embedded WebView: the `; wv` token and the `Version/4.0` stand-in. Without them
 * the WebView reads as the phone's Chrome, which it is underneath.
 */
internal fun browserUserAgent(webViewAgent: String): String =
    webViewAgent.replace("; wv)", ")").replace(Regex("""Version/\d+(\.\d+)* """), "")

/** Only the pages needed for Google's account flow and YouTube's session handoff. */
internal fun isTrustedSignInUrl(url: String): Boolean {
    val parsed = url.toHttpUrlOrNull() ?: return false
    return parsed.isHttps && parsed.port == 443 && parsed.username.isEmpty() && parsed.password.isEmpty() &&
        parsed.host in setOf(
            "accounts.google.com", "myaccount.google.com", "consent.google.com", "www.google.com", "google.com",
            "accounts.youtube.com", "consent.youtube.com", "www.youtube.com", "music.youtube.com", "youtube.com"
        )
}

internal class YtmSignInWebViewClient(private val capture: () -> Unit) : WebViewClient() {
    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
        !isTrustedSignInUrl(request.url.toString())

    @Suppress("DEPRECATION")
    override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean = !isTrustedSignInUrl(url)

    override fun onPageFinished(view: WebView, url: String) {
        if (isTrustedSignInUrl(url)) capture()
    }

    override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
        if (isTrustedSignInUrl(url)) capture()
    }
}

/** Runs after success and cancellation. Browser state is also excluded from backups. */
internal fun releaseYtmSignIn(web: WebView) {
    web.stopLoading()
    web.webViewClient = WebViewClient()
    CookieManager.getInstance().removeAllCookies { CookieManager.getInstance().flush() }
    WebStorage.getInstance().deleteAllData()
    web.clearCache(true)
    web.clearFormData()
    web.clearHistory()
    web.destroy()
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YtmSignInDialog(onDismiss: () -> Unit, onCookies: (String) -> Unit) {
    var web by remember { mutableStateOf<WebView?>(null) }
    var done by remember { mutableStateOf(false) }
    val cookies = remember { CookieManager.getInstance() }

    // Google's last sign-in step sets SAPISID on youtube.com, wherever it lands afterwards (a
    // passkey or recovery prompt, YouTube, YouTube Music), so the jar decides, not the address.
    fun capture(): Boolean {
        if (done) return true
        val jar = cookies.getCookie(YtmAuth.ORIGIN).orEmpty()
        if (!YtmAuth.isSignedIn(jar)) return false
        done = true
        // Deliver the immutable copy before disposal removes browser state.
        onCookies(jar)
        return true
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column {
                Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Cancel") }
                    Text("YouTube Music sign-in", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    // For when Google stops on a page of its own after signing in.
                    TextButton(
                        onClick = { if (!capture()) web?.loadUrl(YtmAuth.ORIGIN) },
                        modifier = Modifier.testTag("ytm_sign_in_done")
                    ) { Text("Done") }
                }
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        cookies.setAcceptCookie(true)
                        WebView(context).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.userAgentString = browserUserAgent(settings.userAgentString)
                            // Sign-in hops between google.com and youtube.com.
                            cookies.setAcceptThirdPartyCookies(this, true)
                            webViewClient = YtmSignInWebViewClient { capture() }
                            // Start from a clean jar so an old sign-in can't leak into this one.
                            web = this
                            cookies.removeAllCookies { if (web === this) loadUrl(SIGN_IN_URL) }
                        }
                    },
                    onReset = null,
                    onRelease = { released ->
                        web = null
                        releaseYtmSignIn(released)
                    }
                )
            }
        }
    }
}
