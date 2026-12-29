package com.nutriai.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.nutriai.data.AppRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Fires when an exact alarm ([ReminderScheduler]) lands on a reminder's clock time. It posts the
 * notification and immediately re-arms the SAME reminder for its next occurrence (tomorrow / next
 * weekly day). This exact-alarm + self-re-arm loop is what fixes the old WorkManager behaviour where
 * Doze batched every delayed job and released them together in one maintenance window - so reminders
 * all arrived at once, or late. Exact alarms fire at the real clock time, one at a time.
 */
class AlarmReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface AlarmEntryPoint {
        fun repository(): AppRepository
        fun reminderPrefs(): ReminderPrefs
    }

    private val slotMap = mapOf(
        "meal_wakeup" to "wakeup", "meal_breakfast" to "breakfast",
        "meal_midmorning" to "midmorning", "meal_lunch" to "lunch",
        "meal_evening" to "eveningsnack", "meal_dinner" to "dinner",
        "meal_bedtime" to "bedtime",
    )

    override fun onReceive(context: Context, intent: Intent) {
        val key = intent.getStringExtra(ReminderNotifier.KEY_JOB_KEY).orEmpty()
        val fallbackTitle = intent.getStringExtra(ReminderNotifier.KEY_TITLE) ?: return
        val fallbackText = intent.getStringExtra(ReminderNotifier.KEY_TEXT).orEmpty()
        val notifId = intent.getIntExtra(ReminderNotifier.KEY_NOTIF_ID, fallbackTitle.hashCode())
        val tab = intent.getIntExtra(ReminderNotifier.KEY_TAB, 0)

        val isMeal = key.startsWith("meal_")
        val isWorkout = key == ReminderCatalog.WORKOUT_KEY

        if (isMeal || isWorkout) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.Default).launch {
                try {
                    val ep = EntryPointAccessors.fromApplication(context.applicationContext, AlarmEntryPoint::class.java)
                    val repo = ep.repository()
                    val name = ep.reminderPrefs().getUserName().ifBlank { "champ" }

                    if (isMeal) {
                        val (title, text) = dynamicMealText(repo, key, name, fallbackTitle, fallbackText)
                        ReminderNotifier.post(context, key, title, text, notifId, tab)
                    } else {
                        val (title, text) = dynamicWorkoutText(repo, name)
                        ReminderNotifier.post(context, key, title, text, notifId, tab)
                        val (h, m) = ep.reminderPrefs().workoutTime()
                        runCatching { ReminderScheduler.schedule(context, ReminderCatalog.workoutJob(h, m)) }
                    }

                    // Re-arm meal for tomorrow
                    if (isMeal) {
                        ReminderCatalog.jobByKey(key)?.let { runCatching { ReminderScheduler.schedule(context, it) } }
                    }
                } finally {
                    pending.finish()
                }
            }
        } else {
            ReminderNotifier.post(context, key, fallbackTitle, fallbackText, notifId, tab)

            when {
                key.startsWith(ReminderNotifier.MED_KEY_PREFIX) -> {
                    val h = intent.getIntExtra(ReminderNotifier.KEY_HOUR, -1)
                    val m = intent.getIntExtra(ReminderNotifier.KEY_MINUTE, -1)
                    if (h in 0..23 && m in 0..59) {
                        runCatching { ReminderScheduler.schedule(context, ReminderJob(key, h, m, fallbackTitle, fallbackText, tab = tab)) }
                    }
                }
                else -> ReminderCatalog.jobByKey(key)?.let { runCatching { ReminderScheduler.schedule(context, it) } }
            }
        }
    }

    private suspend fun dynamicMealText(
        repo: AppRepository, key: String, name: String,
        fallbackTitle: String, fallbackText: String,
    ): Pair<String, String> {
        val slot = slotMap[key] ?: return fallbackTitle to fallbackText
        val schedule = runCatching { repo.dailySchedule().getOrNull() }.getOrNull()
        val block = schedule?.schedule?.blocks?.firstOrNull {
            it.mealSlot?.lowercase() == slot || it.type == "meal" && it.title.lowercase().contains(slot)
        }
        return if (block != null && block.detail.isNotBlank()) {
            val emoji = block.emoji.ifBlank { "🍽️" }
            "$emoji $name, ${block.title}" to "${block.detail}. Log it to stay on track!"
        } else {
            fallbackTitle to "$name, $fallbackText"
        }
    }

    private suspend fun dynamicWorkoutText(repo: AppRepository, name: String): Pair<String, String> {
        val plan = runCatching { repo.exercisePlanFull().getOrNull() }.getOrNull()
        val today = plan?.plan?.days?.firstOrNull { it.label?.startsWith("Today") == true }
        return if (today != null && !today.rest && today.exercises.isNotEmpty()) {
            val exercises = today.exercises.take(3).joinToString(", ") { it.name }
            val more = if (today.exercises.size > 3) " +${today.exercises.size - 3} more" else ""
            "🏋️ $name, ${today.focus} in 10 min!" to "$exercises$more. Get your water bottle ready. 💪"
        } else {
            "🏋️ $name, workout in 10 min!" to "Time to train. Tap to see today's plan."
        }
    }
}
