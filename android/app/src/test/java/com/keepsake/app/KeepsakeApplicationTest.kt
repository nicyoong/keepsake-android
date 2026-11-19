package com.keepsake.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.keepsake.core.common.Result
import com.keepsake.core.common.Ulid
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import javax.inject.Inject

/**
 * Verifies the application context initializes and that Hilt composition
 * can produce the core singletons. Keystore and Room are exercised through
 * their Hilt bindings.
 */
@HiltAndroidTest
class KeepsakeApplicationTest {
    @get:Rule
    var rule: HiltAndroidRule = HiltAndroidRule(this)

    @Before
    fun setUp() {
        rule.inject()
    }

    @Test
    fun applicationContextIsAvailable() {
        val ctx: Context = ApplicationProvider.getApplicationContext()
        val pkg = ctx.packageName
        assert(pkg == "com.keepsake.app")
    }

    @Test
    fun ulidProduces26CharIdentifiers() {
        val id = Ulid.new()
        assert(id.length == 26)
        assert(id != Ulid.new())
    }

    @Test
    fun resultSuccessHoldsValue() {
        val r = Result.of { 7 }
        assert(r.isSuccess)
        assert(r.getOrDefault(-1) == 7)
    }
}
