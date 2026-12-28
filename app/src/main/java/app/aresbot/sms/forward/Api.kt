package app.aresbot.sms.forward

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

private const val TIMEOUT_MS = 10_000

enum class Reply { OK, UNAUTHORIZED, UNKNOWN_NUMBER, RETRY, FAILED }

sealed interface LinkReply {
    data class Linked(val token: String) : LinkReply
    data object BadCode : LinkReply
    data object Retry : LinkReply
    data object Failed : LinkReply
}

/** The phone API of Ares Connect. Blocking: call it off the main thread. */
class Api(private val base: String, allowHttp: Boolean) {
    init {
        require(allowHttp || base.startsWith("https://")) { "The server must use https" }
    }

    /** [status] is null when the server could not be reached. */
    private class Answer(val status: Int?, val body: String = "")

    fun link(code: String, name: String): LinkReply {
        val answer = send("POST", "/phone/v1/link", null, JSONObject().put("code", code).put("name", name))
        return when (answer.status) {
            201 -> try {
                LinkReply.Linked(JSONObject(answer.body).getString("token"))
            } catch (_: JSONException) {
                LinkReply.Failed
            }
            401 -> LinkReply.BadCode
            else -> if (reply(answer.status) == Reply.RETRY) LinkReply.Retry else LinkReply.Failed
        }
    }

    fun state(token: String, state: PhoneState): Reply = reply(
        send(
            "PUT", "/phone/v1/state", token,
            JSONObject().put("forwarding", state.forwarding).put("numbers", JSONArray(state.numbers)),
        ).status,
    )

    fun code(token: String, number: String, code: String, ageMs: Long): Reply = reply(
        send(
            "POST", "/phone/v1/codes", token,
            JSONObject().put("number", number).put("code", code).put("age_ms", ageMs),
        ).status,
    )

    fun unlink(token: String): Reply = reply(send("DELETE", "/phone/v1/link", token, null).status)

    private fun reply(status: Int?): Reply = when {
        status == null || status == 429 || status >= 500 -> Reply.RETRY
        status in 200..299 -> Reply.OK
        status == 401 -> Reply.UNAUTHORIZED
        status == 422 -> Reply.UNKNOWN_NUMBER
        else -> Reply.FAILED
    }

    private fun send(method: String, path: String, token: String?, body: JSONObject?): Answer {
        var connection: HttpURLConnection? = null
        return try {
            connection = URL(base + path).openConnection() as HttpURLConnection
            connection.requestMethod = method
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.instanceFollowRedirects = false
            connection.useCaches = false
            token?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { it.write(body.toString().encodeToByteArray()) }
            }
            val status = connection.responseCode
            // Only linking has an answer to read.
            Answer(status, if (status == 201) connection.inputStream.use { it.readBytes().decodeToString() } else "")
        } catch (_: IOException) {
            Answer(null)
        } finally {
            connection?.disconnect()
        }
    }
}

/** A server that does not know the number yet gets the state and one more try. */
fun uploadCode(api: Api, token: String, number: String, code: String, ageMs: Long, state: PhoneState): Reply {
    val first = api.code(token, number, code, ageMs)
    if (first != Reply.UNKNOWN_NUMBER) return first
    val sent = api.state(token, state)
    return if (sent == Reply.OK) api.code(token, number, code, ageMs) else sent
}
