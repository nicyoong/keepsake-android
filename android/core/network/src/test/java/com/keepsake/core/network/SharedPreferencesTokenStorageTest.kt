package com.keepsake.core.network

import android.content.Context
import android.content.SharedPreferences
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SharedPreferencesTokenStorageTest {
    private val prefs = mockk<SharedPreferences>()
    private val editor = mockk<SharedPreferences.Editor>(relaxed = true)
    private val context = mockk<Context>()

    @Test
    fun readsWritesAndClearsOnlyTheEncryptedRecordKey() {
        every { context.getSharedPreferences("keepsake_auth", Context.MODE_PRIVATE) } returns prefs
        every { prefs.getString("encrypted_tokens_v1", null) } returns "cipher-text"
        every { prefs.edit() } returns editor
        every { editor.putString(any(), any()) } returns editor
        every { editor.remove(any()) } returns editor
        val storage = SharedPreferencesTokenStorage(context)
        assertEquals("cipher-text", storage.read())
        storage.write("next-cipher-text")
        verify { editor.putString("encrypted_tokens_v1", "next-cipher-text") }
        verify { editor.commit() }
        storage.clear()
        verify { editor.remove("encrypted_tokens_v1") }
    }
}
