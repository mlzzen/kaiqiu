package com.kaiqiu.app.data

import org.json.JSONArray
import org.json.JSONObject

// ---------------------------------------------------------------------------
// Shared helpers
// ---------------------------------------------------------------------------

internal fun JSONObject.string(key: String, default: String = ""): String {
    val value = opt(key)
    return when (value) {
        null, JSONObject.NULL -> default
        is String -> value
        else -> value.toString()
    }
}

internal fun JSONObject.trimmed(key: String, default: String = ""): String = string(key, default).trim()

internal fun JSONObject.intOrNull(key: String): Int? {
    val raw = string(key).trim()
    if (raw.isEmpty()) return null
    return raw.toIntOrNull() ?: raw.toDoubleOrNull()?.toInt()
}

internal fun JSONObject.int(key: String, default: Int = 0): Int = intOrNull(key) ?: default

internal fun JSONObject.longOrNull(key: String): Long? {
    val raw = string(key).trim()
    if (raw.isEmpty()) return null
    return raw.toLongOrNull() ?: raw.toDoubleOrNull()?.toLong()
}

internal fun JSONObject.doubleOrNull(key: String): Double? {
    val raw = string(key).trim()
    return raw.toDoubleOrNull()
}

internal fun JSONObject.flag(key: String): Boolean {
    return when (val value = opt(key)) {
        is Boolean -> value
        is Number -> value.toInt() != 0
        is String -> value == "1" || value.equals("true", ignoreCase = true)
        else -> false
    }
}

internal fun JSONObject.obj(key: String): JSONObject? = optJSONObject(key)

internal fun JSONObject.array(key: String): JSONArray? = optJSONArray(key)

internal fun JSONObject.objects(key: String): List<JSONObject> = optJSONArray(key).toObjectList()

internal fun JSONArray?.toObjectList(): List<JSONObject> {
    if (this == null) return emptyList()
    val result = ArrayList<JSONObject>(length())
    for (i in 0 until length()) {
        optJSONObject(i)?.let { result += it }
    }
    return result
}

internal fun JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    val result = ArrayList<String>(length())
    for (i in 0 until length()) {
        if (isNull(i)) continue
        val value = opt(i)
        if (value != null && value != JSONObject.NULL) result += value.toString()
    }
    return result
}

/** Handles list fields that the legacy API returns either as arrays or comma separated strings. */
internal fun JSONObject.stringList(key: String): List<String> {
    return when (val value = opt(key)) {
        is JSONArray -> value.toStringList().map { it.trim() }.filter { it.isNotEmpty() }
        is String -> value.replace('，', ',').split(',').map { it.trim() }.filter { it.isNotEmpty() }
        else -> emptyList()
    }
}

internal fun JSONObject.stringMap(key: String): Map<String, String> {
    val target = optJSONObject(key) ?: return emptyMap()
    val result = LinkedHashMap<String, String>()
    val keys = target.keys()
    while (keys.hasNext()) {
        val name = keys.next()
        result[name] = target.string(name)
    }
    return result
}

internal fun JSONObject.intMap(key: String): Map<String, Int> {
    val target = optJSONObject(key) ?: return emptyMap()
    val result = LinkedHashMap<String, Int>()
    val keys = target.keys()
    while (keys.hasNext()) {
        val name = keys.next()
        result[name] = target.int(name, 0)
    }
    return result
}

internal fun splitCsv(raw: String): List<String> =
    raw.replace('，', ',').split(',').map { it.trim() }.filter { it.isNotEmpty() }

// ---------------------------------------------------------------------------
// Session and shared models
// ---------------------------------------------------------------------------

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "跟随系统"),
    LIGHT("light", "浅色"),
    DARK("dark", "深色");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

data class City(
    val id: String = "33008",
    val name: String = "成都市",
    val letter: String = "",
)

data class Account(
    val uid: String,
    val username: String,
    val realname: String,
    val image: String,
    val score: String,
    val credit: String,
    val gold: String,
    val maxScore: String,
    val rawJson: String,
) {
    fun toJson(): JSONObject = runCatching { JSONObject(rawJson) }.getOrElse { JSONObject() }

    companion object {
        fun fromJson(source: JSONObject): Account {
            val uid = source.trimmed("user_id").ifBlank {
                source.trimmed("id").ifBlank { source.trimmed("uid") }
            }
            return Account(
                uid = uid,
                username = source.trimmed("username").ifBlank { source.trimmed("nickname") },
                realname = source.trimmed("realname"),
                image = source.trimmed("image").ifBlank { source.trimmed("avatar") },
                score = source.trimmed("score"),
                credit = source.trimmed("credit"),
                gold = source.trimmed("gold"),
                maxScore = source.trimmed("maxscore"),
                rawJson = source.toString(),
            )
        }
    }
}

data class AuthSession(val token: String, val account: Account)

