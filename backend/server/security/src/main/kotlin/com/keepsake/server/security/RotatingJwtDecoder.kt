package com.keepsake.server.security

import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtException

/** Tries each key decoder in order so tokens signed by a previous key still validate. */
class RotatingJwtDecoder(private val decoders: List<JwtDecoder>) : JwtDecoder {
    init {
        require(decoders.isNotEmpty()) { "At least one JWT key is required" }
    }

    override fun decode(token: String): Jwt {
        var failure: JwtException? = null
        for (decoder in decoders) {
            try {
                return decoder.decode(token)
            } catch (error: JwtException) {
                failure = error
            }
        }
        throw failure ?: JwtException("No JWT key can decode this token")
    }
}
