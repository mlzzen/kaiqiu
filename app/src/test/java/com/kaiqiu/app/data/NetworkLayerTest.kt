package com.kaiqiu.app.data

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.URLDecoder
import java.time.LocalDate
import java.time.ZoneId

class NetworkLayerTest {
    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun fixture(name: String): String {
        val stream = javaClass.classLoader!!.getResourceAsStream("fixtures/$name")
        assertNotNull("Missing fixture: $name", stream)
        return stream!!.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    private fun enqueue(body: String, code: Int = 200) {
        server.enqueue(
            MockResponse()
                .setResponseCode(code)
                .setHeader("Content-Type", "application/json; charset=utf-8")
                .setBody(body),
        )
    }

    private fun apiClient(token: String? = null): ApiClient = ApiClient(
        baseUrl = server.url("/api/").toString(),
        tokenProvider = { token },
        nowMillis = { FIXED_TIMESTAMP },
        client = OkHttpClient(),
    )

    private fun decodeForm(raw: String): Map<String, String> =
        raw.split("&").filter { it.contains("=") }.associate { pair ->
            val key = pair.substringBefore("=")
            val value = pair.substringAfter("=", "")
            URLDecoder.decode(key, "UTF-8") to URLDecoder.decode(value, "UTF-8")
        }

    @Test
    fun get_signsQueryAndSendsAuthHeaderSeparately() = runBlocking {
        enqueue("""{"code":1,"msg":"","data":{"hello":"world"}}""")

        val data = apiClient(token = "auth-token").get(
            "/test/path",
            mapOf("q" to "成都", "page" to 2),
        ) as JSONObject

        assertEquals("world", data.getString("hello"))
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/api/test/path", request.requestUrl!!.encodedPath)
        assertEquals("auth-token", request.getHeader("token"))
        assertEquals("成都", request.requestUrl!!.queryParameter("q"))
        assertEquals("2", request.requestUrl!!.queryParameter("page"))
        assertEquals(FIXED_TIMESTAMP.toString(), request.requestUrl!!.queryParameter("timestamp"))
        // The signed `token` query field must differ from the user's auth token in the header.
        assertEquals(EXPECTED_SIGNATURE, request.requestUrl!!.queryParameter("token"))
    }

    @Test
    fun postForm_sendsSignedFieldsAndAuthHeader() = runBlocking {
        enqueue("""{"code":1,"msg":"","data":{"ok":1}}""")

        val data = apiClient(token = "auth-token").postForm(
            "/post",
            mapOf("account" to "abc", "enabled" to true, "skipped" to null),
        ) as JSONObject

        assertEquals(1, data.getInt("ok"))
        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("auth-token", request.getHeader("token"))
        assertTrue(request.getHeader("Content-Type")!!.startsWith("application/x-www-form-urlencoded"))
        val form = decodeForm(request.body.readUtf8())
        assertEquals("abc", form["account"])
        assertEquals("1", form["enabled"])
        assertEquals(FIXED_TIMESTAMP.toString(), form["timestamp"])
        assertEquals(EXPECTED_SIGNATURE, form["token"])
        assertFalse(form.containsKey("skipped"))
    }

    @Test
    fun unsignedLogin_omitsSignatureAndHeader() = runBlocking {
        enqueue("""{"code":1,"msg":"","data":{"userinfo":{"token":"jwt","uid":"7"}}}""")

        val data = apiClient(token = null).postForm(
            "/user/login",
            mapOf("account" to "demo", "password" to "secret1"),
            signed = false,
        ) as JSONObject

        assertEquals("jwt", data.getJSONObject("userinfo").getString("token"))
        val request = server.takeRequest()
        assertNull(request.getHeader("token"))
        val form = decodeForm(request.body.readUtf8())
        assertEquals("demo", form["account"])
        assertEquals("secret1", form["password"])
        assertFalse(form.containsKey("timestamp"))
        assertFalse(form.containsKey("token"))
    }

    @Test
    fun http401_mapsToAuthRequiredException() {
        enqueue("""{"code":0,"msg":"unauthorized"}""", code = 401)
        val error = runCatching { runBlocking { apiClient().get("/protected") } }.exceptionOrNull()
        assertTrue(error is AuthRequiredException)
    }

    @Test
    fun legacyLoginMessage_mapsToAuthRequiredException() {
        enqueue("""{"code":0,"msg":"您还未登录，无此操作权限","data":null}""")
        val error = runCatching { runBlocking { apiClient().get("/protected") } }.exceptionOrNull()
        assertTrue(error is AuthRequiredException)
    }

    @Test
    fun businessError_mapsToApiExceptionWithServerMessage() {
        enqueue("""{"code":0,"msg":"余额不足","data":null}""")
        val error = runCatching { runBlocking { apiClient().get("/business") } }.exceptionOrNull()
        assertTrue(error is ApiException)
        assertEquals("余额不足", error!!.message)
    }

    @Test
    fun cities_areParsedAndCached() = runBlocking {
        enqueue(fixture("cities.json"))
        val repository = KaiqiuRepository(apiClient())

        val first = repository.getCities()
        val second = repository.getCities()

        assertEquals(361, first.size)
        assertEquals(361, second.size)
        assertEquals("成都市", first.first { it.id == "33008" }.name)
        assertEquals(1, server.requestCount)

        val request = server.takeRequest()
        assertEquals("/api/publicc/GetCities", request.requestUrl!!.encodedPath)
        assertEquals("GET", request.method)
        assertEquals(EXPECTED_SIGNATURE, request.requestUrl!!.queryParameter("token"))
    }

    @Test
    fun homeEvents_sendExpectedFormAndParseList() = runBlocking {
        enqueue(fixture("home.json"))
        val repository = KaiqiuRepository(apiClient())

        val events = repository.getHomeEvents("成都市", 1)

        assertEquals(23, events.size)
        assertEquals("279594", events.first().id)
        val form = decodeForm(server.takeRequest().body.readUtf8())
        assertEquals("成都市", form["city"])
        assertEquals("1", form["page"])
        assertEquals("0", form["search"])
        assertEquals("4", form["sort"])
        assertEquals("", form["eventTitle"])
        assertEquals(EXPECTED_SIGNATURE, form["token"])
        assertEquals(KaiqiuRepository.DEFAULT_LNG, form["lng"])
    }

    @Test
    fun searchEvents_convertsChinaLocalDatesToEpochSeconds() = runBlocking {
        enqueue("""{"code":1,"msg":"","data":{"data":[]}}""")
        val repository = KaiqiuRepository(apiClient())
        val start = LocalDate.of(2026, 12, 24)
        val end = LocalDate.of(2026, 12, 26)
        val tags = linkedSetOf("网红", "青少年")

        repository.searchEvents("迎新赛", 2, "成都市", "lt50", start, end, tags)

        val form = decodeForm(server.takeRequest().body.readUtf8())
        val zone = ZoneId.of("Asia/Shanghai")
        assertEquals(start.atStartOfDay(zone).toEpochSecond().toString(), form["startMatchTimestamp"])
        assertEquals(end.plusDays(1).atStartOfDay(zone).minusSeconds(1).toEpochSecond().toString(), form["endMatchTimestamp"])
        assertEquals("lt50", form["distance"])
        assertEquals("网红,青少年", form["quickTags"])
        assertEquals("迎新赛", form["eventTitle"])
        assertEquals("1", form["search"])
        assertEquals("2", form["page"])
    }

    @Test
    fun login_parsesUserInfoAndToken() = runBlocking {
        enqueue("""{"code":1,"msg":"","data":{"userinfo":{"token":"jwt-demo","uid":"10086","id":"10086","username":"球友","realname":"张同学","score":"1800"}}}""")
        val repository = KaiqiuRepository(apiClient())

        val session = repository.login(" 球友 ", "secret1")

        assertEquals("jwt-demo", session.token)
        assertEquals("10086", session.account.uid)
        assertEquals("张同学", session.account.realname)
        assertEquals("1800", session.account.score)
        val request = server.takeRequest()
        val form = decodeForm(request.body.readUtf8())
        assertEquals("球友", form["account"])
        assertEquals("secret1", form["password"])
        assertFalse(form.containsKey("timestamp"))
        assertFalse(form.containsKey("token"))
    }

    @Test
    fun login_http401BecomesFriendlyCredentialError() {
        enqueue("""{"msg":"Unauthorized"}""", code = 401)
        val repository = KaiqiuRepository(apiClient())
        val error = runCatching { runBlocking { repository.login("demo", "secret1") } }.exceptionOrNull()
        assertTrue(error is ApiException)
        assertEquals("账号或密码错误，请检查后重试", error!!.message)
    }

    @Test
    fun searchPlayers_sendsCityAndParsesRows() = runBlocking {
        enqueue(fixture("users.json"))
        val repository = KaiqiuRepository(apiClient(token = "auth"))

        val rows = repository.searchPlayers("樊振东", 1, "成都市")

        assertEquals(20, rows.size)
        assertEquals("樊振东", rows.first().displayName)
        // This unfiltered fixture has no avatar column, so the parser must stay tolerant.
        assertEquals("", rows.first().avatar)
        val request = server.takeRequest()
        assertEquals("/api/user/lists", request.requestUrl!!.encodedPath)
        assertEquals("auth", request.getHeader("token"))
        val url = request.requestUrl!!
        assertEquals("樊振东", url.queryParameter("key"))
        assertEquals("成都市", url.queryParameter("now"))
        assertEquals("-1", url.queryParameter("city"))
        assertEquals("2", url.queryParameter("sort"))
        assertEquals("1", url.queryParameter("page"))
        assertEquals(EXPECTED_SIGNATURE, url.queryParameter("token"))
    }

    @Test
    fun userGames_parsesDataWrapperAndReturnsTenRows() = runBlocking {
        enqueue(fixture("user_games.json"))
        val repository = KaiqiuRepository(apiClient())

        val games = repository.getUserGames("15865", 1)

        assertEquals(10, games.size)
        assertEquals("19737894", games.first().gameId)
        val request = server.takeRequest()
        assertEquals("/api/User/getGames", request.requestUrl!!.encodedPath)
        assertEquals("15865", request.requestUrl!!.queryParameter("uid"))
        assertEquals("1", request.requestUrl!!.queryParameter("page"))
    }

    @Test
    fun arenaSearch_sendsExpectedFormAndParsesRows() = runBlocking {
        enqueue(fixture("arenas.json"))
        val repository = KaiqiuRepository(apiClient())

        val rows = repository.searchArenas("乒乓", 1)

        assertEquals(10, rows.size)
        assertEquals("山东医药大学乒乓球馆", rows.first().name)
        val form = decodeForm(server.takeRequest().body.readUtf8())
        assertEquals("乒乓", form["key"])
        assertEquals("1", form["page"])
        assertEquals(EXPECTED_SIGNATURE, form["token"])
    }

    companion object {
        private const val FIXED_TIMESTAMP = 1_798_118_144_123L
        private const val EXPECTED_SIGNATURE = "c57d3d7841e87c8629b39b4127f14064"
    }
}
