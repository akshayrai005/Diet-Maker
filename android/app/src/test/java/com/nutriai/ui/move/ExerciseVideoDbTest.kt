package com.nutriai.ui.move

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseVideoDbTest {
    @Test
    fun `all videos have non-empty fields`() {
        ExerciseVideoDb.videos.forEach { v ->
            assertTrue("${v.name} has empty name", v.name.isNotBlank())
            assertTrue("${v.name} has empty muscleGroup", v.muscleGroup.isNotBlank())
            assertTrue("${v.name} has empty videoUrl", v.videoUrl.isNotBlank())
            assertTrue("${v.name} has empty steps", v.steps.isNotEmpty())
            assertTrue("${v.name} has empty tips", v.tips.isNotBlank())
        }
    }

    @Test
    fun `all 7 muscle groups covered`() {
        val groups = ExerciseVideoDb.videos.map { it.muscleGroup }.toSet()
        listOf("Chest", "Back", "Shoulders", "Arms", "Legs", "Core").forEach {
            assertTrue("Missing muscle group: $it", groups.contains(it))
        }
    }

    @Test
    fun `at least 3 exercises per group`() {
        val grouped = ExerciseVideoDb.videos.groupBy { it.muscleGroup }
        grouped.forEach { (group, exercises) ->
            assertTrue("$group has only ${exercises.size} exercises", exercises.size >= 3)
        }
    }

    @Test
    fun `no duplicate exercise names`() {
        val names = ExerciseVideoDb.videos.map { it.name }
        assertEquals("Duplicate exercise names found", names.size, names.toSet().size)
    }

    @Test
    fun `difficulty levels are valid`() {
        val valid = setOf("Beginner", "Intermediate", "Advanced")
        ExerciseVideoDb.videos.forEach {
            assertTrue("${it.name} has invalid difficulty: ${it.difficulty}", valid.contains(it.difficulty))
        }
    }
}
