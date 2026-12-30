package com.nutriai.ui.move

import org.junit.Assert.*
import org.junit.Test

class GripAdaptationTest {
    @Test
    fun `bicep curl returns EZ bar tip`() {
        val tip = GripAdaptation.forExercise("Barbell Bicep Curl")
        assertNotNull(tip)
        assertTrue(tip!!.contains("EZ-bar"))
    }

    @Test
    fun `hammer curl returns neutral grip tip`() {
        val tip = GripAdaptation.forExercise("Dumbbell Hammer Curl")
        assertNotNull(tip)
        assertTrue(tip!!.contains("neutral grip"))
    }

    @Test
    fun `bench press returns dumbbell tip`() {
        val tip = GripAdaptation.forExercise("Barbell Bench Press")
        assertNotNull(tip)
        assertTrue(tip!!.contains("dumbbells") || tip.contains("Dumbbells"))
    }

    @Test
    fun `pull up returns neutral grip tip`() {
        val tip = GripAdaptation.forExercise("Pull Ups")
        assertNotNull(tip)
        assertTrue(tip!!.contains("neutral"))
    }

    @Test
    fun `deadlift returns mixed grip tip`() {
        val tip = GripAdaptation.forExercise("Barbell Deadlift")
        assertNotNull(tip)
        assertTrue(tip!!.contains("Mixed grip"))
    }

    @Test
    fun `lateral raise returns light weight tip`() {
        val tip = GripAdaptation.forExercise("Dumbbell Lateral Raise")
        assertNotNull(tip)
        assertTrue(tip!!.contains("Light weight"))
    }

    @Test
    fun `plank returns fists or handles tip`() {
        val tip = GripAdaptation.forExercise("Plank Hold")
        assertNotNull(tip)
        assertTrue(tip!!.contains("fists") || tip.contains("handles"))
    }

    @Test
    fun `unknown exercise returns null`() {
        val tip = GripAdaptation.forExercise("Stretching")
        assertNull(tip)
    }

    @Test
    fun `case insensitive matching`() {
        assertNotNull(GripAdaptation.forExercise("BENCH PRESS"))
        assertNotNull(GripAdaptation.forExercise("bicep curl"))
        assertNotNull(GripAdaptation.forExercise("Cable Pushdown"))
    }
}
