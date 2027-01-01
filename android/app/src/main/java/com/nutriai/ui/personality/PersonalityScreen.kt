package com.nutriai.ui.personality

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nutriai.ui.components.KpiSurface
import com.nutriai.ui.components.ScreenHeader
import com.nutriai.ui.theme.Spacing

/** The Growth tab: one personality task a day, plus what the rotation covers. */
@Composable
fun PersonalityScreen(modifier: Modifier = Modifier, motivation: MotivationViewModel = hiltViewModel()) {
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screenHorizontal),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        ScreenHeader("Growth", "One small task a day to change how you talk, stand and show up")
        MotivationCard(motivation)
        PersonalityTaskCard()
        StoryCard()
        GitaVerseCard(motivation)

        Text("What the daily tasks cover", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
        listOf(
            Triple("🗣️", "How to talk", "Pace, a calm voice, a kind no, disagreeing without hurting, listening." to Color(0xFFE91E63)),
            Triple("🚶", "Body language", "How to walk, stand and sit, eye contact, handshake, stillness." to Color(0xFF009688)),
            Triple("💼", "At work", "Getting noticed, handling extra work, the Friday update, asking for a promotion." to Color(0xFF3F51B5)),
            Triple("❤️", "Girlfriend and family", "Honest and kind instead of blunt, listening, a clean apology." to Color(0xFFFF7043)),
            Triple("🧠", "Mind and emotions", "Anger, ego, criticism, focus, a daily reflection." to Color(0xFF8E24AA)),
            Triple("🤝", "Earning respect", "Saying no to extra work, claiming credit, asking for a promotion, staying calm when dismissed." to Color(0xFFF9A825)),
        ).forEach { (emoji, title, pair) ->
            KpiSurface(pair.second, Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("$emoji $title", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(pair.first, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Text(
            "A new category each day. Hard day? Switch the card to \"Hard day\" and do the minimum. It still counts.",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
