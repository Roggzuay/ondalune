package io.github.roggzuay.ondalune.ui.components

import io.github.roggzuay.ondalune.data.model.deviceWord
import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.diagnostics.Diagnostics
import kotlinx.coroutines.launch

/** Settings row that opens [ReportProblemSheet]. */
@Composable
fun ReportProblemRow(modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    SpringPressableSurface(
        onClick = { open = true },
        color = MaterialTheme.colorScheme.surfaceContainer,
        cornerRadius = 22.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("report_problem_button")
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.BugReport, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(20.dp))
            Column(Modifier.weight(1f)) {
                Text("Report a problem", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Tell the developer on GitHub, with a log you can read first",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    if (open) ReportProblemSheet(onDismiss = { open = false })
}

/**
 * Two steps, both the user's: share a diagnostic report (a text file, redacted on the phone), and
 * open GitHub's bug form with the version and phone already filled in. Nothing is sent by itself.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportProblemSheet(onDismiss: () -> Unit, afterCrash: Boolean = false) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var working by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.padding(horizontal = 24.dp).padding(bottom = 28.dp).testTag("report_problem_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Report a problem", style = MaterialTheme.typography.headlineSmall)
            Text(
                if (afterCrash) "Ondalune stopped because of an error the last time it was open. A report " +
                    "with that error is the quickest way to get it fixed."
                else "Problems are tracked on Ondalune's GitHub page. Describe what happened there and attach " +
                    "the diagnostic report, so the cause can be found without guessing.",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                "1. Share the diagnostic report: save it to your files, or send it to yourself.",
                style = MaterialTheme.typography.bodyMedium
            )
            FilledTonalButton(
                onClick = {
                    working = true
                    failed = false
                    scope.launch {
                        val ok = runCatching { shareReport(context) }.isSuccess
                        working = false
                        failed = !ok
                    }
                },
                enabled = !working,
                modifier = Modifier.fillMaxWidth().testTag("report_share_log")
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (working) "Preparing the report…" else "Share diagnostic report")
            }
            if (failed) Text(
                "The report couldn't be written. The bug form still works without it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
            Text("2. Open the bug form and attach the report.", style = MaterialTheme.typography.bodyMedium)
            Button(
                onClick = {
                    scope.launch {
                        val url = Diagnostics.newIssueUrl(Diagnostics.sourceKinds(context))
                        runCatching { uriHandler.openUri(url) }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("report_open_issue")
            ) {
                Text("Open bug form on GitHub")
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Text(
                "The report holds the app version, your $deviceWord's model, the last crash and the app's recent " +
                    "log. Server addresses, user names, passwords, tokens and Google sign-in cookies are " +
                    "removed on your $deviceWord before you see it. Read it before you share it: it is plain text. " +
                    "A GitHub account is needed to file the bug.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** After a crash: asks once, on the next launch, whether to report it. */
@Composable
fun CrashReportPrompt(onReport: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.BugReport, contentDescription = null) },
        title = { Text("Ondalune closed unexpectedly") },
        text = {
            Text(
                "An error stopped Ondalune the last time it was open. Reporting it helps fix it; the " +
                    "report is a text file you can read first, with your addresses, names and passwords removed."
            )
        },
        confirmButton = { TextButton(onClick = onReport, modifier = Modifier.testTag("crash_report")) { Text("Report") } },
        dismissButton = { TextButton(onClick = onDismiss, modifier = Modifier.testTag("crash_dismiss")) { Text("Not now") } },
        modifier = Modifier.testTag("crash_prompt")
    )
}

private suspend fun shareReport(context: Context) {
    val file = Diagnostics.writeReport(context)
    val uri = io.github.roggzuay.ondalune.data.local.ShareFileProvider.uriFor(context, file)
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .putExtra(Intent.EXTRA_SUBJECT, "Ondalune diagnostic report")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = ClipData.newRawUri("Ondalune diagnostic report", uri)
    context.startActivity(Intent.createChooser(send, "Share diagnostic report").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    // Shared once: the next launch shouldn't ask about the same crash again.
    Diagnostics.dismissCrash(context)
}
