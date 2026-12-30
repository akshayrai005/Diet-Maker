package com.nutriai.ui.move

import org.junit.Assert.*
import org.junit.Test

class YouTubeTutorialsTest {
    @Test
    fun `bench press returns YouTube link`() {
        val result = YouTubeTutorials.forExercise("Barbell Bench Press")
        assertNotNull(result)
        assertTrue(result!!.second.startsWith("https://www.youtube.com/results"))
        assertTrue(result.second.contains("bench+press"))
    }

    @Test
    fun `squat variants all match`() {
        assertNotNull(YouTubeTutorials.forExercise("Back Squat"))
        assertNotNull(YouTubeTutorials.forExercise("Front Squat"))
        assertNotNull(YouTubeTutorials.forExercise("Goblet Squat"))
    }

    @Test
    fun `deadlift variants match`() {
        assertNotNull(YouTubeTutorials.forExercise("Deadlift"))
        assertNotNull(YouTubeTutorials.forExercise("Romanian Deadlift"))
        assertNotNull(YouTubeTutorials.forExercise("Sumo Deadlift"))
    }

    @Test
    fun `unknown exercise returns null`() {
        assertNull(YouTubeTutorials.forExercise("Neck Stretch"))
    }

    @Test
    fun `title is descriptive`() {
        val result = YouTubeTutorials.forExercise("Pull Ups")
        assertNotNull(result)
        assertTrue(result!!.first.isNotBlank())
        assertFalse(result.first.contains("http"))
    }

    @Test
    fun `all 30 exercises have valid URLs`() {
        val exercises = listOf(
            "Bench Press", "Squat", "Deadlift", "Overhead Press", "Barbell Row",
            "Pull Up", "Bicep Curl", "Tricep Pushdown", "Lateral Raise", "Face Pull",
            "Hip Thrust", "Lunge", "Cable Crossover", "Lat Pulldown", "Cable Row",
            "Dip", "Plank", "Farmer Walk", "Hammer Curl", "Wrist Curl",
            "Calf Raise", "Push Up", "Shrug", "Leg Press", "Leg Curl",
            "Leg Extension", "Crunch", "Russian Twist", "Mountain Climber", "Arnold Press"
        )
        exercises.forEach { ex ->
            val result = YouTubeTutorials.forExercise(ex)
            assertNotNull("Missing tutorial for: $ex", result)
        }
    }
}