// ---------------------------------------------------------------------------
// Event models
// ---------------------------------------------------------------------------

enum class EventState(val label: String) {
    OPEN("报名中"),
    LIVE("比赛中"),
    ENDED("已结束"),
    OTHER("");

    companion object {
        fun from(status: String): EventState = when (status.trim()) {
            "报名中" -> OPEN
            "比赛中", "进行中" -> LIVE
            "已结束" -> ENDED
            else -> OTHER
        }
    }
}

data class EventSummary(
    val id: String,
    val title: String,
    val poster: String,
    val city: String,
    val province: String,
    val arenaName: String,
    val startTime: String,
    val status: String,
    val memberCount: Int,
    val viewCount: Int,
    val distance: String,
    val juliKm: Double?,
    val longitude: Double?,
    val latitude: Double?,
    val prize: Boolean,
    val wanghong: Boolean,
    val young: Boolean,
    val observer: Boolean,
    val challenge: Boolean,
    val label: String,
    val deadline: String = "",
) {
    val posterUrl: String get() = poster.takeIf { it.startsWith("http") }.orEmpty()
    val state: EventState get() = EventState.from(status)
    val tags: List<String>
        get() = buildList {
            if (prize) add("大奖赛")
            if (wanghong) add("网红")
            if (young) add("青少年")
            if (observer) add("观察员")
        }
}

internal fun JSONObject.toEventSummary(): EventSummary = EventSummary(
    id = trimmed("eventid").ifBlank { trimmed("id").ifBlank { trimmed("match_id") } },
    title = trimmed("title"),
    poster = trimmed("poster"),
    city = trimmed("city"),
    province = trimmed("province"),
    arenaName = trimmed("arena_name").ifBlank { trimmed("location") },
    startTime = trimmed("starttime"),
    status = trimmed("status"),
    memberCount = int("membernum", 0),
    viewCount = int("viewnum", 0),
    distance = trimmed("distance"),
    juliKm = doubleOrNull("juli"),
    longitude = doubleOrNull("lng"),
    latitude = doubleOrNull("lat"),
    prize = flag("prize"),
    wanghong = flag("wanghong"),
    young = flag("young"),
    observer = flag("observer"),
    challenge = flag("challenge"),
    label = trimmed("label"),
    deadline = trimmed("deadline"),
)

data class EventItem(
    val id: String,
    val name: String,
    val totalCount: Int,
    val currentCount: Int,
    val subCount: Int,
    val fee: String,
    val matchType: String,
    val condition: String,
    val postFee: String,
    val startTime1: String,
    val startTime2: String,
    val qualifyCount: Int,
    val group: String,
    val isReady: Boolean,
    val teamCount: String,
    val rawJson: String = "",
) {
    val availableCount: Int get() = (totalCount - subCount).coerceAtLeast(0)

    companion object {
        fun fromJson(source: JSONObject): EventItem = EventItem(
            id = source.trimmed("id"),
            name = source.trimmed("name"),
            totalCount = source.int("count", 0),
            currentCount = source.int("curr_count", 0),
            subCount = source.int("sub_count", 0),
            fee = source.trimmed("cost"),
            matchType = source.trimmed("match_type"),
            condition = source.trimmed("condition"),
            postFee = source.trimmed("postfee"),
            startTime1 = source.trimmed("starttime1"),
            startTime2 = source.trimmed("starttime2"),
            qualifyCount = source.int("qualNum", 0),
            group = source.trimmed("group"),
            isReady = source.flag("is_ready"),
            teamCount = source.trimmed("team_count_1"),
            rawJson = source.toString(),
        )
    }
}

data class EventDetail(
    val id: String,
    val title: String,
    val poster: String,
    val city: String,
    val province: String,
    val arenaName: String,
    val location: String,
    val startTime: String,
    val endTime: String,
    val deadline: String,
    val enrollStartTime: String,
    val memberCount: Int,
    val viewCount: Int,
    val contact: String,
    val mobile: String,
    val wechat: String,
    val organizerName: String,
    val organizerUid: String,
    val note: String,
    val encodedDescription: String,
    val items: List<EventItem>,
    val longitude: Double?,
    val latitude: Double?,
    val label: String,
) {
    val posterUrl: String get() = poster.takeIf { it.startsWith("http") }.orEmpty()
    val venueLabel: String
        get() = listOf(province, city, arenaName).filter { it.isNotBlank() }.distinct().joinToString(" · ")
}

data class EventDetailPayload(
    val detail: EventDetail,
    val selectedItemId: String?,
)

