package com.example.bilitext

import org.junit.Assert.*
import org.junit.Test

class LoginPolicyTest {
    private val cookie = "SESSDATA=session-a; bili_jct=csrf-a; DedeUserID=123"

    @Test fun officialRedirectAndCaptchaCanFinishWithoutOpeningTheNativeApp() {
        assertTrue(LoginPolicy.allowNavigation(LoginPolicy.LOGIN_URL, true))
        assertTrue(LoginPolicy.allowNavigation("https://passport.bilibili.com/login", true))
        assertTrue(LoginPolicy.allowNavigation("https://www.bilibili.com/", true))
        assertTrue(LoginPolicy.allowNavigation("https://api.geetest.com/verify", true))
        assertTrue(LoginPolicy.allowNavigation("https://captcha.example.net/widget", false))
        listOf("bilibili://login", "intent://login", "http://passport.bilibili.com/login", "https://bilibili.com.evil.test/",
            "https://example.com/", "https://user@passport.bilibili.com/", "https://passport.bilibili.com:444/").forEach {
            assertFalse(it, LoginPolicy.allowNavigation(it, true))
        }
    }

    @Test fun cookiesAreMergedWithoutTakingAPartialOrDeletedSessionAsLoggedIn() {
        assertFalse(LoginPolicy.hasSession("SESSDATA=; bili_jct=x"))
        assertFalse(LoginPolicy.hasSession("SESSDATA=deleted"))
        assertFalse(LoginPolicy.hasSession("notSESSDATA=value"))
        assertEquals("", LoginPolicy.mergeCookies(listOf("bili_jct=x", "DedeUserID=1")))
        val merged = LoginPolicy.cookiePairs(LoginPolicy.mergeCookies(listOf(cookie, "SESSDATA=old; DedeUserID=999; browser=ok")))
        assertEquals("session-a", merged["SESSDATA"])
        assertEquals("123", merged["DedeUserID"])
        assertEquals("csrf-a", merged["bili_jct"])
        assertEquals("ok", merged["browser"])
        assertFalse(LoginPolicy.hasSession("SESSDATA=x\r\nInjected: value"))
    }

    @Test fun duplicatePageCallbacksCannotValidateOrCompleteMoreThanOnce() {
        val gate = LoginAttemptGate()
        assertTrue(gate.begin(cookie, 0))
        assertFalse(gate.begin(cookie, 0, true))
        assertTrue(gate.finish(cookie, LoginValidation.VALID, 1))
        assertFalse(gate.finish(cookie, LoginValidation.VALID, 2))
        assertFalse(gate.begin(cookie, 3, true))
    }

    @Test fun oldCookiesAreNotAcceptedWithoutServerValidation() {
        val gate = LoginAttemptGate()
        assertTrue(gate.begin(cookie, 0))
        assertFalse(gate.finish(cookie, LoginValidation.LOGGED_OUT, 100))
        assertFalse(gate.completed)
        assertFalse(gate.begin(cookie, 1000))
        assertTrue(gate.begin("SESSDATA=new-session", 1001))
        assertFalse(gate.finish(cookie, LoginValidation.VALID, 1002))
        assertTrue(gate.finish("SESSDATA=new-session", LoginValidation.VALID, 1003))
    }

    @Test fun networkRetriesAreLimitedAndManualCheckCanRetry() {
        val gate = LoginAttemptGate()
        repeat(3) { attempt ->
            val now = attempt * 10_000L
            assertTrue(gate.begin(cookie, now))
            assertFalse(gate.finish(cookie, LoginValidation.UNAVAILABLE, now + 1))
            assertFalse(gate.begin(cookie, now + 100))
        }
        assertFalse(gate.begin(cookie, 99_000))
        assertTrue(gate.begin(cookie, 99_001, true))
        assertTrue(gate.finish(cookie, LoginValidation.VALID, 99_002))
    }

    @Test fun trackingCookiesAndHeaderOrderDoNotTriggerRepeatedLoginChecks() {
        val gate = LoginAttemptGate()
        assertTrue(gate.begin("$cookie; buvid3=old", 0))
        assertFalse(gate.finish(cookie, LoginValidation.UNAVAILABLE, 1))
        assertFalse(gate.begin("buvid3=new; DedeUserID=123; bili_jct=csrf-a; SESSDATA=session-a", 100))
        assertEquals(LoginPolicy.sessionKey(cookie), LoginPolicy.sessionKey("$cookie; browser_nonce=changed"))
        assertNotEquals(LoginPolicy.sessionKey(cookie), LoginPolicy.sessionKey("SESSDATA=another-user"))
    }

    @Test fun fastRedirectLoopStopsUntilUserReopensThePage() {
        val guard = LoginRedirectGuard()
        repeat(5) { assertTrue(guard.visit("https://passport.bilibili.com/login?return=$it", it * 100L)) }
        assertFalse(guard.visit("https://passport.bilibili.com/login", 600))
        assertFalse(guard.visit("https://www.bilibili.com/", 30_000))
        assertTrue(LoginRedirectGuard().visit("https://passport.bilibili.com/login", 30_000))
    }

    @Test fun normalLoginAcrossPagesIsNotTreatedAsARedirectLoop() {
        val guard = LoginRedirectGuard()
        repeat(20) { assertTrue(guard.visit("https://passport.bilibili.com/login", it * 25_000L)) }
        val burst = LoginRedirectGuard()
        repeat(12) { assertTrue(burst.visit("https://passport.bilibili.com/step$it", it * 100L)) }
        assertFalse(burst.visit("https://passport.bilibili.com/step12", 1300))
    }
}
