package com.kaiqiu.app.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Optional read-only smoke test against the real public Kaiqiu API.
 * Run with:  KAIQIU_LIVE=1 ./gradlew :app:testDebugUnitTest --tests "*LiveApiSmokeTest"
 * It is skipped in ordinary offline test runs.
 */
class LiveApiSmokeTest {
    private val repository by lazy { KaiqiuRepository(ApiClient()) }

    @Test
    fun publicReadFlows_workEndToEnd() = runBlocking {
        assumeTrue("Set KAIQIU_LIVE=1 to run read-only live API smoke tests", System.getenv("KAIQIU_LIVE") == "1")

        val cities = repository.getCities()
        assertTrue(cities.size > 300)
        assertEquals("成都市", cities.first { it.id == "33008" }.name)

        val events = repository.getHomeEvents("成都市", 1)
        assertTrue(events.isNotEmpty())
        val firstEvent = events.first()
        assertTrue(firstEvent.id.isNotBlank())
        assertTrue(firstEvent.title.isNotBlank())
        println("LIVE home: ${events.size} events, first=${firstEvent.id} ${firstEvent.title.take(30)}")

        val detail = repository.getEventDetail(firstEvent.id)
        assertEquals(firstEvent.id, detail.detail.id)
        assertTrue(detail.detail.title.isNotBlank())
        assertTrue(detail.detail.items.isNotEmpty())
        println("LIVE detail: ${detail.detail.title.take(34)} items=${detail.detail.items.size}")

        // A completed event with populated results, schedule, honors and rating changes.
        val completedId = "286160"
        val itemId = "7243761"
        val schedule = repository.getSchedule(completedId, itemId)
        assertTrue(schedule.groups.size >= 9)
        val results = repository.getResults(completedId, itemId)
        assertTrue(results.groups.isNotEmpty())
        assertTrue(results.knockoutRounds.isNotEmpty())
        val honors = repository.getHonors(completedId, itemId)
        assertTrue(honors.isNotEmpty())
        val scoreChanges = repository.getScoreChanges(completedId, itemId)
        assertTrue(scoreChanges.size >= 50)
        println("LIVE completed event: groups=${results.groups.size}, rounds=${results.knockoutRounds.size}, honors=${honors.size}, scores=${scoreChanges.size}")

        val categories = repository.getRankingCategories("成都市")
        assertTrue(categories.isNotEmpty())
        val board = repository.getRankingBoard("成都市", categories.first().tid)
        assertEquals(100, board.rows.size)
        println("LIVE ranking: ${categories.size} categories, ${board.title}, top=${board.rows.first().name}")

        val players = repository.searchPlayers("樊振东", 1, "成都市")
        assertTrue(players.isNotEmpty())
        assertTrue(players.any { it.displayName.contains("樊振东") })
        println("LIVE player search: ${players.size} results")

        val arenas = repository.searchArenas("乒乓", 1)
        assertTrue(arenas.isNotEmpty())
        val arena = repository.getArenaDetail(arenas.first().id)
        assertTrue(arena.name.isNotBlank())
        println("LIVE arenas: ${arenas.size}, detail=${arena.name}")

        val games = repository.getUserGames("15865", 1)
        assertTrue(games.isNotEmpty())
        val game = repository.getGameDetail(games.first().gameId)
        assertTrue(game.current.gameId.isNotBlank())
        assertTrue(game.history.isNotEmpty())
        println("LIVE games: ${games.size}, game=${game.current.result1}:${game.current.result2} ${game.current.username1} vs ${game.current.username2}")

        // Search filters must be accepted by the live endpoint too.
        val searched = repository.searchEvents(
            query = "积分赛",
            page = 1,
            cityName = "成都市",
            distance = "",
            startDate = LocalDate.now().minusDays(30),
            endDate = LocalDate.now().plusDays(60),
            tags = emptySet(),
        )
        assertTrue(searched.isNotEmpty())
        println("LIVE search: ${searched.size} results for '积分赛'")

        assertNotNull(detail.detail.encodedDescription)
    }
}
