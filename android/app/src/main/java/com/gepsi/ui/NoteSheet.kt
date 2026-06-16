package com.gepsi.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.gepsi.audio.VoiceRecorder

private val OUTCOMES = listOf(
    "SALE" to "Sale",
    "NO_ANSWER" to "No answer",
    "NOT_HOME" to "Not home",
    "CALLBACK" to "Callback",
    "DECLINED" to "Declined",
)

private val OBJECTIONS = listOf(
    "CONTRACT" to "Contract",
    "PRICE" to "Price",
    "TIMING" to "Wrong time",
    "NOT_INTERESTED" to "Not interested",
    "OTHER" to "Other",
)

private val FOLLOW_UP_HINTS = listOf(
    "SOON" to "This week",
    "MONTH" to "Next month",
    "NONE" to "No date",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteSheet(
    onDismiss: () -> Unit,
    onSave: (text: String?, voicePath: String?, outcome: String?, objection: String?, followUpHint: String?) -> Unit,
) {
    val ctx = LocalContext.current
    val recorder = remember { VoiceRecorder(ctx) }

    var outcome by remember { mutableStateOf<String?>(null) }
    var objection by remember { mutableStateOf<String?>(null) }
    var followUpHint by remember { mutableStateOf<String?>(null) }
    var text by remember { mutableStateOf("") }
    var voicePath by remember { mutableStateOf<String?>(null) }
    var recording by remember { mutableStateOf(false) }

    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    DisposableEffect(Unit) {
        onDispose { if (recording) recorder.cancel() }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Log door", style = MaterialTheme.typography.titleLarge)

            // Q1: outcome
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("What happened?", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OUTCOMES.forEach { (key, label) ->
                        FilterChip(
                            selected = outcome == key,
                            onClick = {
                                outcome = if (outcome == key) null else key
                                if (outcome != "CALLBACK" && outcome != "DECLINED") objection = null
                                if (outcome != "CALLBACK") followUpHint = null
                            },
                            label = { Text(label) },
                        )
                    }
                }
            }

            // Q2: objection — shown for CALLBACK or DECLINED
            if (outcome == "CALLBACK" || outcome == "DECLINED") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Why?", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OBJECTIONS.forEach { (key, label) ->
                            FilterChip(
                                selected = objection == key,
                                onClick = { objection = if (objection == key) null else key },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }

            // Q3: follow-up timing — shown only for CALLBACK
            if (outcome == "CALLBACK") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Return when?", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FOLLOW_UP_HINTS.forEach { (key, label) ->
                            FilterChip(
                                selected = followUpHint == key,
                                onClick = { followUpHint = if (followUpHint == key) null else key },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            // Optional text + voice
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Note (optional)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = {
                        if (!recording) {
                            val file = runCatching { recorder.start() }.getOrNull()
                            if (file != null) {
                                voicePath = file.absolutePath
                                recording = true
                            }
                        } else {
                            recorder.stop()
                            recording = false
                        }
                    }
                ) {
                    Icon(if (recording) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null)
                    Text(if (recording) "  Stop" else "  Record")
                }
                if (voicePath != null && !recording) {
                    Text("Voice memo saved", modifier = Modifier.padding(top = 12.dp))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = {
                    if (recording) recorder.cancel()
                    onDismiss()
                }) { Text("Cancel") }
                Button(onClick = {
                    if (recording) recorder.stop()
                    onSave(text.ifBlank { null }, voicePath, outcome, objection, followUpHint)
                }) { Text("Save") }
            }
        }
    }
}
