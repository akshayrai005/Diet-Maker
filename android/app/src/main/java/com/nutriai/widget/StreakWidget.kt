package com.nutriai.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.nutriai.R

class StreakWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (widgetId in appWidgetIds) {
            val prefs = context.getSharedPreferences("kaizen_widget", Context.MODE_PRIVATE)
            val streak = prefs.getInt("streak_days", 0)
            val calories = prefs.getInt("today_calories", 0)
            val protein = prefs.getInt("today_protein", 0)
            val water = prefs.getInt("today_water", 0)
            val workout = prefs.getBoolean("today_workout", false)

            val views = RemoteViews(context.packageName, R.layout.widget_streak)
            views.setTextViewText(R.id.streakCount, "$streak")
            views.setTextViewText(R.id.streakLabel, if (streak == 1) "day streak" else "days streak")
            views.setTextViewText(R.id.caloriesText, "${calories}kcal")
            views.setTextViewText(R.id.proteinText, "${protein}g protein")
            views.setTextViewText(R.id.waterText, "${water}ml water")
            views.setTextViewText(R.id.workoutText, if (workout) "✅ Workout done" else "🏋️ Workout pending")

            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
