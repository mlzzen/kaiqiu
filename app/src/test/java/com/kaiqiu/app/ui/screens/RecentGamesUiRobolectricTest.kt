package com.kaiqiu.app.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import com.kaiqiu.app.data.UserGame
import com.kaiqiu.app.data.toUserGame
import com.kaiqiu.app.ui.KaiqiuTheme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Isolated render + interaction test for the recent-games table. It uses the
 * real API response snapshot so we can verify opponent / score / date clicks
 * without needing a real logged-in account.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class RecentGamesUiRobolectricTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun gamesFixture(): List<UserGame> {
        val stream = javaClass.classLoader!!.getResourceAsStream("fixtures/user_games.json")!!
        val root = JSONObject(stream.bufferedReader(Charsets.UTF_8).use { it.readText() })
        return root.getJSONObject("data").getJSONArray("data").let { array ->
            (0 until array.length()).map { array.getJSONObject(it).toUserGame() }
        }
    }

    private fun screenshot(name: String) {
        composeRule.waitForIdle()
        val view = composeRule.activity.window.decorView
        val width = view.width.takeIf { it > 0 } ?: 720
        val height = view.height.takeIf { it > 0 } ?: 1560
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        composeRule.runOnUiThread { view.draw(Canvas(bitmap)) }
        val directory = File("build/ui-screens").apply { mkdirs() }
        FileOutputStream(File(directory, "$name.png")).use { output ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
        }
        println("UI screenshot: ${File(directory, "$name.png").absolutePath} (${bitmap.width}x${bitmap.height})")
    }

    @Test
    fun recentGames_opponentScoreAndDateOpenTheirTargets() {
        assumeTrue("Set KAIQIU_LIVE=1 to run the Robolectric UI tests", System.getenv("KAIQIU_LIVE") == "1")
        val games = gamesFixture()
        val openedUsers = mutableListOf<String>()
        val openedGames = mutableListOf<String>()
        val openedEvents = mutableListOf<String>()

        composeRule.setContent {
            KaiqiuTheme(darkTheme = false) {
                Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                    RecentGamesCard(
                        uid = "15865",
                        state = UserProfileUiState(
                            uid = "15865",
                            loading = false,
                            games = games,
                            gamesEndReached = true,
                        ),
                        onOpenUser = { openedUsers += it },
                        onOpenGame = { openedGames += it },
                        onOpenEvent = { openedEvents += it },
                        onLoadMore = {},
                        onRetry = {},
                    )
                }
            }
        }
        composeRule.waitForIdle()
        screenshot("13_recent_games")

        // Opponent name -> player profile.
        composeRule.onAllNodesWithText("王楚钦")[0].performClick()
        assertEquals(listOf("54760"), openedUsers)
        assertTrue(openedGames.isEmpty())
        assertTrue(openedEvents.isEmpty())

        // Score pill -> concrete match detail.
        composeRule.onAllNodesWithText("3:1")[0].performClick()
        assertEquals(listOf("19737894"), openedGames)

        // Date -> event detail.
        composeRule.onAllNodesWithText("2025-11-14")[0].performClick()
        assertEquals(listOf("150103"), openedEvents)

        // The three interaction targets stay independent.
        assertEquals(listOf("54760"), openedUsers)
        assertEquals(listOf("19737894"), openedGames)
    }
}
