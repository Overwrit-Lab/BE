package com.overwrit.member.interfaces.controller

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.crypto.RSASSASigner
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.RSAKey
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.time.Instant
import java.util.Date

/** GitHub와 Google 대신 응답한다. 누가 로그인할지는 테스트가 정한다. */
class FakeLoginServer {
    private val key: RSAKey = RSAKeyGenerator(2048).keyID("fake").generate()
    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)

    val url get() = "http://127.0.0.1:${server.address.port}"

    var gitHubUser = "{}"
    var googleIdToken = ""

    /** 마지막 토큰 요청의 본문 */
    var tokenRequest = ""
        private set

    init {
        respond("/github/token") { """{"access_token":"$ACCESS_TOKEN","token_type":"bearer","scope":""}""" }
        respond("/github/user") { gitHubUser }
        respond("/google/token") {
            """{"access_token":"$ACCESS_TOKEN","token_type":"Bearer","expires_in":3600,"id_token":"$googleIdToken"}"""
        }
        respond("/google/keys") { JWKSet(key.toPublicJWK()).toString() }
        server.start()
    }

    fun googleUser(
        sub: String,
        name: String?,
        nonce: String,
    ) {
        val now = Instant.now()
        val claims =
            JWTClaimsSet
                .Builder()
                .issuer("https://accounts.google.com")
                .audience("test")
                .subject(sub)
                .claim("name", name)
                .claim("nonce", nonce)
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(60)))
                .build()
        val token = SignedJWT(JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.keyID).build(), claims)
        googleIdToken = token.apply { sign(RSASSASigner(key)) }.serialize()
    }

    private fun respond(
        path: String,
        body: () -> String,
    ) {
        server.createContext(path) { exchange ->
            val received = exchange.requestBody.readAllBytes().decodeToString()
            if (path.endsWith("/token")) tokenRequest = received
            val bytes = body().toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }
    }

    companion object {
        const val ACCESS_TOKEN = "fake-access-token"
    }
}