internal fun JSONObject.toEventDetailPayload(): EventDetailPayload {
    val rawDetail = optJSONObject("detail") ?: JSONObject()
    val items = objects("items").map { EventItem.fromJson(it) }
    val id = rawDetail.trimmed("eventid").ifBlank { rawDetail.trimmed("id") }
    val detail = EventDetail(
        id = id,
        title = rawDetail.trimmed("title"),
        poster = rawDetail.trimmed("poster"),
        city = rawDetail.trimmed("city"),
        province = rawDetail.trimmed("province"),
        arenaName = rawDetail.trimmed("arena_name"),
        location = rawDetail.trimmed("location"),
        startTime = rawDetail.trimmed("starttime"),
        endTime = rawDetail.trimmed("endtime"),
        deadline = rawDetail.trimmed("deadline"),
        enrollStartTime = rawDetail.trimmed("startenrolltime"),
        memberCount = rawDetail.int("membernum", 0),
        viewCount = rawDetail.int("viewnum", 0),
        contact = rawDetail.trimmed("contact"),
        mobile = rawDetail.trimmed("mobile"),
        wechat = rawDetail.trimmed("weixin"),
        organizerName = rawDetail.trimmed("username"),
        organizerUid = rawDetail.trimmed("uid"),
        note = rawDetail.trimmed("note"),
        encodedDescription = rawDetail.string("detail"),
        items = items,
        longitude = rawDetail.doubleOrNull("lng"),
        latitude = rawDetail.doubleOrNull("lat"),
        label = rawDetail.trimmed("label"),
    )
    val selected = rawDetail.trimmed("selectedItemId").ifBlank {
        rawDetail.obj("selectedItem")?.trimmed("id").orEmpty()
    }.ifBlank { rawDetail.trimmed("itemIndex") }
    val selectedId = items.firstOrNull { it.id == selected }?.id ?: items.firstOrNull()?.id
    return EventDetailPayload(detail, selectedId)
}

data class GroupMember(
    val uid: String,
    val username: String,
    val realname: String,
    val groupId: String,
    val tableNumber: String,
    val startTime: Long?,
    val teamName: String,
) {
    val displayName: String get() = username.ifBlank { realname }.ifBlank { teamName }
}

data class ScheduleData(
    val groups: List<List<GroupMember>>,
    val tableNumbers: List<String>,
    val startTimes: List<String>,
    val gamesReady: Boolean,
    val isManager: Boolean,
)

internal fun JSONObject.toScheduleData(itemId: String): ScheduleData {
    val section = optJSONObject(itemId) ?: this
    val groups = section.array("groups")?.let { groupArray ->
        ArrayList<List<GroupMember>>().apply {
            for (i in 0 until groupArray.length()) {
                val group = groupArray.optJSONArray(i) ?: continue
                add(group.toObjectList().map { row ->
                    GroupMember(
                        uid = row.trimmed("uid"),
                        username = row.trimmed("username"),
                        realname = row.trimmed("realname"),
                        groupId = row.trimmed("groupid"),
                        tableNumber = row.trimmed("tablenum"),
                        startTime = row.longOrNull("starttime"),
                        teamName = row.trimmed("teamname"),
                    )
                })
            }
        }
    }.orEmpty()
    return ScheduleData(
        groups = groups,
        tableNumbers = section.array("groups_tablenum").toStringList(),
        startTimes = section.array("starttimes").toStringList(),
        gamesReady = section.flag("ifGameReady") || section.int("ifGames", 0) == 1,
        isManager = section.int("ifManage", -1) == 1,
    )
}

data class GroupResultRow(
    val uid: String,
    val teamId: String,
    val username: String,
    val realname: String,
    val groupId: String,
    val score: String,
    val rank: String,
    val score1: String,
    val games: Map<String, String>,
    val colors: Map<String, Int>,
) {
    val viewId: String get() = teamId.takeIf { it.isNotBlank() && it != "0" } ?: uid
    val displayName: String get() = username.ifBlank { realname }
}

data class BracketGame(
    val uid1: String,
    val uid2: String,
    val username1: String,
    val username2: String,
    val realname1: String,
    val realname2: String,
    val result1: String,
    val result2: String,
    val gameId: String,
    val round: String,
    val number: String,
    val flag: String,
    val gameRemark: String,
) {
    val winnerSide: Int?
        get() {
            val left = result1.trim()
            val right = result2.trim()
            if (left == "轮空") return 2
            if (right == "轮空") return 1
            if (right.contains("弃")) return 1
            if (left.contains("弃")) return 2
            val a = left.toIntOrNull()
            val b = right.toIntOrNull()
            return if (a != null && b != null && a != b) {
                if (a > b) 1 else 2
            } else {
                null
            }
        }
}

data class BracketRound(
    val roundNumber: Int,
    val roundName: String,
    val games: List<BracketGame>,
    val isExtra: Boolean = false,
)

data class ResultsData(
    val groups: List<List<GroupResultRow>>,
    val knockoutRounds: List<BracketRound>,
    val extraRounds: List<BracketRound>,
) {
    val hasAny: Boolean
        get() = groups.isNotEmpty() || knockoutRounds.isNotEmpty() || extraRounds.isNotEmpty()
}

