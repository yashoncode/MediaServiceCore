package com.liskovsoft.youtubeapi.next.v2

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AccountFirstTest {
    @Test
    fun aRefusedAccountIsAnsweredAsNobodyUntilItWorksAgain() {
        // works: nobody is never asked
        val fine = AccountFirst.get({ "mine" }, { error("not needed") })
        assertEquals("mine", fine.value)
        assertTrue(fine.asAccount)

        // both down is the connection: the error comes out, and the account is still waited for next time
        assertThrows(IllegalStateException::class.java) {
            AccountFirst.get<String>({ error("offline") }, { error("offline") })
        }
        assertTrue(AccountFirst.get({ Thread.sleep(200); "mine" }, { error("not needed") }).asAccount)

        // a 403 (no answer), then a stall
        val refused = AccountFirst.get({ null }, { "nobody's" })
        assertEquals("nobody's", refused.value)
        assertFalse(refused.asAccount)

        val started = System.nanoTime()
        assertFalse(AccountFirst.get({ Thread.sleep(8_000); "mine" }, { "nobody's" }, 5_000, 50).asAccount)
        assertTrue("a refused account isn't waited for again", System.nanoTime() - started < 4_000_000_000)

        // it answers again
        assertTrue(AccountFirst.get({ "mine" }, { "nobody's" }).asAccount)
    }
}
