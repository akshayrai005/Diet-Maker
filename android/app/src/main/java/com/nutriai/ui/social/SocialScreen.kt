package com.nutriai.ui.social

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.nutriai.data.AppRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SocialViewModel @Inject constructor(val repository: AppRepository) : ViewModel()

@Composable
fun SocialScreen(viewModel: SocialViewModel = hiltViewModel()) {
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("👥 Friends", "🏆 Challenges", "📊 Leaderboard", "🤝 Partner")

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Social", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            tabs.forEachIndexed { i, label ->
                FilterChip(selected = tab == i, onClick = { tab = i }, label = { Text(label, style = MaterialTheme.typography.labelSmall) })
            }
        }
        Spacer(Modifier.height(12.dp))
        when (tab) {
            0 -> FriendsTab(viewModel)
            1 -> ChallengesTab(viewModel)
            2 -> LeaderboardTab(viewModel)
            3 -> PartnerTab(viewModel)
        }
    }
}

@Composable
private fun FriendsTab(vm: SocialViewModel) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    val searchResults = remember { mutableStateListOf<Map<String, Any?>>() }
    val friends = remember { mutableStateListOf<Map<String, Any?>>() }
    val requests = remember { mutableStateListOf<Map<String, Any?>>() }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        loading = true
        val friendsResult = vm.repository.friends()
        val requestsResult = vm.repository.friendRequests()
        if (friendsResult.isFailure && requestsResult.isFailure) {
            error = "Could not load friends. Check your connection."
        } else {
            friendsResult.getOrNull()?.let { data ->
                (data["friends"] as? List<*>)?.filterIsInstance<Map<String, Any?>>()?.let { friends.addAll(it) }
            }
            requestsResult.getOrNull()?.let { data ->
                (data["requests"] as? List<*>)?.filterIsInstance<Map<String, Any?>>()?.let { requests.addAll(it) }
            }
        }
        loading = false
    }

    if (loading) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { androidx.compose.material3.CircularProgressIndicator() }; return }
    if (error != null) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("⚠️", fontSize = 36.sp); Text(error!!, style = MaterialTheme.typography.bodyMedium); Button(onClick = { error = null; loading = true }) { Text("Retry") } } }; return }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            OutlinedTextField(
                value = query, onValueChange = {
                    query = it
                    if (it.length >= 3) scope.launch {
                        vm.repository.socialSearch(it).getOrNull()?.let { data ->
                            searchResults.clear()
                            (data["users"] as? List<*>)?.filterIsInstance<Map<String, Any?>>()?.let { searchResults.addAll(it) }
                        }
                    }
                },
                label = { Text("Search by name or email") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        }

        if (searchResults.isNotEmpty()) {
            item { Text("Search Results", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
            items(searchResults) { user ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${user["firstName"]} ${user["lastName"]}", style = MaterialTheme.typography.bodyMedium)
                        FilledTonalButton(onClick = {
                            scope.launch { vm.repository.sendFriendRequest(user["id"] as String) }
                        }) { Text("Add") }
                    }
                }
            }
        }

        if (requests.isNotEmpty()) {
            item { Text("🔔 Pending Requests", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary) }
            items(requests) { req ->
                val sender = req["sender"] as? Map<*, *>
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))) {
                    Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${sender?.get("firstName")} ${sender?.get("lastName")}", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { scope.launch { vm.repository.respondFriendRequest(req["id"] as String, "accepted"); requests.remove(req) } }) { Text("Accept") }
                            OutlinedButton(onClick = { scope.launch { vm.repository.respondFriendRequest(req["id"] as String, "blocked"); requests.remove(req) } }) { Text("Decline") }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)); Text("👥 My Friends (${friends.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold) }
        if (friends.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🤷", fontSize = 48.sp)
                        Text("No friends yet", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Search above to add your workout partner!", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        items(friends) { friend ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${friend["firstName"]} ${friend["lastName"]}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedButton(onClick = { scope.launch { vm.repository.removeFriend(friend["id"] as String); friends.remove(friend) } }) { Text("Remove") }
                }
            }
        }
    }
}