internal fun JSONObject.toResultsData(itemId: String): ResultsData {
    val groupsRoot = optJSONObject("groups")?.optJSONArray(itemId)
    val groupLists = ArrayList<List<GroupResultRow>>()
    if (groupsRoot != null) {
        for (i in 0 until groupsRoot.length()) {
            val rawGroup = groupsRoot.optJSONArray(i) ?: continue
            groupLists += rawGroup.toObjectList().map { row ->
                GroupResultRow(
                    uid = row.trimmed("uid"),
                    teamId = row.trimmed("teamid").ifBlank { row.trimmed("team_id") },
                    username = row.trimmed("username"),
                    realname = row.trimmed("realname"),
                    groupId = row.trimmed("groupid"),
                    score = row.trimmed("score"),
                    rank = row.trimmed("rank"),
                    score1 = row.trimmed("score1"),
                    games = row.stringMap("games"),
                    colors = row.intMap("colors"),
                )
            }
        }
    }

    fun parseRound(obj: JSONObject, extra: Boolean = false): BracketRound? {
        val games = obj.objects("games").map { game ->
            BracketGame(
                uid1 = game.trimmed("uid1"),
                uid2 = game.trimmed("uid2"),
                username1 = game.trimmed("username1").ifBlank { game.trimmed("username11") },
                username2 = game.trimmed("username2").ifBlank { game.trimmed("username22") },
                realname1 = game.trimmed("realname1"),
                realname2 = game.trimmed("realname2"),
                result1 = game.trimmed("result1"),
                result2 = game.trimmed("result2"),
                gameId = game.trimmed("gameid"),
                round = game.trimmed("round"),
                number = game.trimmed("number"),
                flag = game.trimmed("flag"),
                gameRemark = game.trimmed("gameRemark"),
            )
        }
        if (games.isEmpty()) return null
        val roundNumber = games.firstNotNullOfOrNull { it.round.toIntOrNull() } ?: 0
        return BracketRound(
            roundNumber = roundNumber,
            roundName = obj.trimmed("roundname").ifBlank { if (extra) "附加赛" else "淘汰赛" },
            games = games,
            isExtra = extra,
        )
    }

    val knockout = objectsOrEmpty(optJSONObject("ttgames"), itemId)
        .mapNotNull { parseRound(it) }
        .sortedBy { it.roundNumber }
    val extra = objectsOrEmpty(optJSONObject("ttaddgames"), itemId)
        .flatMap { it.objects("games") }
        .map { game ->
            val raw = JSONObject(game.toString())
            if (!raw.has("roundname")) raw.put("roundname", "附加赛")
            raw
        }
        .let { games ->
            if (games.isEmpty()) emptyList() else listOf(
                BracketRound(
                    roundNumber = games.firstNotNullOfOrNull { it.trimmed("round").toIntOrNull() } ?: Int.MAX_VALUE,
                    roundName = "附加赛",
                    games = games.map { parseRound(JSONObject().put("games", JSONArray().put(it)))!!.games.first() },
                    isExtra = true,
                )
            )
        }
    return ResultsData(groupLists, knockout, extra)
}

private fun objectsOrEmpty(parent: JSONObject?, key: String): List<JSONObject> {
    if (parent == null) return emptyList()
    val value = parent.opt(key)
    return when (value) {
        is JSONArray -> value.toObjectList()
        is JSONObject -> listOf(value)
        else -> emptyList()
    }
}

data class HonorMember(val uid: String, val name: String)

data class HonorRow(
    val uid: String,
    val honor: String,
    val name: String,
    val teamName: String,
    val subject: String,
    val members: List<HonorMember>,
    val eventId: String,
) {
    val displayTitle: String get() = teamName.ifBlank { name }.ifBlank { "选手" }
    val memberText: String get() = members.joinToString(" / ") { it.name }
}

internal fun parseHonorRows(array: JSONArray?): List<HonorRow> =
    array.toObjectList().map { row ->
        HonorRow(
            uid = row.trimmed("uid"),
            honor = row.trimmed("honor"),
            name = row.trimmed("name"),
            teamName = row.trimmed("teamname"),
            subject = row.trimmed("subject"),
            members = row.objects("members").map { HonorMember(it.trimmed("uid"), it.trimmed("name")) },
            eventId = row.trimmed("eventid"),
        )
    }

data class ScoreChange(
    val uid: String,
    val realname: String,
    val username: String,
    val preScore: String,
    val postScore: String,
    val change: String,
) {
    val displayName: String get() = realname.ifBlank { username }.ifBlank { "选手" }
    val changeInt: Int? get() = change.trim().toIntOrNull()
}

