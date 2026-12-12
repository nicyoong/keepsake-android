package com.keepsake.core.network

/**
 * Holds the tokens for the optional server. This milestone keeps them in memory only:
 * nothing is written to disk and no sync runs automatically. A later milestone replaces
 * this implementation with an encrypted store.
 */
interface TokenStore {
    fun accessToken(): String?

    fun refreshToken(): String?

    fun update(accessToken: String, refreshToken: String)

    fun clear()
}

class InMemoryTokenStore : TokenStore {
    @Volatile
    private var access: String? = null

    @Volatile
    private var refresh: String? = null

    override fun accessToken(): String? = access

    override fun refreshToken(): String? = refresh

    override fun update(accessToken: String, refreshToken: String) {
        access = accessToken
        refresh = refreshToken
    }

    override fun clear() {
        access = null
        refresh = null
    }
}
