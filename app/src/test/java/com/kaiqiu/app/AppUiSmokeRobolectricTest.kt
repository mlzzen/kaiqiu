package com.kaiqiu.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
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
 * Optional UI smoke test that drives the real Activity against the public API
 * inside Robolectric's native graphics environment. Screenshots are written to
 * app/build/ui-screens/ for manual visual inspection.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xhdpi")
class AppUiSmokeRobolectricTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun waitForAnyText(vararg substrings: String, timeoutMillis: Long = 60_000): String {
        var found: String? = null
        composeRule.waitUntil(timeoutMillis) {
            found = substrings.firstOrNull { substring ->
                composeRule.onAllNodes(hasText(substring, substring = true)).fetchSemanticsNodes().isNotEmpty()
            }
            found != null
        }
        return found ?: substrings.first()
    }

    private fun waitForExactText(text: String, timeoutMillis: Long = 30_000) {
        composeRule.waitUntil(timeoutMillis) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun clickDetailTab(label: String) {
        composeRule.onAllNodes(hasText(label) and hasClickAction())[0]
            .performScrollTo()
            .performClick()
    }

    private fun swipeContentUp() {
        composeRule.onAllNodes(androidx.compose.ui.test.hasScrollAction())[0].performTouchInput {
            swipeUp(startY = height * 0.72f, endY = height * 0.28f, durationMillis = 280L)
        }
        composeRule.waitForIdle()
    }

    private fun screenshot(name: String) {
        val directory = File("build/ui-screens").apply { mkdirs() }
        composeRule.waitForIdle()
        val view = composeRule.activity.window.decorView
        val width = view.width.takeIf { it > 0 } ?: 720
        val height = view.height.takeIf { it > 0 } ?: 1560
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        composeRule.runOnUiThread {
            view.draw(Canvas(bitmap))
        }
        FileOutputStream(File(directory, "$name.png")).use { output ->
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
        }
        println("UI screenshot: ${File(directory, "$name.png").absolutePath} (${bitmap.width}x${bitmap.height})")
    }

    @Test
    fun liveHomeSearchAndEventDetail_smoke() {
        assumeTrue("Set KAIQIU_LIVE=1 to run the UI smoke test", System.getenv("KAIQIU_LIVE") == "1")

        waitForAnyText("人参加")
        waitForAnyText("近期赛事")
        screenshot("01_home")

        // Bottom navigation -> Search.
        composeRule.onAllNodesWithText("搜索")[0].performClick()
        waitForAnyText("找比赛、找球馆、找球友")
        waitForAnyText("人参加", timeoutMillis = 30_000)
        screenshot("02_search")

        // Search for a completed event by its title keyword.
        composeRule.onNode(hasSetTextAction()).performTextInput("疯狂星期四")
        composeRule.onNode(hasSetTextAction()).performImeAction()
        waitForAnyText("乒乓阵地", timeoutMillis = 30_000)
        screenshot("03_search_results")

        // Scrolling down must fold the big search/filter header into a slim bar.
        swipeContentUp()
        waitForExactText("筛选", timeoutMillis = 10_000)
        composeRule.waitForIdle()
        screenshot("03b_search_collapsed")

        // Tapping the compact keyword pill expands the header and scrolls back to the top.
        composeRule.onAllNodesWithText("疯狂星期四")[0].performClick()
        waitForAnyText("找比赛、找球馆、找球友")
        composeRule.waitForIdle()
        waitForAnyText("乒乓阵地", timeoutMillis = 30_000)
        screenshot("03c_search_restored")

        // Open the completed event card and verify the detail page renders.
        composeRule.onAllNodes(hasText("乒乓阵地", substring = true))[0].performClick()
        waitForAnyText("赛事详情")
        waitForAnyText("比赛项目")
        screenshot("04_event_detail")

        // Results tab: group matrix + knockout list.
        clickDetailTab("成绩")
        val resultsState = waitForAnyText("小组循环赛", "暂无成绩信息", timeoutMillis = 30_000)
        if (resultsState == "小组循环赛") {
            swipeContentUp()
        }
        screenshot("05_event_results")

        // Honors tab.
        clickDetailTab("名次")
        val honorsState = waitForAnyText("冠军", "暂无获奖信息", timeoutMillis = 30_000)
        if (honorsState == "冠军") {
            swipeContentUp()
        }
        screenshot("06_event_honors")

        // Rating changes tab.
        clickDetailTab("积分")
        val scoresState = waitForAnyText("积分变化", "暂无积分变化", timeoutMillis = 30_000)
        if (scoresState == "积分变化") {
            swipeContentUp()
        }
        screenshot("07_event_scores")

        // Return to Search, then visit the leaderboard and guest profile.
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        waitForAnyText("找比赛、找球馆、找球友")
        composeRule.onAllNodesWithText("排行")[0].performClick()
        waitForAnyText("完整榜单", timeoutMillis = 30_000)
        screenshot("08_ranking")

        composeRule.onAllNodesWithText("我的")[0].performClick()
        waitForAnyText("登录开球网")
        screenshot("09_profile_guest")
        composeRule.onAllNodesWithText("账号登录")[0].performClick()
        waitForAnyText("欢迎回来")
        screenshot("10_login")

        // Back to the guest profile, then explore arenas and players.
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        waitForAnyText("登录开球网")
        composeRule.onAllNodesWithText("搜索")[0].performClick()
        waitForAnyText("找比赛、找球馆、找球友")

        composeRule.onAllNodesWithText("球馆")[0].performClick()
        waitForAnyText("搜索球馆名称")
        composeRule.onNode(hasSetTextAction()).performTextInput("乒乓")
        composeRule.onNode(hasSetTextAction()).performImeAction()
        waitForAnyText("距你", "没有找到相关球馆", timeoutMillis = 30_000)
        screenshot("11_arena_search")

        composeRule.onAllNodesWithText("距你", substring = true)[0].performClick()
        waitForAnyText("球馆详情")
        waitForAnyText("球馆信息", timeoutMillis = 30_000)
        screenshot("12_arena_detail")
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        waitForAnyText("找比赛、找球馆、找球友")

        composeRule.onAllNodesWithText("选手")[0].performClick()
        waitForAnyText("搜索你关注的球手", "最近搜索")
        screenshot("13_player_intro")

        composeRule.onNode(hasSetTextAction()).performTextInput("樊振东")
        composeRule.onNode(hasSetTextAction()).performImeAction()
        waitForAnyText("当前积分", timeoutMillis = 30_000)
        screenshot("14_player_results")

        // Player profile requires login; the native screen should explain this instead of crashing.
        composeRule.onAllNodesWithText("当前积分")[0].performClick()
        waitForAnyText("登录后查看选手主页", timeoutMillis = 30_000)
        screenshot("15_user_profile_gate")
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        waitForAnyText("找比赛、找球馆、找球友")

        // Switch to dark mode from the guest profile and verify the home tab re-themes.
        composeRule.onAllNodesWithText("我的")[0].performClick()
        waitForAnyText("登录开球网")
        composeRule.onAllNodes(hasContentDescription("切换外观模式"))[0].performClick()
        waitForAnyText("外观模式")
        composeRule.onAllNodesWithText("深色")[0].performClick()
        waitForAnyText("登录开球网")
        screenshot("16_profile_guest_dark")
        composeRule.onAllNodesWithText("首页")[0].performClick()
        waitForAnyText("近期赛事")
        waitForAnyText("人参加", timeoutMillis = 30_000)
        screenshot("17_home_dark")
    }
}