internal fun parseScoreChanges(array: JSONArray?): List<ScoreChange> =
    array.toObjectList().map { row ->
        ScoreChange(
            uid = row.trimmed("uid"),
            realname = row.trimmed("realname"),
            username = row.trimmed("username"),
            preScore = row.trimmed("prescore"),
            postScore = row.trimmed("postscore"),
            change = row.trimmed("change"),
        )
    }

data class EventMember(
    val number: String,
    val uid: String,
    val username: String,
    val realname: String,
    val score: String,
    val paid: String,
    val sex: String,
) {
    val displayName: String get() = username.ifBlank { realname }.ifBlank { "选手" }
    val paidLabel: String get() = when (paid) {
        "0" -> "交费处理中"
        "1" -> "已交费"
        "2" -> "已报名"
        else -> paid.ifBlank { "—" }
    }
    val sexLabel: String get() = when (sex) {
        "1" -> "男"
        "2" -> "女"
        else -> "—"
    }
}

internal fun parseEventMembers(array: JSONArray?): List<EventMember> =
    array.toObjectList().map { row ->
        EventMember(
            number = row.trimmed("number"),
            uid = row.trimmed("uid"),
            username = row.trimmed("username"),
            realname = row.trimmed("realname"),
            score = row.trimmed("score"),
            paid = row.trimmed("paid"),
            sex = row.trimmed("sex"),
        )
    }

// ---------------------------------------------------------------------------
// Search, arena, ranking
// ---------------------------------------------------------------------------

data class UserSummary(
    val uid: String,
    val username: String,
    val realname: String,
    val avatar: String,
    val sex: String,
    val birthYear: String,
    val score: String,
    val maxScore: String,
    val maxScoreYear: String,
    val province: String,
    val city: String,
) {
    val displayName: String get() = username.ifBlank { realname }.ifBlank { "选手" }
    val secondaryName: String get() = realname.takeIf { it.isNotBlank() && it != displayName }.orEmpty()
    val region: String get() = listOf(province, city).filter { it.isNotBlank() }.distinct().joinToString(" ")
    val genderLabel: String get() = when (sex) {
        "1" -> "男"
        "2" -> "女"
        else -> ""
    }
}

internal fun JSONObject.toUserSummary(): UserSummary = UserSummary(
    uid = trimmed("uid").ifBlank { trimmed("id") },
    username = trimmed("username2").ifBlank { trimmed("username") },
    realname = trimmed("realname"),
    avatar = trimmed("avatar"),
    sex = trimmed("sex"),
    birthYear = trimmed("birthyear"),
    score = trimmed("score"),
    maxScore = trimmed("maxscore"),
    maxScoreYear = trimmed("maxScoreTheYear"),
    province = trimmed("resideprovince").ifBlank { trimmed("province") },
    city = trimmed("residecity").ifBlank { trimmed("city") },
)

data class ArenaSummary(
    val id: String,
    val name: String,
    val image: String,
    val province: String,
    val city: String,
    val district: String,
    val address: String,
    val distance: String,
    val rating: String,
    val reviewCount: Int,
    val viewCount: Int,
    val averagePrice: String,
    val longitude: Double?,
    val latitude: Double?,
) {
    val imageUrl: String get() = image.takeIf { it.startsWith("http") }.orEmpty()
    val region: String get() = listOf(province, city, district).filter { it.isNotBlank() }.distinct().joinToString(" ")
    val locationLabel: String get() = listOf(region, address).filter { it.isNotBlank() }.joinToString(" · ")
}

internal fun JSONObject.toArenaSummary(): ArenaSummary = ArenaSummary(
    id = trimmed("id"),
    name = trimmed("name"),
    image = trimmed("image").ifBlank { trimmed("pic") },
    province = trimmed("province"),
    city = trimmed("city"),
    district = trimmed("district"),
    address = trimmed("address"),
    distance = trimmed("distance"),
    rating = trimmed("evalScore"),
    reviewCount = int("reviews", 0),
    viewCount = int("view", 0),
    averagePrice = trimmed("avgprice"),
    longitude = doubleOrNull("lng"),
    latitude = doubleOrNull("lat"),
)

data class ArenaDetail(
    val id: String,
    val name: String,
    val shortName: String,
    val image: String,
    val province: String,
    val city: String,
    val district: String,
    val address: String,
    val distance: String,
    val rating: String,
    val reviewCount: Int,
    val viewCount: Int,
    val averagePrice: String,
    val longitude: Double?,
    val latitude: Double?,
    val contact: String,
    val mobile: String,
    val phone: String,
    val weChat: String,
    val intro: String,
    val grade: String,
) {
    val imageUrl: String get() = image.takeIf { it.startsWith("http") }.orEmpty()
    val region: String get() = listOf(province, city, district).filter { it.isNotBlank() }.distinct().joinToString(" ")
}

