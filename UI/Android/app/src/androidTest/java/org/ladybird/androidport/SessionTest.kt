package org.ladybird.androidport

import android.os.Bundle
import android.webkit.CookieManager
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.webkit.WebViewCompat
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SessionTest {
    @Test fun independentCookiesAndRestore() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val browser = Browser(activity, null)
                val origin = "https://session.example/"
                val normal = CookieManager.getInstance()
                normal.setCookie(origin, "mode=normal")
                assertTrue("MULTI_PROFILE required", PrivateSession.supported)
                browser.add(privateTab = true)
                val first = browser.tab.renderer()
                val profile = WebViewCompat.getProfile(first)
                assertNull(profile.cookieManager.getCookie(origin))
                profile.cookieManager.setCookie(origin, "mode=private")
                browser.add()
                val second = WebViewCompat.getProfile(browser.tab.renderer())
                assertEquals("mode=private", second.cookieManager.getCookie(origin))
                browser.tab.url = origin
                val state = Bundle()
                browser.save(state)
                assertEquals(listOf(""), state.getStringArrayList("tabs"))
                browser.close(2)
                browser.close(1)
                assertEquals("mode=normal", normal.getCookie(origin))
                browser.add(privateTab = true)
                val next = WebViewCompat.getProfile(browser.tab.renderer())
                assertNotEquals(profile.name, next.name)
                assertNull(next.cookieManager.getCookie(origin))
                browser.endPrivateSession()
                normal.setCookie(origin, "mode=; Max-Age=0")
            }
        }
    }
}
