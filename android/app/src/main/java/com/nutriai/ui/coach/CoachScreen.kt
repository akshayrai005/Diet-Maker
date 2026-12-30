package com.nutriai.ui.coach

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nutriai.ui.home.ChatViewModel
import com.nutriai.ui.theme.BrandGreen
import com.nutriai.ui.theme.Spacing

private val Sharp = RoundedCornerShape(14.dp)

private val QuickSuggestions = listOf(
    "What should I eat now?",
    "How much protein today?",
    "Best exercise for abs?",
    "Can I eat rice?",
    "How to reduce belly fat?",
    "I skipped 3 days, restart plan?",
    "Am I on track this week?",
    "Best chest exercise at home?",
    "What to avoid for gas?",
    "How to increase forearm size?",
    "I feel tired, what to eat?",
    "Shoulder workout for mass?",
)

@Composable
fun CoachScreen(
    modifier: Modifier = Modifier,
    viewModel: ChatViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val messages = state.messages

    state.redFlagMessage?.let { msg ->
        com.nutriai.ui.safety.RedFlagDialog(message = msg, onDismiss = { viewModel.clearRedFlag() })
    }

    LaunchedEffect(messages.size, state.sending) {
        val count = messages.size + if (state.sending) 1 else 0
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    var showClearConfirm by remember { mutableStateOf(false) }
    if (showClearConfirm) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear chat?") },
            text = { Text("This deletes the whole conversation. It can't be undone.") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { viewModel.clearChat(); showClearConfirm = false }) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") } },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = Spacing.screenHorizontal),
    ) {
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.SmartToy, contentDescription = null, tint = BrandGreen, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Kaizen Coach", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            if (messages.isNotEmpty()) {
                androidx.compose.material3.TextButton(onClick = { showClearConfirm = true }) {
                    Text("Clear chat", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(4.dp))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp),
        ) {
            items(messages) { m ->
                ChatBubble(text = m.text, fromUser = m.fromUser)
            }
            if (state.sending) {
                item { TypingBubble() }
            }
        }

        SuggestionChips(
            enabled = !state.sending,
            onPick = { viewModel.send(it) },
        )

        InputBar(
            input = input,
            onInputChange = { input = it },
            sending = state.sending,
            onSend = {
                val text = input.trim()
                if (text.isNotBlank()) {
                    viewModel.send(text)
                    input = ""
                }
            },
        )

        Text(
            "Educational guidance, not medical advice - consult a professional.",
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 8.dp),
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ChatBubble(text: String, fromUser: Boolean) {
    val bubbleShape = if (fromUser) {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 4.dp)
    } else {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 4.dp, bottomEnd = 20.dp)
    }
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val context = androidx.compose.ui.platform.LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.Start,
    ) {
        val bubbleMod = Modifier
            .widthIn(max = if (fromUser) 300.dp else 320.dp)
            .clip(bubbleShape)
            .background(if (fromUser) BrandGreen else MaterialTheme.colorScheme.surfaceVariant)
            .combinedClickable(
                onClick = {},
                onLongClick = {
                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                    clipboard.setText(androidx.compose.ui.text.AnnotatedString(text))
                    android.widget.Toast.makeText(context, "Copied", android.widget.Toast.LENGTH_SHORT).show()
                },
            )
        Box(modifier = bubbleMod) {
            val contentColor = if (fromUser) Color.White else MaterialTheme.colorScheme.onSurface
            if (fromUser) {
                Text(
                    text,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor,
                )
            } else {
                CoachMarkdownContent(text, contentColor, Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Minimal markdown for coach replies: **bold** spans, and a real 2-column
// table (Exercise | Sets x Reps) for numbered exercise lists instead of the
// raw "1. **Bench press** – 3 x 10-12" text the LLM outputs.
// ---------------------------------------------------------------------------

private val BOLD_RE = Regex("""\*\*(.+?)\*\*""")
private val EXERCISE_LINE_RE = Regex("""^\d+\.\s*\*\*(.+?)\*\*\s*[–—-]\s*(.+)$""")

private fun boldAnnotated(line: String): androidx.compose.ui.text.AnnotatedString =
    androidx.compose.ui.text.buildAnnotatedString {
        var last = 0
        for (m in BOLD_RE.findAll(line)) {
            append(line.substring(last, m.range.first))
            val boldStart = length
            append(m.groupValues[1])
            addStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold), boldStart, length)
            last = m.range.last + 1
        }
        append(line.substring(last))
    }

@Composable
private fun CoachMarkdownContent(text: String, color: Color, modifier: Modifier = Modifier) {
    val lines = text.split("\n")
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            val exerciseMatches = mutableListOf<Pair<String, String>>()
            var j = i
            while (j < lines.size) {
                val m = EXERCISE_LINE_RE.find(lines[j]) ?: break
                exerciseMatches.add(m.groupValues[1] to m.groupValues[2])
                j++
            }
            if (exerciseMatches.isNotEmpty()) {
                ExerciseTable(exerciseMatches, color)
                i = j
            } else {
                if (line.isNotBlank()) {
                    Text(boldAnnotated(line), style = MaterialTheme.typography.bodyMedium, color = color)
                } else {
                    Spacer(Modifier.height(4.dp))
                }
                i++
            }
        }
    }
}

@Composable
private fun ExerciseTable(rows: List<Pair<String, String>>, color: Color) {
    Column(
        Modifier
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.06f))
            .fillMaxWidth(),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text("Exercise", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = color, modifier = Modifier.weight(1.4f))
            Text("Sets × Reps", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = color, modifier = Modifier.weight(1f))
        }
        rows.forEachIndexed { idx, (name, detail) ->
            if (idx > 0) {
                androidx.compose.material3.HorizontalDivider(color = color.copy(alpha = 0.12f))
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) {
                Text(name, style = MaterialTheme.typography.bodySmall, color = color, modifier = Modifier.weight(1.4f))
                Text(detail, style = MaterialTheme.typography.bodySmall, color = color.copy(alpha = 0.85f), modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TypingBubble() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
    ) {
        Card(
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 4.dp, bottomEnd = 20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = BrandGreen,
                )
                Text(
                    "Coach is typing…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SuggestionChips(enabled: Boolean, onPick: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        QuickSuggestions.forEach { suggestion ->
            AssistChip(
                onClick = { if (enabled) onPick(suggestion) },
                enabled = enabled,
                label = { Text(suggestion) },
                shape = RoundedCornerShape(20.dp),
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = BrandGreen.copy(alpha = 0.1f),
                    labelColor = BrandGreen,
                ),
            )
        }
    }
}

@Composable
private fun InputBar(
    input: String,
    onInputChange: (String) -> Unit,
    sending: Boolean,
    onSend: () -> Unit,
) {
    val canSend = !sending && input.isNotBlank()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = input,
            onValueChange = onInputChange,
            modifier = Modifier.weight(1f),
            placeholder = { Text("Ask your coach anything…") },
            singleLine = true,
            shape = RoundedCornerShape(26.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = BrandGreen,
                cursorColor = BrandGreen,
            ),
        )
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(if (canSend) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                .clickable(enabled = canSend, onClick = onSend)
                .semantics { contentDescription = "Send message" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.AutoMirrored.Filled.Send,
                contentDescription = null,
                tint = if (canSend) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