internal fun JSONObject.toArenaDetail(): ArenaDetail = ArenaDetail(
    id = trimmed("id"),
    name = trimmed("name"),
    shortName = trimmed("nameShort"),
    image = trimmed("image").ifBlank { trimmed("pic") },
    province = trimmed("province"),
    city = trimmed("city"),
    district = trimmed("district"),
    address = trimmed("address"),
    distance = trimmed("distance"),
    rating = trimmed("evalScore"),
    reviewCount = int("reviews", 0),
    viewCount = int("view", 0),
    averagePrice = trimmed("avgprice"),
    longitude = doubleOrNull("lng"),
    latitude = doubleOrNull("lat"),
    contact = trimmed("contact").ifBlank { trimmed("susername") },
    mobile = trimmed("mobile"),
    phone = trimmed("phone"),
    weChat = trimmed("wx"),
    intro = string("intro"),
    grade = trimmed("arenaGrade"),
)

data class RankingCategory(
    val tid: String,
    val name: String,
    val description: String,
    val shortName: String = cleanRankingName(name),
) {
    companion object {
        fun cleanRankingName(raw: String): String {
            val withoutBracket = raw.replace(Regex("[（(].*?[）)]"), "").trim()
            return withoutBracket.removePrefix("开球网").removePrefix("业余选手").ifBlank { raw }
        }
    }
}

data class RankingRow(
    val uid: String,
    val name: String,
    val score: String,
    val special: String,
    val sex: String,
)

data class RankingBoard(
    val title: String,
    val metricLabel: String,
    val province: String,
    val rows: List<RankingRow>,
)

internal fun JSONObject.toRankingBoard(): RankingBoard = RankingBoard(
    title = trimmed("title"),
    metricLabel = trimmed("th"),
    province = trimmed("province"),
    rows = objects("list").map { row ->
        RankingRow(
            uid = row.trimmed("uid"),
            name = row.trimmed("realname").ifBlank { row.trimmed("username") }.ifBlank { "选手" },
            score = row.trimmed("score"),
            special = row.trimmed("special"),
            sex = row.trimmed("sex"),
        )
    },
)

/** The main value varies by leaderboard: for points it is `score`, for other boards `special`. */
fun RankingRow.primaryMetricFor(tid: String): String =
    if (tid == "2") score.ifBlank { special } else special.ifBlank { score }

fun RankingRow.secondaryMetricFor(tid: String, metricLabel: String): String =
    if (tid == "2") {
        if (special.isBlank()) "" else "${metricLabel.ifBlank { "历史最高" }} $special"
    } else {
        if (score.isBlank()) "" else "当前积分 $score"
    }

// ---------------------------------------------------------------------------
// Player profile and games
// ---------------------------------------------------------------------------

data class NamedRef(val uid: String, val name: String)

data class Rival(val uid: String, val name: String, val score: String, val detail: String)

data class ProfileHonor(
    val eventId: String,
    val subject: String,
    val image: String,
    val honorTitle: String,
)

data class UserProfile(
    val uid: String,
    val username: String,
    val realname: String,
    val avatar: String,
    val scope: String,
    val rank: String,
    val score: String,
    val yearScore: String,
    val maxScore: String,
    val hasFollowed: Int,
    val description: String,
    val sex: String,
    val age: String,
    val resideProvince: String,
    val background: String,
    val blade: String,
    val foreRubber: String,
    val backRubber: String,
    val cities: List<String>,
    val oftenPlayers: List<String>,
    val beatTop3: List<NamedRef>,
    val playedTop3: List<NamedRef>,
    val beatMenTop3: List<NamedRef>,
    val beatWomenTop3: List<NamedRef>,
    val rivals: List<Rival>,
    val luckyRivals: List<Rival>,
    val honors: List<ProfileHonor>,
) {
    val displayName: String get() = realname.ifBlank { username }.ifBlank { "选手" }
    val handle: String get() = username.takeIf { it.isNotBlank() && it != displayName }.orEmpty()
    val genderAge: String
        get() {
            val gender = when (sex.trim()) {
                "1" -> "男"
                "2" -> "女"
                else -> sex.trim()
            }
            val agePart = age.takeIf { it.isNotBlank() && it != "0" }?.let { "${it}岁" }.orEmpty()
            return listOf(gender, agePart).filter { it.isNotBlank() }.joinToString(" ")
        }
    val equipment: List<Pair<String, String>>
        get() = listOf(
            "底板" to blade,
            "正手套胶" to foreRubber,
            "反手套胶" to backRubber,
        ).filter { it.second.isNotBlank() }
}

private fun parseTopRefs(uids: List<String>, names: List<String>): List<NamedRef> =
    names.mapIndexed { index, name ->
        NamedRef(uid = uids.getOrElse(index) { "" }, name = name)
    }.filter { it.name.isNotBlank() }

