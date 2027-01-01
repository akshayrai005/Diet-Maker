package com.nutriai.ui.personality

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.text.HtmlCompat
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** A book the reader can read aloud. Its text lives in a file, one chunk per line: "page|text". */
data class BookInfo(val id: String, val title: String, val source: String, val chunks: Int)

data class GutenbergHit(val id: Int, val title: String, val author: String)

/** Result of opening a book: either a ready book or a plain-language reason it could not be read. */
sealed class BookResult {
    data class Ready(val book: BookInfo) : BookResult()
    data class Failed(val reason: String) : BookResult()
}

/**
 * Local books for the phone-voice reader: the user's own PDFs (text extracted on the phone, never uploaded) and
 * free public-domain books from Project Gutenberg. Nothing copyrighted is bundled or downloaded.
 */
object BookLibrary {
    private const val PREFS = "reader_prefs"
    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun dir(ctx: Context) = File(ctx.filesDir, "reader_books").apply { mkdirs() }
    fun textFile(ctx: Context, id: String) = File(dir(ctx), "$id.txt")

    // ---- saved list and reading position ----
    fun list(ctx: Context): List<BookInfo> =
        (prefs(ctx).getString("books", "") ?: "").split("\n").mapNotNull { line ->
            val p = line.split("\t")
            if (p.size < 4) null else BookInfo(p[0], p[1], p[2], p[3].toIntOrNull() ?: 0)
        }.filter { textFile(ctx, it.id).exists() }

    private fun saveList(ctx: Context, books: List<BookInfo>) =
        prefs(ctx).edit().putString("books", books.joinToString("\n") { "${it.id}\t${it.title.replace('\t', ' ')}\t${it.source}\t${it.chunks}" }).apply()

    private fun remember(ctx: Context, b: BookInfo) = saveList(ctx, listOf(b) + list(ctx).filter { it.id != b.id })

    fun remove(ctx: Context, id: String) {
        textFile(ctx, id).delete()
        prefs(ctx).edit().remove("pos_$id").apply()
        saveList(ctx, list(ctx).filter { it.id != id })
    }

    fun position(ctx: Context, id: String): Int = prefs(ctx).getInt("pos_$id", 0)
    fun savePosition(ctx: Context, id: String, chunk: Int) = prefs(ctx).edit().putInt("pos_$id", chunk).apply()
    fun lastBookId(ctx: Context): String? = prefs(ctx).getString("last", null)
    fun setLast(ctx: Context, id: String) = prefs(ctx).edit().putString("last", id).apply()

    /** Chunks as (page, text). Page is 0 when the source has no pages. */
    fun readChunks(ctx: Context, id: String): List<Pair<Int, String>> =
        runCatching {
            textFile(ctx, id).readLines().mapNotNull { l ->
                val i = l.indexOf('|')
                if (i < 0) null else (l.substring(0, i).toIntOrNull() ?: 0) to l.substring(i + 1)
            }
        }.getOrDefault(emptyList())

    // ---- PDF from the phone ----
    suspend fun importPdf(ctx: Context, uri: Uri, onProgress: (Int, Int) -> Unit): BookResult = withContext(Dispatchers.IO) {
        try {
            PDFBoxResourceLoader.init(ctx.applicationContext)
            val name = displayName(ctx, uri).removeSuffix(".pdf").removeSuffix(".PDF").ifBlank { "My PDF" }
            val id = "pdf_" + uri.toString().hashCode().toUInt().toString(16)
            val lines = ArrayList<String>()
            val stream = ctx.contentResolver.openInputStream(uri) ?: return@withContext BookResult.Failed("Could not open that file.")
            stream.use { s ->
                PDDocument.load(s).use { doc ->
                    val pages = doc.numberOfPages
                    val stripper = PDFTextStripper()
                    for (p in 1..pages) {
                        stripper.startPage = p
                        stripper.endPage = p
                        val text = runCatching { stripper.getText(doc) }.getOrDefault("")
                        for (c in chunkText(text)) lines += "$p|$c"
                        onProgress(p, pages)
                    }
                }
            }
            val chars = lines.sumOf { it.length }
            if (lines.isEmpty() || chars < 200) {
                return@withContext BookResult.Failed(
                    "This PDF has no text I can read aloud. It looks like scanned pictures of pages. " +
                        "Try a PDF with selectable text, or a free book from the search.",
                )
            }
            textFile(ctx, id).writeText(lines.joinToString("\n"))
            val b = BookInfo(id, name, "Your PDF", lines.size)
            remember(ctx, b)
            BookResult.Ready(b)
        } catch (e: OutOfMemoryError) {
            BookResult.Failed("This PDF is too large for the phone to read. Try a smaller one.")
        } catch (e: Exception) {
            BookResult.Failed("Could not read that PDF" + (e.message?.let { ": $it" } ?: "."))
        }
    }

