package io.github.roggzuay.ondalune.ytm

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The sign-in notice has a job: say that this is not YouTube's own interface, that it runs on the
 * person's own account, and that using it breaks YouTube's terms and can cost them that account.
 * It is easy to soften that wording by accident, so the three parts are checked here.
 */
class SignInNoticeTest {
    private val notice = SIGN_IN_NOTICE.lowercase()

    @Test
    fun `it says the interface is unofficial`() {
        assertTrue(notice, "unofficial" in notice)
    }

    @Test
    fun `it says this goes against YouTube's terms`() {
        assertTrue(notice, "terms of service" in notice)
    }

    @Test
    fun `it says the account itself is at risk`() {
        assertTrue(notice, "close your account" in notice || "account" in notice && "risk" in notice)
    }

    @Test
    fun `it still says the password is never saved`() {
        assertTrue(notice, "does not save your google password" in notice)
    }
}