private fun parseRivals(raw: String): List<Rival> =
    raw.split(';').mapNotNull { fragment ->
        val parts = fragment.split(',')
        if (parts.size < 4) return@mapNotNull null
        val name = parts.getOrElse(1) { "" }.trim()
        if (name.isEmpty()) return@mapNotNull null
        Rival(
            uid = parts.getOrElse(3) { "" }.trim(),
            name = name,
            score = parts.getOrElse(2) { "" }.trim(),
            detail = parts.getOrElse(5) { "" }.trim(),
        )
    }

internal fun JSONObject.toUserProfile(): UserProfile {
    fun top(uidKey: String, nameKey: String): List<NamedRef> =
        parseTopRefs(stringList(uidKey), stringList(nameKey))

    val honorList = objects("honors").map { item ->
        ProfileHonor(
            eventId = item.trimmed("eventid"),
            subject = item.trimmed("subject"),
            image = item.trimmed("honor"),
            honorTitle = item.trimmed("honorname").ifBlank { item.trimmed("rank") },
        )
    }

    return UserProfile(
        uid = trimmed("uid").ifBlank { trimmed("id") },
        username = trimmed("username"),
        realname = trimmed("realname"),
        avatar = trimmed("realpic").ifBlank { trimmed("image") },
        scope = trimmed("scope").ifBlank { "全国" },
        rank = trimmed("rank"),
        score = trimmed("score"),
        yearScore = trimmed("maxScoreTheYear"),
        maxScore = trimmed("maxscore"),
        hasFollowed = intOrNull("hasFollowed") ?: -1,
        description = string("description"),
        sex = trimmed("sex"),
        age = trimmed("age"),
        resideProvince = trimmed("resideprovince"),
        background = trimmed("bg"),
        blade = listOf(trimmed("qiupai"), trimmed("qiupaitype")).filter { it.isNotBlank() }.joinToString(" "),
        foreRubber = listOf(trimmed("zhengshou"), trimmed("zhengshoutype")).filter { it.isNotBlank() }.joinToString(" "),
        backRubber = listOf(trimmed("fanshou"), trimmed("fanshoutype")).filter { it.isNotBlank() }.joinToString(" "),
        cities = stringList("allCities"),
        oftenPlayers = stringList("OftenPlayer"),
        beatTop3 = top("Top3OfBeat", "Top3OfBeatUsernameScore"),
        playedTop3 = top("TopPlayer", "TopPlayerUsernameScore"),
        beatMenTop3 = top("Top3ManOfBeat", "Top3ManOfBeatUsernameScore"),
        beatWomenTop3 = top("Top3WomanOfBeat", "Top3WomanOfBeatUsernameScore"),
        rivals = parseRivals(string("kuzhu")),
        luckyRivals = parseRivals(string("fuxing")),
        honors = honorList,
    )
}

data class UserTag(
    val name: String,
    val etype: String,
    val count: Int,
    val selected: Boolean,
)

data class ScorePoint(
    val date: String,
    val postScore: Int,
    val title: String,
    val province: String,
    val city: String,
)

internal fun JSONObject.toScorePoint(): ScorePoint = ScorePoint(
    date = trimmed("dateline"),
    postScore = int("postscore", 0),
    title = trimmed("title"),
    province = trimmed("province"),
    city = trimmed("city"),
)

data class GamePlayer(
    val uid: String,
    val name: String,
) {
    val hasValidUid: Boolean get() = uid.isNotBlank() && uid != "0"
}

data class UserGame(
    val gameId: String,
    val uid1: String,
    val uid2: String,
    val username1: String,
    val username2: String,
    val realname1: String,
    val realname2: String,
    val result1: String,
    val result2: String,
    val score1: String,
    val score2: String,
    val eventId: String,
    val date: String,
    val groupId: String,
    val flag: String,
    val uid11: String = "",
    val uid22: String = "",
    val username11: String = "",
    val username22: String = "",
) {
    private fun isSecondSide(myUid: String): Boolean =
        uid2 == myUid || (flag == "1" && uid22 == myUid)

    private fun sideOnePlayers(): List<GamePlayer> = buildList {
        add(GamePlayer(uid = uid1, name = username1.ifBlank { realname1 }.ifBlank { "选手" }))
        if (flag == "1" && username11.isNotBlank()) {
            add(GamePlayer(uid = uid11, name = username11))
        }
    }

    private fun sideTwoPlayers(): List<GamePlayer> = buildList {
        add(GamePlayer(uid = uid2, name = username2.ifBlank { realname2 }.ifBlank { "选手" }))
        if (flag == "1" && username22.isNotBlank()) {
            add(GamePlayer(uid = uid22, name = username22))
        }
    }

    fun ownPlayers(myUid: String): List<GamePlayer> =
        if (isSecondSide(myUid)) sideTwoPlayers() else sideOnePlayers()

    fun opponentPlayers(myUid: String): List<GamePlayer> =
        if (isSecondSide(myUid)) sideOnePlayers() else sideTwoPlayers()

    fun opponentUid(myUid: String): String = if (isSecondSide(myUid)) uid1 else uid2

    fun opponentName(myUid: String): String =
        opponentPlayers(myUid).firstOrNull()?.name ?: "选手"

    fun ownResult(myUid: String): String = if (isSecondSide(myUid)) result2 else result1

    fun opponentResult(myUid: String): String = if (isSecondSide(myUid)) result1 else result2

    fun ownChange(myUid: String): String = if (isSecondSide(myUid)) score2 else score1
}

