package br.com.malhou.debug

import android.os.Looper
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import br.com.malhou.MainActivity
import br.com.malhou.MalhouApp
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Walks the real app (real database, real navigation) and saves a print of each step. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class RealFlowShotsTest {
    @get:Rule val compose = createEmptyComposeRule()

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun routineFlow() {
        assumeTrue(System.getProperty("malhou.shots") == "true")
        val app = ApplicationProvider.getApplicationContext<MalhouApp>()
        val repo = app.container.repository
        runBlocking {
            repo.saveBirthDate("1990-05-10")
            repo.acceptTerms()
            repo.rememberDisplayName("Patrick")
            repo.acknowledgeFirstLogWarning()
        }
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            fun shot(name: String) {
                shadowOf(Looper.getMainLooper()).idle()
                compose.waitForIdle()
                scenario.onActivity { it.window.decorView.captureRoboImage("build/shots/real/$name.png") }
            }

            fun waitText(text: String) = compose.waitUntilAtLeastOneExists(hasText(text, substring = true), 10_000)
            waitText("MONTAR")
            shot("01_home_new")
            compose.onNodeWithText("MONTAR", substring = true).performClick()
            waitText("Nova ficha")
            shot("02_routines_empty")
            runBlocking {
                val routineId = repo.createRoutine("Costas e bíceps")
                repo.createRoutine("Pernas")
                val ids = repo.catalog.availableExercises(emptySet()).take(3).map { it.id }
                repo.addRoutineExercises(routineId, ids)
                val items = repo.observeRoutineExercises(routineId).first()
                repo.linkRoutineWithNext(routineId, items[0].exerciseId)
            }
            waitText("Costas e bíceps")
            shot("04_routines")
            compose.onNodeWithText("Costas e bíceps").performClick()
            waitText("Treinar agora")
            shot("06_routine_filled")
            scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            shadowOf(Looper.getMainLooper()).idle()
            scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            waitText("COSTAS")
            shot("07_home_today")
            compose.onNodeWithText("COSTAS E BÍCEPS").performClick()
            waitText("SÉRIE")
            shot("08_workout")
            compose.onAllNodesWithContentDescription("Marcar série 1").onFirst().performClick()
            shot("08b_biset_after_a1")
            compose.onAllNodesWithContentDescription("Marcar série 1").onFirst().performClick()
            waitText("Pular")
            shot("09_rest")
            compose.onNodeWithText("Pular").performClick()
            shot("10_after_rest")
            compose.onNodeWithText("Encerrar treino").performClick()
            waitText("Compartilhar")
            shot("11_done")
            compose.onNodeWithText("Voltar para o início").performClick()
            waitText("SUA SEQUÊNCIA")
            shot("12_home_after")
        }
    }
}
