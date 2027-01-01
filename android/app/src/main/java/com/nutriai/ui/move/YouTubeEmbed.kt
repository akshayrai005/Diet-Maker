package com.nutriai.ui.move

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import com.nutriai.ui.components.Card
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView

object YouTubeExerciseDb {
    val tutorials: Map<String, String> = mapOf(
        "Barbell Bench Press" to "rT7DgCr-3pg",
        "Push Up" to "IODxDxX7oi4",
        "Dumbbell Fly" to "eozdVDA78K0",
        "Pull Up" to "eGo4IYlbE5g",
        "Barbell Row" to "FWJR5Ve8bnQ",
        "Lat Pulldown" to "CAwf7n6Luuc",
        "Overhead Press" to "2yjwXTZQDDI",
        "Lateral Raise" to "3VcKaXpzqRo",
        "Face Pull" to "rep-qVOkqgk",
        "Barbell Curl" to "kwG2ipFRgFo",
        "Hammer Curl" to "zC3nLlEvin4",
        "Tricep Pushdown" to "2-LAMcpzODU",
        "Barbell Squat" to "ultWZbUMPL8",
        "Romanian Deadlift" to "jEy_czb3RKA",
        "Leg Press" to "IZxyjW7MPJQ",
        "Calf Raise" to "gwLzBJYoWlI",
        "Plank" to "ASdvN_XEl_c",
        "Cable Crunch" to "AV5PmrJqUcE",
        "Hanging Leg Raise" to "hdng3Nm1x_E",
        "Dead Hang" to "dMJT_k6P4GY",
        "Wrist Curl" to "7bCw0x3v8e8",
        "Farmer Walk" to "Fkzk_RqlYig",
        "Dumbbell Shrug" to "cJRVVxmytaM",
        "Arnold Press" to "6Z15_WdXmVw",
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeEmbedPlayer(videoId: String, modifier: Modifier = Modifier) {
    val html = """
        <html><body style="margin:0;padding:0;background:#000">
        <iframe width="100%" height="100%"
            src="https://www.youtube.com/embed/$videoId?rel=0&modestbranding=1&playsinline=1"
            frameborder="0" allowfullscreen allow="autoplay; encrypted-media">
        </iframe>
        </body></html>
    """.trimIndent()

    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(12.dp)),
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                webChromeClient = WebChromeClient()
                webViewClient = WebViewClient()
                loadData(html, "text/html", "utf-8")
            }
        },
    )
}

@Composable
fun YouTubeTutorialCard(exerciseName: String, modifier: Modifier = Modifier) {
    val videoId = YouTubeExerciseDb.tutorials[exerciseName] ?: return
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("▶️ Video Tutorial", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) "Hide" else "Watch")
                }
            }
            if (expanded) {
                Spacer(Modifier.height(8.dp))
                YouTubeEmbedPlayer(videoId)
            }
        }
    }
}