internal fun JSONObject.toUserGame(): UserGame = UserGame(
    gameId = trimmed("gameid"),
    uid1 = trimmed("uid1"),
    uid2 = trimmed("uid2"),
    username1 = trimmed("username1").ifBlank { trimmed("username11") },
    username2 = trimmed("username2").ifBlank { trimmed("username22") },
    realname1 = trimmed("realname1"),
    realname2 = trimmed("realname2"),
    result1 = trimmed("result1"),
    result2 = trimmed("result2"),
    score1 = trimmed("score1"),
    score2 = trimmed("score2"),
    eventId = trimmed("eventid"),
    date = trimmed("dateline"),
    groupId = trimmed("groupid"),
    flag = trimmed("flag"),
    uid11 = trimmed("uid11"),
    uid22 = trimmed("uid22"),
    username11 = trimmed("username11"),
    username22 = trimmed("username22"),
)

data class GameInfo(
    val gameId: String,
    val eventId: String,
    val uid1: String,
    val uid2: String,
    val username1: String,
    val username2: String,
    val realname1: String,
    val realname2: String,
    val result1: String,
    val result2: String,
    val changeScore1: String,
    val changeScore2: String,
    val beforeScore1: String,
    val beforeScore2: String,
    val afterScore1: String,
    val afterScore2: String,
    val title: String,
    val startTime: String,
    val groupId: String,
    val flag: String,
) {
    val winnerSide: Int?
        get() {
            val a = result1.trim().toIntOrNull()
            val b = result2.trim().toIntOrNull()
            return if (a != null && b != null && a != b) if (a > b) 1 else 2 else null
        }
}

internal fun JSONObject.toGameInfo(): GameInfo {
    val rawChange1 = trimmed("change_score1")
    val rawChange2 = trimmed("change_score2")
    val rawBefore1 = trimmed("before_score1")
    val rawBefore2 = trimmed("before_score2")
    val rawAfter1 = trimmed("after_score1")
    val rawAfter2 = trimmed("after_score2")
    return GameInfo(
        gameId = trimmed("gameid"),
        eventId = trimmed("eventid"),
        uid1 = trimmed("uid1"),
        uid2 = trimmed("uid2"),
        username1 = trimmed("username1"),
        username2 = trimmed("username2"),
        realname1 = trimmed("realname1"),
        realname2 = trimmed("realname2"),
        result1 = trimmed("result1"),
        result2 = trimmed("result2"),
        changeScore1 = rawChange1,
        changeScore2 = rawChange2,
        // The live game detail sometimes returns 0 for before_score while the
        // player's pre-event rating is supplied in score1/score2 instead.
        beforeScore1 = rawBefore1.takeUnless { it.isBlank() || it == "0" } ?: trimmed("score1"),
        beforeScore2 = rawBefore2.takeUnless { it.isBlank() || it == "0" } ?: trimmed("score2"),
        afterScore1 = rawAfter1.takeUnless { it == "0" && rawChange1.contains("尚未") }.orEmpty(),
        afterScore2 = rawAfter2.takeUnless { it == "0" && rawChange2.contains("尚未") }.orEmpty(),
        title = trimmed("title"),
        startTime = trimmed("start_time"),
        groupId = trimmed("groupid"),
        flag = trimmed("flag"),
    )
}

data class GameDetail(
    val current: GameInfo,
    val history: List<GameInfo>,
    val winCount1: Int,
    val winCount2: Int,
)

internal fun JSONObject.toGameDetail(): GameDetail = GameDetail(
    current = (optJSONObject("current_game") ?: JSONObject()).toGameInfo(),
    history = objects("history_game").map { it.toGameInfo() },
    winCount1 = int("winCount1", 0),
    winCount2 = int("winCount2", 0),
)

data class Followee(
    val uid: String,
    val nickname: String,
    val realname: String,
    val avatar: String,
) {
    val displayName: String get() = nickname.ifBlank { realname }.ifBlank { "球友" }
    val handle: String get() = realname.takeIf { it.isNotBlank() && it != displayName }.orEmpty()
}

data class ProfileEvent(
    val id: String,
    val title: String,
    val city: String,
    val startTime: String,
    val status: String,
    val poster: String,
) {
    val posterUrl: String get() = poster.takeIf { it.startsWith("http") }.orEmpty()
}
