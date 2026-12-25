package com.kaiqiu.app.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZoneId

data class ProfileEventsPage(
    val items: List<ProfileEvent>,
    val total: Int?,
)

/**
 * Parses and fetches the same official Kaiqiu endpoints used by kaiqiu-web.
 * Deliberately tolerant of legacy numeric/string differences in the API.
 */
class KaiqiuRepository(
    private val api: ApiClient,
    private val locationProvider: () -> Pair<String, String> = { DEFAULT_LNG to DEFAULT_LAT },
) {
    private var citiesCache: List<City>? = null
    private val citiesMutex = Mutex()

    // ---------------------------------------------------------------------
    // Public catalog
    // ---------------------------------------------------------------------

    suspend fun getCities(forceRefresh: Boolean = false): List<City> = citiesMutex.withLock {
        if (!forceRefresh) citiesCache?.let { return@withLock it }
        @Suppress("UNCHECKED_CAST")
        val data = api.get("/publicc/GetCities")
        val result = parseCities(data)
        if (result.isNotEmpty()) citiesCache = result
        result
    }

    internal fun parseCities(data: Any?): List<City> {
        val rootArray: JSONArray = when (data) {
            is JSONArray -> data
            is JSONObject -> data.optJSONArray("data") ?: data.optJSONArray("list")
            else -> null
        } ?: return emptyList()
        val result = LinkedHashMap<String, City>()
        for (i in 0 until rootArray.length()) {
            val obj = rootArray.optJSONObject(i) ?: continue
            val nested = obj.optJSONArray("list")
            if (nested != null) {
                val letter = obj.trimmed("letter")
                nested.toObjectList().forEach { cityObject ->
                    val name = cityObject.trimmed("name")
                    if (name.isNotBlank()) {
                        val city = City(
                            id = cityObject.trimmed("id"),
                            name = name,
                            letter = cityObject.trimmed("letter").ifBlank { letter },
                        )
                        result.putIfAbsent(city.id.ifBlank { city.name }, city)
                    }
                }
            } else {
                val name = obj.trimmed("name")
                if (name.isNotBlank()) {
                    val city = City(
                        id = obj.trimmed("id"),
                        name = name,
                        letter = obj.trimmed("letter").firstOrNull()?.uppercase().orEmpty(),
                    )
                    result.putIfAbsent(city.id.ifBlank { city.name }, city)
                }
            }
        }
        return result.values.toList().sortedWith(compareBy<City> { it.letter.ifBlank { "#" } }.thenBy { it.name })
    }

    private fun eventListFrom(data: Any?): List<EventSummary> {
        val rows: List<JSONObject> = when (data) {
            is JSONArray -> data.toObjectList()
            is JSONObject -> {
                val nested = data.optJSONArray("data") ?: data.optJSONArray("list") ?: data.optJSONArray("rows")
                nested.toObjectList()
            }
            else -> emptyList()
        }
        return rows.map { it.toEventSummary() }.filter { it.id.isNotBlank() }
    }

    suspend fun getHomeEvents(cityName: String, page: Int): List<EventSummary> {
        val (lng, lat) = locationProvider()
        val data = api.postForm(
            "/match/lists",
            mapOf(
                "lng" to lng,
                "lat" to lat,
                "city" to cityName,
                "eventTitle" to "",
                "sort" to 4,
                "search" to 0,
                "page" to page,
            ),
        )
        return eventListFrom(data)
    }

    suspend fun searchEvents(
        query: String,
        page: Int,
        cityName: String,
        distance: String,
        startDate: LocalDate?,
        endDate: LocalDate?,
        tags: Set<String>,
    ): List<EventSummary> {
        val (lng, lat) = locationProvider()
        val zone = ZoneId.of("Asia/Shanghai")
        val startTimestamp = startDate?.atStartOfDay(zone)?.toEpochSecond()?.toString().orEmpty()
        val endTimestamp = endDate?.plusDays(1)?.atStartOfDay(zone)?.minusSeconds(1)?.toEpochSecond()?.toString().orEmpty()
        val data = api.postForm(
            "/match/lists",
            mapOf(
                "lng" to lng,
                "lat" to lat,
                "city" to cityName,
                "eventTitle" to query.trim(),
                "startMatchTimestamp" to startTimestamp,
                "endMatchTimestamp" to endTimestamp,
                "quickTags" to tags.joinToString(","),
                "distance" to distance,
                "search" to 1,
                "page" to page,
            ),
        )
        return eventListFrom(data)
    }

    suspend fun searchArenas(query: String, page: Int): List<ArenaSummary> {
        val (lng, lat) = locationProvider()
        val data = api.postForm(
            "/arena/lists",
            mapOf(
                "lng" to lng,
                "lat" to lat,
                "key" to query.trim(),
                "page" to page,
            ),
        )
        return arenaListFrom(data).map { it.toArenaSummary() }.filter { it.id.isNotBlank() }
    }

    private fun arenaListFrom(data: Any?): List<JSONObject> = when (data) {
        is JSONArray -> data.toObjectList()
        is JSONObject -> data.optJSONArray("data")?.toObjectList().orEmpty()
        else -> emptyList()
    }

    suspend fun searchPlayers(query: String, page: Int, cityName: String): List<UserSummary> {
        val data = api.get(
            "/user/lists",
            mapOf(
                "key" to query.trim(),
                "page" to page,
                "now" to cityName,
                "city" to "-1",
                "sort" to 2,
            ),
        )
        val rows = when (data) {
            is JSONArray -> data.toObjectList()
            is JSONObject -> data.optJSONArray("data")?.toObjectList().orEmpty()
            else -> emptyList()
        }
        return rows.map { it.toUserSummary() }.filter { it.uid.isNotBlank() }
    }

    // ---------------------------------------------------------------------
    // Rankings
    // ---------------------------------------------------------------------

    suspend fun getRankingCategories(cityName: String): List<RankingCategory> {
        val data = api.postForm("/Top/lists", mapOf("city" to cityName)) as? JSONObject ?: return emptyList()
        val rows = data.optJSONArray("data")?.toObjectList().orEmpty()
        return rows.filter { it.trimmed("tid") !in EXCLUDED_RANKING_TIDS }.mapNotNull { row ->
            val tid = row.trimmed("tid")
            val name = row.trimmed("name")
            if (tid.isBlank() || name.isBlank()) return@mapNotNull null
            RankingCategory(
                tid = tid,
                name = name,
                description = row.trimmed("desc"),
            )
        }
    }

    suspend fun getRankingBoard(cityName: String, tid: String): RankingBoard {
        val data = api.get(
            "/Top/getTop100Data",
            mapOf("city" to cityName, "tabIndex" to 1, "tid" to tid),
        ) as? JSONObject ?: throw ApiException("排行榜数据格式异常")
        return data.toRankingBoard()
    }

    // ---------------------------------------------------------------------
    // Event details
    // ---------------------------------------------------------------------

    suspend fun getEventDetail(eventId: String): EventDetailPayload {
        val (lng, lat) = locationProvider()
        val data = api.get(
            "/enter/detail",
            mapOf("id" to eventId, "lng" to lng, "lat" to lat),
        ) as? JSONObject ?: throw ApiException("赛事详情数据格式异常")
        return data.toEventDetailPayload()
    }

    suspend fun getSchedule(eventId: String, itemId: String): ScheduleData {
        val data = api.get(
            "/Match/get_groups",
            mapOf("eventid" to eventId, "itemid" to itemId),
        ) as? JSONObject ?: return ScheduleData(emptyList(), emptyList(), emptyList(), false, false)
        return data.toScheduleData(itemId)
    }

    suspend fun getResults(eventId: String, itemId: String): ResultsData {
        val data = api.get(
            "/Match/getResult",
            mapOf("eventid" to eventId, "itemid" to itemId),
        ) as? JSONObject ?: return ResultsData(emptyList(), emptyList(), emptyList())
        return data.toResultsData(itemId)
    }

    suspend fun getHonors(eventId: String, itemId: String): List<HonorRow> {
        val data = api.get("/Match/get_all_honors", mapOf("eventid" to eventId)) as? JSONObject
            ?: return emptyList()
        val array = data.optJSONArray(itemId)
            ?: data.optJSONArray(itemId.toIntOrNull()?.toString())
            ?: return emptyList()
        return parseHonorRows(array)
    }

    suspend fun getScoreChanges(eventId: String, itemId: String): List<ScoreChange> {
        val data = api.get("/Match/getScoreChange2", mapOf("eventid" to eventId)) as? JSONObject
            ?: return emptyList()
        val array = data.optJSONObject("sc")?.optJSONArray(itemId)
        return parseScoreChanges(array)
    }

    suspend fun getEventMembers(eventId: String, itemId: String): List<EventMember> {
        val data = api.get(
            "/enter/get_member_detail",
            mapOf("match_id" to eventId, "id" to itemId),
        ) as? JSONObject ?: return emptyList()
        return parseEventMembers(data.optJSONArray("list"))
    }

    suspend fun getGameDetail(gameId: String): GameDetail {
        val data = api.postForm("/Match/getGameDetail", mapOf("gameid" to gameId)) as? JSONObject
            ?: throw ApiException("对战详情数据格式异常")
        return data.toGameDetail()
    }

    // ---------------------------------------------------------------------
    // Arenas
    // ---------------------------------------------------------------------

    suspend fun getArenaDetail(arenaId: String): ArenaDetail {
        val data = api.get("/arena/detail", mapOf("id" to arenaId)) as? JSONObject
            ?: throw ApiException("球馆详情数据格式异常")
        return data.toArenaDetail()
    }

    // ---------------------------------------------------------------------
    // Player profiles
    // ---------------------------------------------------------------------

    suspend fun getUserProfile(uid: String): UserProfile {
        val data = api.get("/User/adv_profile", mapOf("uid" to uid)) as? JSONObject
            ?: throw ApiException("选手资料数据格式异常")
        return data.toUserProfile().let { if (it.uid.isBlank()) it.copy(uid = uid) else it }
    }

    suspend fun getUserTags(uid: String): List<UserTag> {
        val data = api.get(
            "/User/get_tags",
            mapOf("uid" to uid, "limitByCount" to 6, "getNegative" to "false"),
        )
        val array = data as? JSONArray ?: return emptyList()
        return array.toObjectList().map { row ->
            UserTag(
                name = row.trimmed("ename").ifBlank { row.trimmed("name") },
                etype = row.trimmed("etype"),
                count = row.int("count", 0),
                selected = row.flag("selected"),
            )
        }.filter { it.name.isNotBlank() && it.count > 0 }
    }

    suspend fun getUserScores(uid: String): List<ScorePoint> {
        val data = api.get("/User/getUserScores", mapOf("uid" to uid))
        val array = data as? JSONArray ?: return emptyList()
        return array.toObjectList().map { it.toScorePoint() }.filter { it.postScore > 0 }
    }

    suspend fun getUserGames(uid: String, page: Int): List<UserGame> {
        val data = api.get("/User/getGames", mapOf("uid" to uid, "page" to page))
        val array = when (data) {
            is JSONArray -> data
            is JSONObject -> data.optJSONArray("data")
            else -> null
        } ?: return emptyList()
        return array.toObjectList().map { it.toUserGame() }
    }

    // ---------------------------------------------------------------------
    // Account and social
    // ---------------------------------------------------------------------

    suspend fun login(account: String, password: String): AuthSession {
        try {
            val data = api.postForm(
                "/user/login",
                mapOf("account" to account.trim(), "password" to password),
                signed = false,
            ) as? JSONObject ?: throw ApiException("登录响应格式异常")
            val userInfo = data.optJSONObject("userinfo") ?: data
            val token = userInfo.trimmed("token").ifBlank { data.trimmed("token") }
            if (token.isBlank()) throw ApiException("登录成功但未收到访问凭证，请稍后重试")
            return AuthSession(token = token, account = Account.fromJson(userInfo))
        } catch (e: AuthRequiredException) {
            throw ApiException("账号或密码错误，请检查后重试")
        }
    }

    suspend fun fetchAccount(): Account {
        val data = api.postForm("/user/get_userinfo") as? JSONObject
            ?: throw ApiException("账号信息格式异常")
        val info = data.optJSONObject("userinfo") ?: data
        return Account.fromJson(info)
    }

    suspend fun signInForToday(): String {
        val message = api.postMessage("/user/sign")
        return message.ifBlank { "签到成功" }
    }

    suspend fun logout() {
        runCatching { api.postForm("/user/logout") }
    }

    suspend fun getMyEvents(page: Int): ProfileEventsPage {
        val data = api.postForm("/center/events", mapOf("page" to page, "index" to 0))
        val rows: List<JSONObject>
        val total: Int?
        when (data) {
            is JSONArray -> {
                rows = data.toObjectList()
                total = null
            }
            is JSONObject -> {
                rows = (data.optJSONArray("data") ?: data.optJSONArray("list") ?: data.optJSONArray("rows"))
                    .toObjectList()
                total = data.intOrNull("total") ?: data.intOrNull("count")
            }
            else -> {
                rows = emptyList()
                total = null
            }
        }
        val items = rows.map { row ->
            ProfileEvent(
                id = row.trimmed("eventid").ifBlank { row.trimmed("id").ifBlank { row.trimmed("match_id") } },
                title = row.trimmed("title"),
                city = row.trimmed("city").ifBlank { row.trimmed("province") },
                startTime = row.trimmed("starttime"),
                status = row.trimmed("status"),
                poster = row.trimmed("poster"),
            )
        }.filter { it.id.isNotBlank() }
        return ProfileEventsPage(items, total)
    }

    suspend fun getFollowing(): List<Followee> {
        val data = api.get("/User/getUserFolloweesList") as? JSONObject ?: return emptyList()
        return data.optJSONArray("followeesList").toObjectList().map { row ->
            Followee(
                uid = row.trimmed("fuid").ifBlank { row.trimmed("uid") },
                nickname = row.trimmed("nickname").ifBlank { row.trimmed("username") },
                realname = row.trimmed("realname"),
                avatar = row.trimmed("face_url").ifBlank { row.trimmed("avatar") },
            )
        }.filter { it.uid.isNotBlank() }
    }

    suspend fun getFolloweeEnrolledMatches(uid: String): List<EventSummary> {
        val data = api.get("/User/getFolloweeEnrolledMatch", mapOf("uid" to uid)) as? JSONObject
            ?: return emptyList()
        val rows = data.optJSONArray("enrolledMatchList").toObjectList()
        return rows.map { it.toEventSummary() }.filter { it.id.isNotBlank() }
    }

    suspend fun follow(uid: String) {
        api.get("/User/followee", mapOf("uid" to uid))
    }

    suspend fun cancelFollow(uid: String) {
        api.get("/User/cancelFollowee", mapOf("uid" to uid))
    }

    companion object {
        private val EXCLUDED_RANKING_TIDS = setOf("10", "11", "6")
        // Central Chengdu, matching the web app's default location. Users may
        // pick any city; the API still returns nearby events when relevant.
        const val DEFAULT_LNG = "104.06414"
        const val DEFAULT_LAT = "30.63270"
    }
}
