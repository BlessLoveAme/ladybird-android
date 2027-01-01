package org.ladybird.androidport

import android.annotation.SuppressLint
import android.webkit.WebView
import androidx.webkit.ProfileStore
import androidx.webkit.WebStorageCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import java.util.UUID

// One shared WebView profile per private tab group. Never bind a private tab to the default profile.
@SuppressLint("RequiresFeature")
internal object PrivateSession {
    private const val PREFIX = "mira-private-"
    val supported by lazy { WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE) }

    // A loaded profile cannot be removed from ProfileStore in the same process.
    // Clean abandoned profiles once, before any new private WebView is created.
    private val store by lazy {
        ProfileStore.getInstance().also { profiles ->
            profiles.allProfileNames.filter { it.startsWith(PREFIX) }.forEach {
                runCatching { profiles.deleteProfile(it) }
            }
        }
    }

    fun startup() {
        if (supported) store
    }

    fun newName(): String {
        check(supported)
        return PREFIX + UUID.randomUUID()
    }

    fun attach(web: WebView, name: String) {
        check(supported && name.startsWith(PREFIX))
        WebViewCompat.setProfile(web, name)
        check(WebViewCompat.getProfile(web).name == name)
    }

    fun clear(name: String) {
        check(name.startsWith(PREFIX))
        val profile = store.getProfile(name) ?: return
        profile.cookieManager.removeAllCookies { profile.cookieManager.flush() }
        profile.geolocationPermissions.clearAll()
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DELETE_BROWSING_DATA)) {
            WebStorageCompat.deleteBrowsingData(profile.webStorage) {}
        } else {
            profile.webStorage.deleteAllData()
        }
    }
}