    private fun displayName(ctx: Context, uri: Uri): String = runCatching {
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull().orEmpty()

    // ---- Project Gutenberg (public domain) ----
    private fun httpGet(url: String, connectMs: Int = 15_000, readMs: Int = 40_000): String? = try {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = connectMs
        c.readTimeout = readMs
        c.instanceFollowRedirects = true
        c.setRequestProperty("User-Agent", "KaizenReader/1.0")
        if (c.responseCode != 200) null else c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    } catch (e: Exception) {
        null
    }

    /** English books matching the query. Null only when neither Project Gutenberg's own search nor Gutendex answered. */
    suspend fun searchGutenberg(query: String): List<GutenbergHit>? = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.length < 2) return@withContext emptyList()
        val enc = URLEncoder.encode(q, "UTF-8")
        httpGet("https://www.gutenberg.org/ebooks/search/?query=$enc+l.en", 8_000, 15_000)
            ?.let { parseGutenbergSearch(it) }
            ?: httpGet("https://gutendex.com/books/?languages=en&search=$enc", 8_000, 12_000)?.let { parseGutendex(it) }
    }

    private fun plain(html: String): String = HtmlCompat.fromHtml(html, HtmlCompat.FROM_HTML_MODE_LEGACY).toString().trim()

    private fun parseGutenbergSearch(html: String): List<GutenbergHit> =
        html.split("<li class=\"booklink\">").drop(1).mapNotNull { li ->
            val id = Regex("href=\"/ebooks/(\\d+)\"").find(li)?.groupValues?.get(1)?.toIntOrNull() ?: return@mapNotNull null
            val title = Regex("<span class=\"title\">(.*?)</span>", RegexOption.DOT_MATCHES_ALL).find(li)?.groupValues?.get(1)?.let(::plain) ?: return@mapNotNull null
            val author = Regex("<span class=\"subtitle\">(.*?)</span>", RegexOption.DOT_MATCHES_ALL).find(li)?.groupValues?.get(1)?.let(::plain).orEmpty()
            GutenbergHit(id, title, author)
        }.take(20)

    private fun parseGutendex(json: String): List<GutenbergHit>? = runCatching {
        val arr = JSONObject(json).getJSONArray("results")
        (0 until minOf(arr.length(), 20)).map { i ->
            val o = arr.getJSONObject(i)
            val a = o.optJSONArray("authors")
            GutenbergHit(o.getInt("id"), o.optString("title"), if (a != null && a.length() > 0) a.getJSONObject(0).optString("name") else "")
        }
    }.getOrNull()

    suspend fun importGutenberg(ctx: Context, hit: GutenbergHit): BookResult = withContext(Dispatchers.IO) {
        val id = "pg_${hit.id}"
        val raw = httpGet("https://www.gutenberg.org/cache/epub/${hit.id}/pg${hit.id}.txt")
            ?: httpGet("https://www.gutenberg.org/ebooks/${hit.id}.txt.utf-8")
            ?: return@withContext BookResult.Failed("Could not download that book from Project Gutenberg. Either your internet is off or their site is down. Try again in a minute.")
        val chunks = chunkText(stripGutenberg(raw))
        if (chunks.isEmpty()) return@withContext BookResult.Failed("That book has no readable text.")
        textFile(ctx, id).writeText(chunks.joinToString("\n") { "0|$it" })
        val b = BookInfo(id, hit.title.ifBlank { "Book ${hit.id}" }, "Project Gutenberg" + if (hit.author.isNotBlank()) " · ${hit.author}" else "", chunks.size)
        remember(ctx, b)
        BookResult.Ready(b)
    }

    /** Keeps only the text between the "*** START" and "*** END" lines of a Gutenberg file. */
    fun stripGutenberg(raw: String): String {
        val t = raw.replace("\r\n", "\n").replace('\uFEFF', ' ')
        val s = Regex("^\\*\\*\\* ?START[^\\n]*\\n", setOf(RegexOption.MULTILINE, RegexOption.IGNORE_CASE)).find(t)
        val e = Regex("^\\*\\*\\* ?END[^\\n]*", setOf(RegexOption.MULTILINE, RegexOption.IGNORE_CASE)).find(t, s?.range?.last ?: 0)
        val from = s?.range?.last?.plus(1) ?: 0
        val to = e?.range?.first ?: t.length
        return t.substring(from, to.coerceAtLeast(from))
    }

    /** Paragraph-sized chunks (about 500 characters at most) that the voice reads with a short pause between. */
    fun chunkText(text: String): List<String> {
        val out = ArrayList<String>()
        val paras = text.replace("\r\n", "\n").split(Regex("\\n\\s*\\n"))
        for (para in paras) {
            val p = para.replace(Regex("\\s+"), " ").trim()
            if (p.length < 2) continue
            if (p.length <= 500) { out += p; continue }
            val sentences = p.split(Regex("(?<=[.!?])\\s+"))
            val cur = StringBuilder()
            for (s in sentences) {
                if (cur.isNotEmpty() && cur.length + s.length > 500) { out += cur.toString(); cur.clear() }
                var piece = s
                while (piece.length > 700) { out += piece.take(700); piece = piece.drop(700) }
                if (cur.isNotEmpty()) cur.append(' ')
                cur.append(piece)
            }
            if (cur.isNotEmpty()) out += cur.toString()
        }
        return out
    }
}
