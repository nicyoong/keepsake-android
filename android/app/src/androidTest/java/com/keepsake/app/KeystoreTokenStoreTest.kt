package com.keepsake.app

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.keepsake.core.network.EncryptedTokenStore
import com.keepsake.core.network.KeystoreSecretCipher
import com.keepsake.core.network.SharedPreferencesTokenStorage
import java.security.KeyStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KeystoreTokenStoreTest {

    @Test
    fun tokensAreEncryptedWithANonExportableKeystoreKey() {
        val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
        val storage = SharedPreferencesTokenStorage(context)
        storage.clear()
        val cipher = KeystoreSecretCipher(ALIAS)
        val store = EncryptedTokenStore(storage, cipher)
        store.update("access-secret-emulator", "refresh-secret-emulator")

        val raw = storage.read()
        assertTrue(raw != null && !raw.contains("access-secret") && !raw.contains("refresh-secret"))
        val reloaded = EncryptedTokenStore(storage, KeystoreSecretCipher(ALIAS))
        assertEquals("access-secret-emulator", reloaded.accessToken())
        assertEquals("refresh-secret-emulator", reloaded.refreshToken())

        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        assertTrue(keyStore.containsAlias(ALIAS))
        assertNull(keyStore.getKey(ALIAS, null).encoded)

        storage.write("bm90LWEtdG9rZW4=")
        assertNull(EncryptedTokenStore(storage, cipher).accessToken())
        assertNull(storage.read())
        storage.clear()
        keyStore.deleteEntry(ALIAS)
    }

    @Test
    fun appDisallowsBackup() {
        val info = InstrumentationRegistry.getInstrumentation().targetContext.applicationInfo
        assertEquals(0, info.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }

    companion object {
        private const val ALIAS = "com.keepsake.app.test.tokens"
    }
}
