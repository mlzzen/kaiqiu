package com.kaiqiu.app.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelParsingTest {
    private fun fixture(name: String): JSONObject {
        val stream = javaClass.classLoader!!.getResourceAsStream("fixtures/$name")
        assertNotNull("Missing fixture: $name", stream)
        return JSONObject(stream!!.bufferedReader(Charsets.UTF_8).use { it.readText() })
    }

    @Test
    fun cities_areFlattenedFromLetterGroups() {
        val repository = KaiqiuRepository(ApiClient())
        val cityData = fixture("cities.json").get("data")
        val cities = repository.parseCities(cityData)

        assertEquals(361, cities.size)
        val chengdu = cities.firstOrNull { it.name == "成都市" }
        assertNotNull(chengdu)
        assertEquals("33008", chengdu!!.id)
        assertEquals("C", chengdu.letter)
        assertTrue(cities.any { it.name == "北京市" })
        // The view must be grouped alphabetically by the letter supplied by the API.
        val letters = cities.map { it.letter }
        assertEquals(letters.sorted(), letters)
    }

    @Test
    fun eventSummary_parsesCoreCardFieldsAndTags() {
        val rows = fixture("home.json").getJSONObject("data").getJSONArray("data")
        val first = rows.getJSONObject(0).toEventSummary()

        assertEquals("279594", first.id)
        assertEquals("报名中", first.status)
        assertEquals(EventState.OPEN, first.state)
        assertEquals(119, first.memberCount)
        assertEquals(165917, first.viewCount)
        assertEquals("1168公里", first.distance)
        assertEquals("星众星乒乓球国博赛事馆", first.arenaName)
        assertTrue(first.prize)
        assertEquals(listOf("大奖赛"), first.tags)
        assertTrue(first.posterUrl.startsWith("https://"))
        assertTrue((first.juliKm ?: 0.0) > 1000.0)
    }

    @Test
    fun eventDetail_parsesSelectedItemAndInfo() {
        val payload = fixture("event_detail.json").getJSONObject("data").toEventDetailPayload()
        val detail = payload.detail

        assertEquals("286160", detail.id)
        assertEquals("7243761", payload.selectedItemId)
        assertEquals(1, detail.items.size)
        assertEquals("疯狂星期四教练员杯", detail.items.first().name)
        assertEquals(75, detail.items.first().totalCount)
        assertEquals(57, detail.items.first().currentCount)
        assertEquals(5, detail.items.first().subCount)
        assertEquals("35.00", detail.items.first().fee)
        assertEquals(4, detail.items.first().qualifyCount)
        assertEquals("乒乓阵地·省体中心", detail.arenaName)
        assertEquals("Linki", detail.organizerName)
        assertEquals("13800000000", detail.mobile)
        assertTrue(detail.encodedDescription.startsWith("%3Ch2%3E"))
        assertEquals(9460, detail.viewCount)
    }

    @Test
    fun schedule_parsesTablesAndParticipants() {
        val schedule = fixture("event_groups.json").getJSONObject("data").toScheduleData("7243761")

        assertEquals(9, schedule.groups.size)
        assertEquals(7, schedule.groups.first().size)
        assertEquals("1", schedule.tableNumbers.first())
        assertEquals("10:30", schedule.startTimes.first())
        assertTrue(schedule.gamesReady)
        assertTrue(schedule.groups.flatten().any { it.uid == "408348" })
        assertTrue(schedule.groups.first().first().startTime != null)
    }

    @Test
    fun results_parseGroupMatrixKnockoutAndExtraRounds() {
        val results = fixture("event_results.json").getJSONObject("data").toResultsData("7243761")

        assertTrue(results.hasAny)
        assertEquals(9, results.groups.size)
        val firstGroup = results.groups.first()
        assertEquals(7, firstGroup.size)
        val firstRow = firstGroup.first()
        assertEquals("408348", firstRow.uid)
        assertEquals("408348", firstRow.viewId)
        assertTrue(firstRow.games.isNotEmpty())
        assertEquals(1, firstRow.colors["408348:447424"])
        assertEquals("1:2", firstRow.games["408348:408826"])

        assertEquals(6, results.knockoutRounds.size)
        assertEquals("1/32决赛", results.knockoutRounds.first().roundName)
        assertTrue(results.knockoutRounds.first().games.isNotEmpty())

        assertEquals(1, results.extraRounds.size)
        val extraGame = results.extraRounds.first().games.first()
        assertEquals("3,4名", extraGame.gameRemark)
        assertEquals("31301223", extraGame.gameId)
        assertEquals(2, extraGame.winnerSide)
    }

    @Test
    fun honors_andScoreChanges_parseRows() {
        val honors = parseHonorRows(fixture("event_honors.json").getJSONObject("data").getJSONArray("7243761"))
        assertEquals(8, honors.size)
        val firstHonor = honors.first()
        assertEquals("冠军", firstHonor.honor)
        assertEquals("孙一冉", firstHonor.name)
        assertEquals("1258503", firstHonor.uid)
        assertEquals("孙一冉", firstHonor.displayTitle)

        val scores = parseScoreChanges(
            fixture("event_score.json").getJSONObject("data").getJSONObject("sc").getJSONArray("7243761"),
        )
        assertEquals(57, scores.size)
        val firstScore = scores.first()
        assertEquals("381545", firstScore.uid)
        assertEquals("朱启精", firstScore.displayName)
        assertEquals("1922", firstScore.preScore)
        assertEquals("1945", firstScore.postScore)
        assertEquals(23, firstScore.changeInt)
    }

    @Test
    fun rankingBoard_mapsMetricSemanticsForDifferentTabs() {
        val board = fixture("top100.json").getJSONObject("data").toRankingBoard()
        assertEquals("开球网ChinaTT积分排行榜", board.title)
        assertEquals("历史最高", board.metricLabel)
        assertEquals(100, board.rows.size)
        val first = board.rows.first()
        assertEquals("朱雨玲", first.name)
        assertEquals("2564", first.score)
        assertEquals("2716", first.special)
        assertEquals("2564", first.primaryMetricFor("2"))
        assertEquals("历史最高 2716", first.secondaryMetricFor("2", board.metricLabel))

        val participation = RankingRow(uid = "1", name = "测试", score = "1621", special = "5354", sex = "1")
        assertEquals("5354", participation.primaryMetricFor("3"))
        assertEquals("当前积分 1621", participation.secondaryMetricFor("3", "比赛盘数"))
    }

    @Test
    fun userSearch_arenaAndArenaDetail_mapFields() {
        val user = fixture("users.json").getJSONObject("data").getJSONArray("data").getJSONObject(0).toUserSummary()
        assertEquals("15865", user.uid)
        assertEquals("樊振东", user.displayName)
        assertEquals("2944", user.score)
        assertEquals("3096", user.maxScore)
        assertEquals("男", user.genderLabel)

        val arena = fixture("arenas.json").getJSONObject("data").getJSONArray("data").getJSONObject(0).toArenaSummary()
        assertEquals("16333", arena.id)
        assertEquals("山东医药大学乒乓球馆", arena.name)
        assertTrue(arena.imageUrl.startsWith("https://"))
        assertTrue(arena.locationLabel.contains("莱山区"))

        val detail = fixture("arena_detail.json").getJSONObject("data").toArenaDetail()
        assertEquals("16333", detail.id)
        assertEquals("山东医药大学乒乓球馆", detail.name)
        assertEquals("山医药乒乓球馆", detail.shortName)
        assertEquals("曾晋哲", detail.contact)
        assertEquals("13800000000", detail.mobile)
        assertTrue(detail.imageUrl.startsWith("https://"))
        assertTrue(detail.latitude != null && detail.latitude!! > 30.0)
    }

    @Test
    fun gameDetail_parsesCurrentGameHistoryAndFallbackScores() {
        val detail = fixture("game_detail.json").getJSONObject("data").toGameDetail()
        val game = detail.current
        assertEquals("31301223", game.gameId)
        assertEquals("286160", game.eventId)
        assertEquals("成都胖胖熊", game.username1)
        assertEquals("抽象派黑马", game.username2)
        assertEquals("李庚", game.realname1)
        assertEquals("王智永", game.realname2)
        assertEquals("1", game.result1)
        assertEquals("2", game.result2)
        assertEquals(2, game.winnerSide)
        assertEquals("1891", game.beforeScore1)
        assertEquals("1839", game.beforeScore2)
        assertEquals("尚未计算", game.changeScore1)
        assertEquals("", game.afterScore1)
        assertEquals("-1", game.groupId)
        assertEquals("2026-12-24", game.startTime)
        assertEquals(1, detail.history.size)
        assertEquals(0, detail.winCount1)
        assertEquals(1, detail.winCount2)
    }

    @Test
    fun userGame_calculatesPerspectiveFromUid() {
        val rows = fixture("user_games.json").getJSONObject("data").getJSONArray("data")
        val game = rows.getJSONObject(0).toUserGame()
        assertEquals("19737894", game.gameId)
        assertEquals("王楚钦", game.opponentName("15865"))
        assertEquals("3", game.ownResult("15865"))
        assertEquals("1", game.opponentResult("15865"))
        assertEquals("+5", game.ownChange("15865"))
        assertEquals("2025-11-14", game.date)
        // From the opponent's perspective everything flips.
        assertEquals("樊振东", game.opponentName("54760"))
        assertEquals("1", game.ownResult("54760"))
    }

    @Test
    fun doublesGame_exposesPartnersForBothSides() {
        val doubles = JSONObject(
            """
            {
              "gameid":"9001","uid1":"10","uid2":"20","uid11":"11","uid22":"21",
              "username1":"甲","username2":"乙","username11":"甲搭档","username22":"乙搭档",
              "result1":"3","result2":"2","score1":"+5","score2":"-5",
              "eventid":"88","dateline":"2026-12-20","groupid":"-1","flag":"1"
            }
            """.trimIndent(),
        ).toUserGame()

        assertEquals("1", doubles.flag)
        assertEquals(listOf("甲", "甲搭档"), doubles.ownPlayers("10").map { it.name })
        assertEquals(listOf("乙", "乙搭档"), doubles.opponentPlayers("10").map { it.name })
        assertEquals(listOf("10", "11"), doubles.opponentPlayers("21").map { it.uid })
        assertEquals("2", doubles.ownResult("21"))
        assertEquals("-5", doubles.ownChange("21"))
        assertTrue(doubles.opponentPlayers("10").all { it.hasValidUid })
    }

    @Test
    fun bracketWinner_handlesByesAndForfeits() {
        fun game(r1: String, r2: String) = BracketGame(
            uid1 = "1", uid2 = "2", username1 = "甲", username2 = "乙",
            realname1 = "", realname2 = "", result1 = r1, result2 = r2,
            gameId = "", round = "1", number = "0", flag = "0", gameRemark = "",
        )
        assertEquals(1, game("2", "弃").winnerSide)
        assertEquals(2, game("弃", "2").winnerSide)
        assertEquals(1, game("3", "1").winnerSide)
        assertEquals(2, game("轮空", "2").winnerSide)
        assertEquals(null, game("", "").winnerSide)
    }

    @Test
    fun playerProfile_parsesFlexibleLegacyFields() {
        val raw = JSONObject(
            """
            {
              "uid":"1001","username":"pingpong","realname":"王小明","realpic":"",
              "image":"https://example.com/a.jpg","scope":"成都","rank":"18",
              "score":"1820","maxScoreTheYear":"1850","maxscore":"1902","hasFollowed":"0",
              "description":"hello","sex":"1","age":"28","resideprovince":"四川",
              "bg":"业余","qiupai":"蝴蝶","qiupaitype":"ALC","zhengshou":"狂飙","zhengshoutype":"3",
              "fanshou":"T05","fanshoutype":"","allCities":"成都,重庆","OftenPlayer":"张三,李四",
              "Top3OfBeat":"11,12","Top3OfBeatUsernameScore":"甲,乙",
              "TopPlayer":"13","TopPlayerUsernameScore":"丙",
              "kuzhu":"0,张三,1950,11,0,近5场2胜3负;0,李四,1900,12,0,近3场1胜2负",
              "fuxing":"0,福星,1700,13,0,近5场4胜1负",
              "honors":[{"eventid":"88","subject":"2026 成都公开赛","honor":"https://img/honor.png"}]
            }
            """.trimIndent(),
        )
        val profile = raw.toUserProfile()
        assertEquals("1001", profile.uid)
        assertEquals("王小明", profile.displayName)
        assertEquals("pingpong", profile.handle)
        assertEquals("https://example.com/a.jpg", profile.avatar)
        assertEquals("成都", profile.scope)
        assertEquals("18", profile.rank)
        assertEquals("1850", profile.yearScore)
        assertEquals("1902", profile.maxScore)
        assertEquals(0, profile.hasFollowed)
        assertEquals("男 28岁", profile.genderAge)
        assertEquals("四川", profile.resideProvince)
        assertEquals("蝴蝶 ALC", profile.blade)
        assertEquals("狂飙 3", profile.foreRubber)
        assertEquals("T05", profile.backRubber)
        assertEquals(listOf("成都", "重庆"), profile.cities)
        assertEquals(listOf("张三", "李四"), profile.oftenPlayers)
        assertEquals(listOf("甲", "乙"), profile.beatTop3.map { it.name })
        assertEquals(listOf("11", "12"), profile.beatTop3.map { it.uid })
        assertEquals("丙", profile.playedTop3.single().name)
        assertEquals(2, profile.rivals.size)
        assertEquals("1950", profile.rivals.first().score)
        assertEquals("近5场2胜3负", profile.rivals.first().detail)
        assertEquals(1, profile.luckyRivals.size)
        assertEquals("2026 成都公开赛", profile.honors.single().subject)
        assertEquals("88", profile.honors.single().eventId)
    }

    @Test
    fun honorColors_fallbackAndEmptyValuesAreSafe() {
        val board = fixture("top100.json").getJSONObject("data").toRankingBoard()
        assertFalse(board.rows.any { it.uid.isBlank() || it.name.isBlank() })
        assertEquals("", RankingRow("1", "x", "", "", "1").primaryMetricFor("2"))
    }
}
