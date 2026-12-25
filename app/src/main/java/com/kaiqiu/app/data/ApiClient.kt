package com.kaiqiu.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/** Exceptions that are meaningful to the UI layer. */
open class KaiqiuException(message: String, cause: Throwable? = null) : Exception(message, cause)
class AuthRequiredException(message: String = "请先登录开球网账号") : KaiqiuException(message)
class ApiException(message: String, val code: Int = -1) : KaiqiuException(message)
class NetworkException(message: String, cause: Throwable? = null) : KaiqiuException(message, cause)

/**
 * The Kaiqiu backend authenticates browser/mini-program calls with a short-lived
 * MD5 signature. Keep this implementation byte-for-byte compatible with
 * kaiqiu-web/src/utils/sign.js.
 */
object Signing {
    const val SALT = "e8b7a4e1-06d3-4e0b-95cf-9f0450072389"

    fun md5Hex(raw: String): String {
        val digest = MessageDigest.getInstance("MD5").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun signParams(nowMillis: Long): Map<String, String> {
        val timestamp = nowMillis.toString()
        val mixed = timestamp.dropLast(4) + timestamp.takeLast(4).replace('1', 'l')
        return mapOf(
            "timestamp" to timestamp,
            "token" to md5Hex(SALT + mixed),
        )
    }
}

/**
 * Small OkHttp client for the legacy form API. No interceptor logs credentials or
 * response bodies. The user token is sent in the `token` header (matching the web
 * app), while a different, signed `token` query/form field is generated per call.
 */
class ApiClient(
    private val baseUrl: String = DEFAULT_BASE_URL,
    private val tokenProvider: () -> String? = { null },
    private val nowMillis: () -> Long = { System.currentTimeMillis() },
    private val client: OkHttpClient = defaultClient(),
) {
    suspend fun get(path: String, params: Map<String, Any?> = emptyMap()): Any? =
        execute(path, params, form = false, signed = true).opt("data")?.takeUnless { it == JSONObject.NULL }

    suspend fun postForm(
        path: String,
        params: Map<String, Any?> = emptyMap(),
        signed: Boolean = true,
    ): Any? = execute(path, params, form = true, signed = signed).opt("data")?.takeUnless { it == JSONObject.NULL }

    suspend fun postMessage(path: String, params: Map<String, Any?> = emptyMap()): String =
        execute(path, params, form = true, signed = true).trimmed("msg")

    private suspend fun execute(
        path: String,
        params: Map<String, Any?>,
        form: Boolean,
        signed: Boolean,
    ): JSONObject = withContext(Dispatchers.IO) {
        val finalParams = LinkedHashMap<String, Any?>()
        params.forEach { (key, value) -> if (value != null) finalParams[key] = value }
        if (signed) finalParams.putAll(Signing.signParams(nowMillis()))

        val requestBuilder = Request.Builder()
            .header("Accept", "application/json")
            .header("User-Agent", "KaiqiuAndroid/1.0")
        tokenProvider()?.takeIf { it.isNotBlank() }?.let { requestBuilder.header("token", it) }

        if (form) {
            val body = FormBody.Builder()
            finalParams.forEach { (key, value) ->
                val text = when (value) {
                    is Boolean -> if (value) "1" else "0"
                    else -> value.toString()
                }
                body.add(key, text)
            }
            requestBuilder.url(baseUrl.trimEnd('/') + "/" + path.trimStart('/')).post(body.build())
        } else {
            val urlBuilder = (baseUrl.trimEnd('/') + "/" + path.trimStart('/')).toHttpUrl().newBuilder()
            finalParams.forEach { (key, value) ->
                val text = when (value) {
                    is Boolean -> if (value) "1" else "0"
                    else -> value.toString()
                }
                urlBuilder.addQueryParameter(key, text)
            }
            requestBuilder.url(urlBuilder.build()).get()
        }

        try {
            client.newCall(requestBuilder.build()).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                val payload = runCatching { JSONObject(raw) }.getOrNull()

                if (response.code == 401) {
                    throw AuthRequiredException("登录状态已失效，请重新登录")
                }
                if (!response.isSuccessful) {
                    val serverMessage = payload?.trimmed("msg").orEmpty()
                    throw ApiException(
                        serverMessage.ifBlank { "请求失败（HTTP ${response.code}）" },
                        response.code,
                    )
                }
                if (payload == null) throw ApiException("服务返回数据异常，请稍后重试")

                val code = payload.intOrNull("code") ?: -1
                if (code != 1) {
                    val message = payload.trimmed("msg")
                    if (looksLikeAuthError(message)) {
                        throw AuthRequiredException(message.ifBlank { "请先登录开球网账号" })
                    }
                    throw ApiException(message.ifBlank { "请求失败（$code）" }, code)
                }
                payload
            }
        } catch (e: IOException) {
            throw NetworkException(friendlyNetworkMessage(e), e)
        }
    }

    private fun looksLikeAuthError(message: String): Boolean {
        val lower = message.lowercase()
        if (lower.contains("token") && (lower.contains("失效") || lower.contains("过期"))) return true
        return message.contains("还未登录") || message.contains("未登录") ||
            message.contains("无此操作权限") || message.contains("请先登录")
    }

    private fun friendlyNetworkMessage(error: IOException): String = when (error) {
        is UnknownHostException -> "网络不可用，请检查网络后重试"
        is SocketTimeoutException -> "请求超时，请稍后重试"
        else -> "网络请求失败，请稍后重试"
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://kaiqiuwang.cc/xcx/public/index.php/api/"

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .callTimeout(40, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }
}

/** Converts any thrown exception into a concise, user-facing Chinese message. */
fun Throwable.toUserMessage(): String = when (this) {
    is KaiqiuException -> message ?: "请求失败"
    is IOException -> "网络请求失败，请稍后重试"
    else -> message?.takeIf { it.isNotBlank() } ?: "发生未知错误，请重试"
}
