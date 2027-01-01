package com.nutriai.ui.personality

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nutriai.ui.components.Card
import com.nutriai.ui.components.KpiSurface
import com.nutriai.ui.components.ScreenHeader
import kotlinx.coroutines.launch

private val PdfRed = Color(0xFFE53935)
private val FreeBlue = Color(0xFF3949AB)
private val NowGreen = Color(0xFF2E7D32)
private val ShelfColors = listOf(Color(0xFF8E24AA), Color(0xFF00897B), Color(0xFFF4511E), Color(0xFF3949AB), Color(0xFFC62828), Color(0xFF6D4C41))

/** Full-screen reader, opened from the story card. Reads your own PDFs and free public-domain books aloud. */
@Composable
fun BookReaderDialog(onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { BookReaderContent(onClose) }
    }
}

@Composable
private fun BookReaderContent(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val ui by ReaderPlayer.state.collectAsStateWithLifecycle()
    var books by remember { mutableStateOf(BookLibrary.list(ctx)) }
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var hits by remember { mutableStateOf<List<GutenbergHit>?>(null) }
    val openGroups = remember { mutableStateMapOf<String, Boolean>() }

    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> pending?.invoke(); pending = null }
    fun withPermission(go: () -> Unit) {
        val needs = Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needs) { pending = go; permission.launch(Manifest.permission.POST_NOTIFICATIONS) } else go()
    }

    fun opened(r: BookResult) {
        busy = false
        when (r) {
            is BookResult.Failed -> status = r.reason
            is BookResult.Ready -> {
                books = BookLibrary.list(ctx)
                status = "Ready: ${r.book.title}"
                withPermission { ReaderPlayer.play(ctx, r.book) }
            }
        }
    }

    fun readCurated(b: CuratedBook) {
        if (busy) return
        books.firstOrNull { it.id == "pg_${b.id}" }?.let { saved -> withPermission { ReaderPlayer.play(ctx, saved) }; return }
        busy = true; status = "Downloading “${b.title}”…"
        scope.launch { opened(BookLibrary.importGutenberg(ctx, GutenbergHit(b.id, b.title, b.author))) }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        busy = true
        status = "Reading the PDF…"
        scope.launch { opened(BookLibrary.importPdf(ctx, uri) { p, n -> status = "Reading the PDF… page $p of $n" }) }
    }

    Column(
        Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) { ScreenHeader("My books", "Read aloud in your phone's voice") }
            TextButton(onClick = onClose) { Text("Close") }
        }
        Text(
            "This is your phone's own text-to-speech voice, so it sounds synthetic. The daily story on the Growth page is a real human reader. Only your own PDFs and free public-domain books are read here.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (ui.active) {
            KpiSurface(NowGreen, Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (ui.playing) "▶ Reading now" else "⏸ Paused", style = MaterialTheme.typography.labelMedium, color = NowGreen, fontWeight = FontWeight.ExtraBold)
                    Text(ui.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, maxLines = 2)
                    Text(
                        "Part ${ui.chunk + 1} of ${ui.chunks}" + (if (ui.page > 0) " · page ${ui.page}" else "") + " · voice: ${ui.voice.ifBlank { "phone default" }}",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PlayerButton("Back") { ReaderPlayer.skip(ctx, -1) }
                        PlayerButton(if (ui.playing) "Pause" else "Play", primary = true, weight = 1.4f) { if (ui.playing) ReaderPlayer.pause(ctx) else ReaderPlayer.resume(ctx) }
                        PlayerButton("Next") { ReaderPlayer.skip(ctx, 1) }
                        PlayerButton("Stop") { ReaderPlayer.stop(ctx) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.8f to "0.8x", 1.0f to "1x", 1.25f to "1.25x", 1.5f to "1.5x").forEach { (r, label) ->
                            FilterChip(selected = ui.rate == r, onClick = { ReaderPlayer.setRate(ctx, r) }, label = { Text(label) })
                        }
                    }
                }
            }
        }
        ui.message?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = NowGreen, fontWeight = FontWeight.SemiBold) }
        status?.let { Text(it, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold) }

        Text("📚 ${BuiltInBooks.count} free books to read aloud", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
        Text("Public-domain books, each opened straight from Project Gutenberg. Tap a shelf.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        BuiltInBooks.groups.forEachIndexed { gi, g ->
            val open = openGroups[g.name] == true
            val tint = ShelfColors[gi % ShelfColors.size]
            KpiSurface(tint, Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth().clickable { openGroups[g.name] = !open }, horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(g.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                            Text("${g.books.size} books · ${g.blurb}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(if (open) "▾" else "▸", style = MaterialTheme.typography.titleMedium, color = tint, fontWeight = FontWeight.ExtraBold)
                    }
                    if (open) g.books.forEach { b ->
                        val saved = books.any { it.id == "pg_${b.id}" }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(b.title, fontWeight = FontWeight.Bold, maxLines = 2)
                                Text(b.author, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { readCurated(b) }) { Text(if (saved) "Resume" else "Read") }
                        }
                    }
                }
            }
        }

        KpiSurface(PdfRed, Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("📄 A PDF from your phone", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                Text("Pick a PDF with selectable text. The text is read on your phone and never uploaded.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = { if (!busy) picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) { Text(if (busy) "Please wait…" else "Choose a PDF") }
            }
        }

        KpiSurface(FreeBlue, Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("🔎 Find another free book", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                Text("Searches Project Gutenberg in English.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = query, onValueChange = { query = it }, singleLine = true, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Title or author, e.g. Carnegie") })
                Button(
                    onClick = {
                        if (!busy && query.trim().length >= 2) {
                            busy = true; status = "Searching…"
                            scope.launch {
                                val r = BookLibrary.searchGutenberg(query)
                                busy = false
                                hits = r
                                status = when { r == null -> "Could not reach Project Gutenberg's search. Either your internet is off or their site is down. Try again in a minute."; r.isEmpty() -> "No free books found. Try the author's surname."; else -> null }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Search free books") }
                hits?.forEach { h ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(h.title, fontWeight = FontWeight.Bold, maxLines = 2)
                            if (h.author.isNotBlank()) Text(h.author, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = {
                            if (!busy) { busy = true; status = "Downloading “${h.title}”…"; scope.launch { opened(BookLibrary.importGutenberg(ctx, h)) } }
                        }) { Text("Read") }
                    }
                }
            }
        }

        if (books.isNotEmpty()) {
            Text("Your books", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
            books.forEach { b ->
                val at = BookLibrary.position(ctx, b.id)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(b.title, fontWeight = FontWeight.Bold, maxLines = 2)
                        Text("${b.source} · ${if (at > 0) "resume at part ${at + 1} of ${b.chunks}" else "${b.chunks} parts"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { withPermission { ReaderPlayer.play(ctx, b) } }) { Text(if (at > 0) "Resume" else "Read") }
                            TextButton(onClick = { BookLibrary.remove(ctx, b.id); books = BookLibrary.list(ctx) }) { Text("Remove") }
                        }
                    }
                }
            }
        }
    }
}
