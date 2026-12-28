package app.aresbot.sms

import app.aresbot.sms.forward.Api
import app.aresbot.sms.forward.LinkReply
import app.aresbot.sms.forward.PhoneState
import app.aresbot.sms.forward.Reply
import app.aresbot.sms.forward.uploadCode
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test

class ApiTest {
    private data class Request(val method: String, val path: String, val auth: String?, val body: String)

    private val requests = mutableListOf<Request>()
    private val answers = ArrayDeque<Pair<Int, String>>()
    private lateinit var server: HttpServer
    private lateinit var api: Api

    @Before
    fun start() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            requests += Request(
                exchange.requestMethod,
                exchange.requestURI.path,
                exchange.requestHeaders.getFirst("Authorization"),
                exchange.requestBody.readBytes().decodeToString(),
            )
            val (status, body) = answers.removeFirstOrNull() ?: (500 to "")
            if (status == 302) exchange.responseHeaders.add("Location", "/elsewhere")
            val bytes = body.encodeToByteArray()
            exchange.sendResponseHeaders(status, if (bytes.isEmpty()) -1 else bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
        server.start()
        api = Api("http://127.0.0.1:${server.address.port}", allowHttp = true)
    }

    @After
    fun stop() = server.stop(0)

    private fun answer(status: Int, body: String = "") = answers.add(status to body)

    @Test
    fun `linking sends the code and name and reads the token`() {
        answer(201, """{"token":"aressms_abc"}""")

        assertEquals(LinkReply.Linked("aressms_abc"), api.link("ABCDEFGH", "Redmi \"A\""))

        val request = requests.single()
        assertEquals("POST /phone/v1/link", "${request.method} ${request.path}")
        assertEquals(null, request.auth)
        assertEquals("ABCDEFGH", JSONObject(request.body).getString("code"))
        assertEquals("Redmi \"A\"", JSONObject(request.body).getString("name"))
    }

    @Test
    fun `linking tells a bad code from a problem to retry`() {
        answer(401, """{"error":"bad_code"}""")
        answer(429)
        answer(503)
        answer(400)
        answer(201, "not json")

        assertEquals(LinkReply.BadCode, api.link("x", "y"))
        assertEquals(LinkReply.Retry, api.link("x", "y"))
        assertEquals(LinkReply.Retry, api.link("x", "y"))
        assertEquals(LinkReply.Failed, api.link("x", "y"))
        assertEquals(LinkReply.Failed, api.link("x", "y"))
    }

    @Test
    fun `state, code and unlink carry the token`() {
        repeat(3) { answer(204) }

        assertEquals(Reply.OK, api.state("t", PhoneState(true, listOf("+573000000001"))))
        assertEquals(Reply.OK, api.code("t", "+573000000001", "123456", 1500))
        assertEquals(Reply.OK, api.unlink("t"))

        assertEquals(
            listOf("PUT /phone/v1/state", "POST /phone/v1/codes", "DELETE /phone/v1/link"),
            requests.map { "${it.method} ${it.path}" },
        )
        assertEquals(List(3) { "Bearer t" }, requests.map { it.auth })
        assertEquals("+573000000001", JSONObject(requests[0].body).getJSONArray("numbers").getString(0))
        assertEquals(true, JSONObject(requests[0].body).getBoolean("forwarding"))
        assertEquals("123456", JSONObject(requests[1].body).getString("code"))
        assertEquals(1500, JSONObject(requests[1].body).getLong("age_ms"))
    }

    @Test
    fun `each status has its meaning`() {
        val expected = listOf(
            401 to Reply.UNAUTHORIZED,
            422 to Reply.UNKNOWN_NUMBER,
            429 to Reply.RETRY,
            500 to Reply.RETRY,
            503 to Reply.RETRY,
            400 to Reply.FAILED,
            302 to Reply.FAILED,
        )
        expected.forEach { (status, reply) ->
            answer(status)
            assertEquals("$status", reply, api.code("t", "+573000000001", "123456", 0))
        }
        // The redirect was not followed.
        assertEquals(expected.size, requests.size)
    }

    @Test
    fun `no server is a reason to retry`() {
        server.stop(0)

        assertEquals(Reply.RETRY, api.unlink("t"))
        assertEquals(LinkReply.Retry, api.link("x", "y"))
    }

    @Test
    fun `plain HTTP is refused outside debug builds`() {
        assertThrows(IllegalArgumentException::class.java) { Api("http://example.com", allowHttp = false) }
        Api("https://example.com", allowHttp = false)
    }

    private fun upload() = uploadCode(api, "t", "+573000000001", "123456", 0, PhoneState(true, listOf("+573000000001")))

    @Test
    fun `an unknown number sends the state and tries once more`() {
        answer(422)
        answer(204)
        answer(204)

        assertEquals(Reply.OK, upload())
        assertEquals(listOf("POST", "PUT", "POST"), requests.map { it.method })
    }

    @Test
    fun `a number that stays unknown is not tried forever`() {
        answer(422)
        answer(204)
        answer(422)

        assertEquals(Reply.UNKNOWN_NUMBER, upload())
        assertEquals(3, requests.size)
    }

    @Test
    fun `a state that cannot be sent ends the attempt`() {
        answer(422)
        answer(503)

        assertEquals(Reply.RETRY, upload())
        assertEquals(2, requests.size)
    }
}