@Composable
private fun ChallengesTab(vm: SocialViewModel) {
    val scope = rememberCoroutineScope()
    val challenges = remember { mutableStateListOf<Map<String, Any?>>() }
    var showCreate by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.repository.challenges().getOrNull()?.let { data ->
            (data["challenges"] as? List<*>)?.filterIsInstance<Map<String, Any?>>()?.let { challenges.addAll(it) }
        }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("🏆 Active Challenges", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Button(onClick = { showCreate = !showCreate }) { Text(if (showCreate) "Cancel" else "+ New") }
            }
        }

        if (showCreate) {
            item {
                var title by remember { mutableStateOf("") }
                var selectedType by remember { mutableStateOf("workouts") }
                val types = listOf("workouts" to "🏋️", "steps" to "🚶", "protein" to "🥩", "water" to "💧", "streak" to "🔥")
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Challenge name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            types.forEach { (t, emoji) ->
                                FilterChip(selected = selectedType == t, onClick = { selectedType = t }, label = { Text("$emoji $t") })
                            }
                        }
                        val defaults = mapOf("workouts" to Pair(10.0, "sessions"), "steps" to Pair(70000.0, "steps"), "protein" to Pair(1000.0, "grams"), "water" to Pair(21000.0, "ml"), "streak" to Pair(7.0, "days"))
                        val (target, unit) = defaults[selectedType] ?: Pair(10.0, "units")
                        Button(onClick = {
                            if (title.isNotBlank()) scope.launch {
                                vm.repository.createChallenge(mapOf("title" to title, "type" to selectedType, "targetValue" to target, "unit" to unit, "durationDays" to 7))
                                showCreate = false
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Create 7-day Challenge") }
                    }
                }
            }
        }

        if (challenges.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🏆", fontSize = 48.sp)
                        Text("No active challenges", style = MaterialTheme.typography.bodyMedium)
                        Text("Create one and invite your friends!", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        items(challenges) { ch ->
            val type = ch["type"] as? String ?: ""
            val target = (ch["targetValue"] as? Number)?.toDouble() ?: 0.0
            val participants = (ch["participants"] as? List<*>)?.filterIsInstance<Map<String, Any?>>() ?: emptyList()
            val emoji = when (type) { "workouts" -> "🏋️"; "steps" -> "🚶"; "protein" -> "🥩"; "water" -> "💧"; "streak" -> "🔥"; else -> "🏆" }
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(emoji, fontSize = 24.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(ch["title"] as? String ?: "Challenge", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text("Target: ${target.toInt()} ${ch["unit"] ?: ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    participants.forEachIndexed { i, p ->
                        val user = p["user"] as? Map<*, *>
                        val current = (p["currentValue"] as? Number)?.toDouble() ?: 0.0
                        val progress = (current / target).coerceIn(0.0, 1.0).toFloat()
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            val medal = when (i) { 0 -> "🥇"; 1 -> "🥈"; 2 -> "🥉"; else -> "${i + 1}." }
                            Text(medal, modifier = Modifier.width(28.dp))
                            Column(Modifier.weight(1f)) {
                                Text("${user?.get("firstName") ?: "You"}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(6.dp), trackColor = MaterialTheme.colorScheme.surfaceVariant)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text("${current.toInt()}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardTab(vm: SocialViewModel) {
    val board = remember { mutableStateListOf<Map<String, Any?>>() }

    LaunchedEffect(Unit) {
        vm.repository.leaderboard().getOrNull()?.let { data ->
            (data["leaderboard"] as? List<*>)?.filterIsInstance<Map<String, Any?>>()?.let { board.addAll(it) }
        }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { Text("📊 Weekly Leaderboard", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        item { Text("Score = workouts×10 + protein/10 + water/500ml", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }

        if (board.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📊", fontSize = 48.sp)
                        Text("Add friends to see the leaderboard", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        itemsIndexed(board) { i, entry ->
            val isMe = entry["isMe"] as? Boolean ?: false
            val medal = when (i) { 0 -> "🥇"; 1 -> "🥈"; 2 -> "🥉"; else -> "#${i + 1}" }
            Card(
                Modifier.fillMaxWidth(),
                colors = if (isMe) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer) else CardDefaults.cardColors(),
                shape = RoundedCornerShape(12.dp),
            ) {
                Row(Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(medal, fontSize = if (i < 3) 28.sp else 16.sp, modifier = Modifier.width(40.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${entry["name"]}${if (isMe) " (You)" else ""}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isMe) FontWeight.Bold else FontWeight.Normal,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("🏋️ ${entry["workouts"]}", style = MaterialTheme.typography.bodySmall)
                            Text("🥩 ${entry["proteinG"]}g", style = MaterialTheme.typography.bodySmall)
                            Text("💧 ${(entry["waterMl"] as? Number)?.toInt()?.div(1000.0)}L", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${entry["score"]}", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Text("pts", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun PartnerTab(vm: SocialViewModel) {
    val scope = rememberCoroutineScope()
    val friends = remember { mutableStateListOf<Map<String, Any?>>() }
    var workout by remember { mutableStateOf<Map<String, Any?>?>(null) }

    LaunchedEffect(Unit) {
        vm.repository.friends().getOrNull()?.let { data ->
            (data["friends"] as? List<*>)?.filterIsInstance<Map<String, Any?>>()?.let { friends.addAll(it) }
        }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("🤝 Partner Workout", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        item { Text("Pick a friend to generate a workout you can do together", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }

        if (friends.isEmpty()) {
            item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🤝", fontSize = 48.sp)
                        Text("Add friends first to unlock partner workouts", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        items(friends) { friend ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${friend["firstName"]} ${friend["lastName"]}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Button(onClick = {
                        scope.launch {
                            vm.repository.partnerWorkout(friend["id"] as String).getOrNull()?.let { data ->
                                workout = data["workout"] as? Map<String, Any?>
                            }
                        }
                    }) { Text("Generate") }
                }
            }
        }

        if (workout != null) {
            item {
                Spacer(Modifier.height(8.dp))
                Text("💪 Today's Partner Workout", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("Duration: ${workout!!["duration"]} • ${workout!!["level"]}", style = MaterialTheme.typography.bodySmall)
            }
            val exercises = (workout!!["exercises"] as? List<*>)?.filterIsInstance<Map<String, Any?>>() ?: emptyList()
            itemsIndexed(exercises) { i, ex ->
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${i + 1}", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp), textAlign = TextAlign.Center)
                            Spacer(Modifier.width(8.dp))
                            Text(ex["name"] as? String ?: "", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Text("${ex["sets"]} sets × ${ex["reps"]}  •  Rest: ${ex["rest"]}", style = MaterialTheme.typography.bodyMedium)
                        Text("👤 Person A: ${ex["personA"]}  |  👤 Person B: ${ex["personB"]}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                        Text("💡 ${ex["notes"]}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
