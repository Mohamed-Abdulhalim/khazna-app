package pro.halim.khazna

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import pro.halim.khazna.data.Entry
import pro.halim.khazna.data.Progress
import pro.halim.khazna.data.ProgressCodec
import pro.halim.khazna.data.Review
import pro.halim.khazna.ui.LocalMotion

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w393dp-h873dp-420dpi")
class ScreensTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val today = LocalDate.now().toEpochDay()
    private lateinit var model: KhaznaViewModel

    private fun start(progress: Progress? = null) {
        if (progress != null) {
            app.getSharedPreferences("khazna", Context.MODE_PRIVATE).edit()
                .putString("progress", ProgressCodec.encode(progress)).commit()
        }
        model = KhaznaViewModel(app)
        rule.setContent {
            CompositionLocalProvider(LocalMotion provides false) { KhaznaApp(model) }
        }
    }

    private fun shot(name: String) {
        rule.waitForIdle()
        val file = File("build/shots/$name.png").apply { parentFile!!.mkdirs() }
        rule.runOnUiThread {
            val view = rule.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun swipe() {
        rule.onRoot().performTouchInput { swipeUp(startY = height * 0.7f, endY = height * 0.25f, durationMillis = 180) }
        rule.waitForIdle()
    }

    @Test
    fun aWholeDay() {
        start()
        rule.onNodeWithText("1 of 5").assertIsDisplayed()
        shot("1-story")
        rule.onAllNodesWithContentDescription("Save card").onFirst().performClick()
        assertTrue("float" in model.progress.saved)
        rule.onAllNodesWithText("What to do about it").onFirst().performClick()
        rule.onNodeWithText("The move").assertIsDisplayed()
        shot("2-move")
        rule.onNodeWithText("Back to the deck").performClick()
        swipe()
        rule.onNodeWithText("2 of 5").assertIsDisplayed()
        shot("3-principle")
        swipe()
        rule.onNodeWithText("Choose first, then see the reasoning").assertIsDisplayed()
        shot("4-call")
        rule.onNodeWithText("Four clients, 9,000 a month each").performClick()
        rule.onNodeWithText("You bought insurance").assertIsDisplayed()
        shot("5-call-answered")
        swipe()
        shot("6-disagree")
        swipe()
        shot("7-trap")
        swipe()
        rule.onNodeWithText("Done for today").assertIsDisplayed()
        assertEquals(5, model.progress.seen.size)
        shot("8-closed")
        rule.onNodeWithText("Open the vault").performClick()
        shot("9-vault")
        rule.onNodeWithText("Every kind").performClick()
        shot("10-vault-filter")
        rule.onNodeWithText("A trap").performClick()
        rule.onNodeWithText("You haven’t saved any of this kind.").assertIsDisplayed()
        rule.onNodeWithText("A trap").performClick()
        rule.onNodeWithText("Every kind").performClick()
        rule.onAllNodesWithText("You can save perfectly and still lose over a third overnight").onFirst().performClick()
        shot("11-vault-card")
        assertEquals(model.progress, ProgressCodec.decode(app.getSharedPreferences("khazna", Context.MODE_PRIVATE).getString("progress", null)))
    }

    @Test
    fun aSlowShortSwipeStillTurnsThePage() {
        start()
        rule.onRoot().performTouchInput { swipeUp(startY = height * 0.7f, endY = height * 0.45f, durationMillis = 2500) }
        rule.onNodeWithText("2 of 5").assertIsDisplayed()
    }

    @Test
    fun aSavedCardComesBackAsAQuestion() {
        start(Progress(day = today - 1, seen = mapOf("fees" to today - 3), saved = mapOf("fees" to Review(0, today))))
        shot("12-question")
        rule.onNodeWithText("Show the answer").performClick()
        shot("13-answer")
        rule.onNodeWithText("I knew it").performClick()
        assertEquals(Review(1, today + 7), model.progress.saved["fees"])
        rule.onNodeWithText("Read the full card").assertIsDisplayed()
    }

    @Test
    fun deckSizeIsChosenFromADropdown() {
        start()
        rule.onNodeWithText("Vault").performClick()
        rule.onNode(hasScrollAction() and hasAnyDescendant(hasText("Saved cards")))
            .performScrollToNode(hasText("Update cards"))
        shot("14-vault-settings")
        rule.onNodeWithText("5 cards a day").performClick()
        rule.onNodeWithText("10 cards a day").performClick()
        assertEquals(10, model.progress.size)
        assertEquals(5, model.progress.deck.size)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-320dpi")
    fun theLongestCardsFitASmallPhone() {
        val ids = listOf("ltcm", "sunk", "keynes", "instalments")
        start(Progress(day = today, deck = ids.map { Entry(it, false) }, seen = emptyMap()))
        ids.forEachIndexed { i, id ->
            shot("small-${i + 1}-$id")
            if (id == "ltcm" || id == "keynes") rule.onAllNodesWithText("What to do about it").onFirst().assertIsDisplayed()
            swipe()
        }
    }

    @Test
    fun everyCardRenders() {
        val all = KhaznaViewModel(app).pack.cards.map { it.id }
        start(Progress(day = today, deck = all.map { Entry(it, false) }, size = 15))
        all.forEachIndexed { i, id ->
            rule.onNodeWithText("${i + 1} of ${all.size}").assertIsDisplayed()
            shot("card-${"%02d".format(i + 1)}-$id")
            swipe()
        }
    }
}
