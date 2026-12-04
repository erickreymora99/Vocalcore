package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.ChoralCatalog
import com.example.model.ExerciseCategory
import com.example.model.ExerciseEvent
import com.example.model.ExerciseStyle
import com.example.model.RoutineShareCodec
import com.example.model.RoutineStep
import com.example.model.SweepDirection
import com.example.model.VocalExercise
import com.example.model.VocalRoutine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("VocalCor", appName)
  }

  @Test
  fun `routine share codec round trips embedded custom pattern`() {
    val customPat = VocalExercise(
      index = ChoralCatalog.exercises.size,
      id = "custom_pat_42",
      name = "Arpegio de prueba",
      category = ExerciseCategory.RESONANCE,
      style = ExerciseStyle.LEGATO,
      goal = "Objetivo",
      how = "Cómo",
      avoid = "Evita",
      dirGoal = "Dir objetivo",
      dirHow = "Dir cómo",
      dirAvoid = "Dir evita",
      events = listOf(
        ExerciseEvent(listOf(0), 1f, syllable = "ma", vowel = "a", scaleDegree = "1"),
        ExerciseEvent(listOf(4), 1f, syllable = "me", vowel = "e", scaleDegree = "3"),
        ExerciseEvent(listOf(7), 2f, syllable = "mi", vowel = "i", scaleDegree = "5")
      ),
      tailBeats = 1f,
      scalePatternLabel = "1–3–5",
      defaultBpm = 92
    )
    val routine = VocalRoutine(
      id = "custom_99",
      name = "Rutina con patrón",
      accentColor = androidx.compose.ui.graphics.Color(0xFFD97706),
      description = "Prueba",
      tags = listOf("Propia"),
      steps = listOf(
        RoutineStep(0, 92, 6, SweepDirection.UP_DOWN, customPat.name, customExerciseId = customPat.id)
      )
    )
    val encoded = RoutineShareCodec.encode(routine, listOf(customPat))
    assertTrue(encoded.startsWith("VOCALCOR1:"))
    val decoded = RoutineShareCodec.decode(encoded)
    assertNotNull(decoded)
    assertEquals(1, decoded!!.sharedPatterns.size)
    assertEquals(customPat.name, decoded.sharedPatterns.first().name)
    assertEquals(3, decoded.sharedPatterns.first().events.size)
    assertEquals(decoded.sharedPatterns.first().tempId, decoded.steps.first().customExerciseId)
  }
}
