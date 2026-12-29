package com.wanderwildwood.jimeikin

import kotlinx.coroutines.CancellationException

/**
 * Asks for an address with a token and, when the address does not play, again with another
 * token, [tries] times in all. An asking that fails gets one other token, for a stale one, and
 * no more: YouTube doubting the phone is not mended by asking on. [token] is given the one that
 * was no good.
 */
internal suspend fun askWithTokens(
    tries: Int = 3,
    token: (String?) -> String?,
    ask: (String) -> String,
    plays: (String) -> Boolean,
): String {
    var bad: String? = null
    var failed = false
    var why: Exception = IllegalStateException("Could not obtain a visitorData token")
    repeat(tries) {
        val now = token(bad) ?: throw why
        try {
            val url = ask(now)
            if (plays(url)) return url
            why = IllegalStateException("The address was refused")
        } catch (e: CancellationException) {
            throw e
        } catch (e: NoAacStream) {
            throw e
        } catch (e: java.io.IOException) {
            throw e // No connection: another token would not mend that.
        } catch (e: Exception) {
            why = e
            if (failed) throw e
            failed = true
        }
        bad = now
    }
    throw why
}
