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
        ReactCard()
        StoryCard()
        GitaVerseCard(motivation)

        Text("All the ways, by area", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
        val areas: AreaViewModel = hiltViewModel()
        listOf(
            AreaInfo("talk", "🗣️", "How to talk", "Pace, a calm voice, a kind no, disagreeing without hurting, listening.", Color(0xFFE91E63)),
            AreaInfo("body", "🚶", "Body language", "How to walk, stand and sit, eye contact, handshake, stillness.", Color(0xFF009688)),
            AreaInfo("work", "💼", "At work", "Getting noticed, handling extra work, the Friday update, asking for a promotion.", Color(0xFF3F51B5)),
            AreaInfo("people", "❤️", "Girlfriend and family", "Honest and kind instead of blunt, listening, a clean apology.", Color(0xFFFF7043)),
            AreaInfo("mind", "🧠", "Mind and emotions", "Anger, ego, criticism, focus, a daily reflection.", Color(0xFF8E24AA)),
            AreaInfo("respect", "🤝", "Earning respect", "Saying no to extra work, claiming credit, staying calm when dismissed, office politics.", Color(0xFFF9A825)),
        ).forEach { AreaCard(it, areas) }
        Text(
            "A new category each day. Hard day? Switch the card to \"Hard day\" and do the minimum. It still counts.",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
