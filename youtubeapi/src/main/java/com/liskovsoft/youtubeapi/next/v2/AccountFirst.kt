package com.liskovsoft.youtubeapi.next.v2

import java.util.concurrent.ExecutionException
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * MEETUBE: YouTube refuses some accounts' TV /next for hours, with a 403 "Sorry..." page after 5 to 8 seconds
 * or no answer at all, while the same request without the account answers in one (measured 2026-12-30: 0 of
 * 11 against 12 of 12, on one phone). So the account asks first, and a refused or slow one is answered as nobody.
 */
internal object AccountFirst {
    /** @property asAccount false when it's nobody's: the likes and subscriptions in it aren't the user's */
    class Answer<T>(val value: T?, val asAccount: Boolean)

    /** The last account request got nothing: the next one doesn't wait for it first. */
    @Volatile
    private var mRefused = false

    fun <T> get(account: () -> T?, nobody: () -> T?, waitMs: Long = 2_500, graceMs: Long = 500): Answer<T> {
        val asked = FutureTask(account)
        Thread(asked, "account-first").start()

        try {
            if (!mRefused) {
                asked.answer(waitMs)?.let { return Answer(it, true) }
            }

            val other = runCatching(nobody)

            asked.answer(graceMs)?.let {
                mRefused = false
                return Answer(it, true)
            }

            // Both without an answer is the connection, not the account
            mRefused = other.getOrNull() != null
            android.util.Log.d("NetPath", "account-first answered as nobody=$mRefused")
            return Answer(other.getOrThrow(), false)
        } catch (e: InterruptedException) {
            throw IllegalStateException(e) // the page is gone; as RetrofitHelper reports it
        } finally {
            asked.cancel(true)
        }
    }

    private fun <T> FutureTask<T?>.answer(waitMs: Long): T? =
        try {
            get(waitMs, TimeUnit.MILLISECONDS)
        } catch (e: TimeoutException) {
            null
        } catch (e: ExecutionException) {
            null
        }
}
