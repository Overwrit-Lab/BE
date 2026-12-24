package com.overwrit.member.interfaces.controller

import com.overwrit.member.application.dto.LogInRequest
import com.overwrit.member.application.usecase.LogInUseCase
import com.overwrit.member.domain.vo.LoginProvider
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.web.util.UriComponentsBuilder
import tools.jackson.databind.json.JsonMapper
import java.net.CookieManager
import java.net.URI
import java.net.URLDecoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpRequest.BodyPublishers
import java.net.http.HttpResponse
import java.net.http.HttpResponse.BodyHandlers
import java.util.UUID
import java.util.concurrent.Callable
import java.util.concurrent.Executors

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class LoginApiTest(
    @LocalServerPort private val port: Int,
    @Autowired private val json: JsonMapper,
    @Autowired private val jdbc: JdbcTemplate,
    @Autowired private val logIn: LogInUseCase,
) {
    @Test
    fun `GitHub로 다시 로그인하면 같은 회원이고 고친 이름이 남는다`() {
        val id = System.nanoTime()
        server.gitHubUser = """{"id":$id,"login":"gildong","name":"홍길동"}"""
        val first = Browser()

        assertThat(first.logIn("github").location()).isEqualTo("$WEB/login/complete")
        assertThat(first.myName()).isEqualTo("홍길동")
        assertThat(first.send("PUT", "/api/v1/members/me", """{"name":"고친 이름"}""").statusCode()).isEqualTo(200)

        server.gitHubUser = """{"id":$id,"login":"renamed","name":"다른 이름"}"""
        val second = Browser().apply { logIn("github") }
        assertThat(second.myName()).isEqualTo("고친 이름")
        assertThat(memberIds(LoginProvider.GITHUB, "$id")).hasSize(1)
    }

    @Test
    fun `Google로 로그인하고 이름이 없으면 기본 이름을 쓴다`() {
        val sub = "google-${UUID.randomUUID()}"
        val browser = Browser()

        val authorize = browser.startLogin("google")
        assertThat(authorize["scope"]).isEqualTo("openid profile")
        server.googleUser(sub, name = null, nonce = authorize.getValue("nonce"))
        assertThat(browser.finishLogin("google", authorize["state"]).location()).isEqualTo("$WEB/login/complete")

        assertThat(browser.myName()).isEqualTo("새 회원")
        assertThat(memberIds(LoginProvider.GOOGLE, sub)).hasSize(1)
    }

    @Test
    fun `세션에는 회원 ID만 남고, 로그인하면 세션 ID가 바뀌며 30일로 늘어난다`() {
        val id = System.nanoTime()
        server.gitHubUser = """{"id":$id,"login":"gildong","name":"홍길동"}"""
        val browser = Browser()

        val authorize = browser.startLogin("github")
        assertThat(authorize["redirect_uri"]).isEqualTo("$WEB/api/v1/auth/callback/github")
        assertThat(authorize["code_challenge_method"]).isEqualTo("S256")
        assertThat(authorize).doesNotContainKey("scope")
        val before = browser.cookie("SESSION")
        val finished = browser.finishLogin("github", authorize["state"])

        assertThat(browser.cookie("SESSION")).isNotEqualTo(before)
        assertThat(finished.headers().allValues("Set-Cookie").single { it.startsWith("SESSION=") })
            .contains("HttpOnly", "SameSite=Lax")
        assertThat(server.tokenRequest).contains("code_verifier=")
        val memberId = memberIds(LoginProvider.GITHUB, "$id").single().toString()
        val sessions =
            jdbc.queryForList(
                """
                SELECT max_inactive_interval, attribute_bytes
                FROM spring_session JOIN spring_session_attributes ON session_primary_id = primary_id
                WHERE principal_name = ?
                """,
                memberId,
            )
        assertThat(sessions).hasSize(1)
        assertThat(sessions.single()["max_inactive_interval"]).isEqualTo(30 * 24 * 60 * 60)
        val stored = String(sessions.single()["attribute_bytes"] as ByteArray, Charsets.ISO_8859_1)
        assertThat(stored).contains(memberId).doesNotContain("gildong", FakeLoginServer.ACCESS_TOKEN)
    }

    @Test
    fun `로그인을 취소하거나 state가 틀리면 로그인되지 않는다`() {
        server.gitHubUser = """{"id":${System.nanoTime()},"login":"gildong","name":"홍길동"}"""
        val browser = Browser()

        val state = browser.startLogin("github")["state"]
        val cancelled = browser.send("GET", "/api/v1/auth/callback/github?error=access_denied&state=$state")
        browser.startLogin("github")
        val forged = browser.finishLogin("github", "forged")
        val unknown = browser.send("GET", "/api/v1/auth/login/unknown")

        for (result in listOf(cancelled, forged, unknown)) {
            assertThat(result.location()).isEqualTo("$WEB/login?error=failed")
        }
        assertError(browser.send("GET", "/api/v1/members/me"), 401, "LOGIN_REQUIRED")
    }

    @Test
    fun `로그인하지 않으면 공개 조회만 되고 세션도 생기지 않는다`() {
        val browser = Browser()

        assertThat(browser.send("GET", "/api/v1/members/${UUID.randomUUID()}/posts").statusCode()).isEqualTo(200)
        for (path in listOf("/api/v1/members/me", "/api/v1/members/me/posts", "/api/v1/posts/${UUID.randomUUID()}")) {
            assertError(browser.send("GET", path), 401, "LOGIN_REQUIRED")
        }
        assertError(browser.send("POST", "/api/v1/posts", """{"kind":"DEV"}"""), 401, "LOGIN_REQUIRED")
        assertThat(browser.cookie("SESSION")).isNull()
    }

    @Test
    fun `CSRF 토큰이 없으면 거부하고, 로그아웃하면 세션이 끝난다`() {
        server.gitHubUser = """{"id":${System.nanoTime()},"login":"gildong","name":null}"""
        val browser = Browser().apply { logIn("github") }
        assertThat(browser.myName()).isEqualTo("gildong")
        val session = browser.cookie("SESSION")

        val forged = browser.send("PUT", "/api/v1/members/me", """{"name":"공격"}""", csrf = false)
        assertError(forged, 403, "CSRF_INVALID")
        assertError(browser.send("POST", "/api/v1/auth/logout", csrf = false), 403, "CSRF_INVALID")
        assertThat(browser.myName()).isEqualTo("gildong")

        assertThat(browser.send("POST", "/api/v1/auth/logout").statusCode()).isEqualTo(204)
        // 쿠키를 지우지 않은 브라우저여도 서버의 세션이 없어야 한다.
        val replayed = HttpRequest.newBuilder(uri("/api/v1/members/me")).header("Cookie", "SESSION=$session").build()
        assertError(HttpClient.newHttpClient().send(replayed, BodyHandlers.ofString()), 401, "LOGIN_REQUIRED")
    }

    @Test
    fun `처음 로그인이 동시에 들어와도 회원은 하나만 생긴다`() {
        val id = "race-${UUID.randomUUID()}"
        val before = jdbc.queryForObject("SELECT count(*) FROM members", Long::class.java)!!

        val memberIds =
            Executors.newFixedThreadPool(8).use { pool ->
                pool
                    .invokeAll(
                        List(8) { Callable { logIn.execute(LogInRequest(LoginProvider.GITHUB, id, listOf("이름"))) } },
                    ).map { it.get() }
            }

        assertThat(memberIds.toSet()).hasSize(1)
        assertThat(jdbc.queryForObject("SELECT count(*) FROM members", Long::class.java)).isEqualTo(before + 1)
    }

    private fun memberIds(
        provider: LoginProvider,
        userId: String,
    ): List<UUID> =
        jdbc
            .queryForList(
                "SELECT member_id FROM member_identities WHERE provider = ? AND provider_user_id = ?",
                UUID::class.java,
                provider.name,
                userId,
            ).filterNotNull()

    private fun assertError(
        response: HttpResponse<String>,
        status: Int,
        code: String,
    ) {
        assertThat(response.statusCode()).isEqualTo(status)
        assertThat(json.readTree(response.body())["code"].asString()).isEqualTo(code)
    }

    private fun uri(path: String) = URI("http://localhost:$port$path")

    private fun HttpResponse<*>.location() = headers().firstValue("Location").orElse(null)

    /** 쿠키를 기억하고, FE처럼 XSRF-TOKEN 쿠키를 헤더로 돌려보낸다. */
    private inner class Browser {
        private val cookies = CookieManager()
        private val client = HttpClient.newBuilder().cookieHandler(cookies).build()

        fun cookie(name: String): String? =
            cookies.cookieStore.cookies
                .firstOrNull { it.name == name }
                ?.value

        fun send(
            method: String,
            path: String,
            body: String? = null,
            csrf: Boolean = true,
        ): HttpResponse<String> {
            if (csrf && method != "GET" && cookie("XSRF-TOKEN") == null) send("GET", "/actuator/health")
            val request = HttpRequest.newBuilder(uri(path)).header("Content-Type", "application/json")
            if (csrf) cookie("XSRF-TOKEN")?.let { request.header("X-XSRF-TOKEN", it) }
            request.method(method, body?.let(BodyPublishers::ofString) ?: BodyPublishers.noBody())
            return client.send(request.build(), BodyHandlers.ofString())
        }

        /** 로그인 서비스로 보내는 주소의 질의 값 */
        fun startLogin(provider: String): Map<String, String> {
            val location = send("GET", "/api/v1/auth/login/$provider").location()
            assertThat(location).startsWith("${server.url}/$provider/authorize?")
            return UriComponentsBuilder
                .fromUriString(location)
                .build()
                .queryParams
                .toSingleValueMap()
                .mapValues { URLDecoder.decode(it.value, Charsets.UTF_8) }
        }

        fun finishLogin(
            provider: String,
            state: String?,
        ) = send(
            "GET",
            UriComponentsBuilder
                .fromPath("/api/v1/auth/callback/$provider")
                .queryParam("code", "code")
                .queryParam("state", "{state}")
                .encode()
                .buildAndExpand(state)
                .toUriString(),
        )

        fun logIn(provider: String) = finishLogin(provider, startLogin(provider)["state"])

        fun myName(): String = json.readTree(send("GET", "/api/v1/members/me").body())["name"].asString()
    }

    companion object {
        private const val WEB = "http://web.test"
        private val server = FakeLoginServer()

        @JvmStatic
        @DynamicPropertySource
        fun useFakeLoginServer(registry: DynamicPropertyRegistry) {
            val providers = "spring.security.oauth2.client.provider"
            for ((provider, path) in mapOf("github-public" to "github", "google" to "google")) {
                registry.add("$providers.$provider.authorization-uri") { "${server.url}/$path/authorize" }
                registry.add("$providers.$provider.token-uri") { "${server.url}/$path/token" }
            }
            registry.add("$providers.github-public.user-info-uri") { "${server.url}/github/user" }
            registry.add("$providers.google.jwk-set-uri") { "${server.url}/google/keys" }
        }
    }
}
