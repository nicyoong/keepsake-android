package com.keepsake.core.network

import android.content.Context
import android.content.SharedPreferences

/** Private app storage for one encrypted token record. No token text is stored here. */
class SharedPreferencesTokenStorage(context: Context) : TokenStorage {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("keepsake_auth", Context.MODE_PRIVATE)

    override fun read(): String? = prefs.getString(KEY, null)

    override fun write(value: String) {
        prefs.edit().putString(KEY, value).commit()
    }

    override fun clear() {
        prefs.edit().remove(KEY).commit()
    }
    companion object {
        private const val KEY = "encrypted_tokens_v1"
    }
}
