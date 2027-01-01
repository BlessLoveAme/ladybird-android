# Mira for Android

An experimental browser for Android 11 and newer. This is the first usable Android preview in the Ladybird port project. The APK renders pages with **Android System WebView**. The native Ladybird renderer is still under development.

**[Download the signed preview APK](https://github.com/BlessLoveAme/ladybird-android/releases/download/v0.1.0-preview/Mira-Android-0.1.0-preview.apk)** · [Releases](https://github.com/BlessLoveAme/ladybird-android/releases) · [Android tests](https://github.com/BlessLoveAme/ladybird-android/actions/workflows/android.yml)

## Browsing

Enter an HTTPS address or search with DuckDuckGo. The bottom bar contains back, forward, home, bookmark, and tab controls. Mira supports up to 12 open tabs. Bookmarks stay on the device. The interface is in Russian and follows the system color scheme.

The preview blocks cleartext connections, mixed content, third-party cookies and access to local files from web pages. Sites that depend on third-party cookies may behave differently. Keep your Android System WebView provider up to date. There is no private browsing, download manager, file picker, or account sync in this version.

## Foldable screens

| Window or posture | Layout |
| --- | --- |
| Cover screen and narrow windows | One page with a tab switcher |
| Wide unfolded display | Page with a persistent tab and bookmark sidebar |
| Vertical separating hinge | Library on the left and page on the right, with space around the hinge |
| Horizontal separating hinge | Page above the fold and navigation controls below |
| Very small secondary pane | Larger side only |

Jetpack WindowManager reports the hinge bounds. If no separating feature is reported, the layout follows the available window size. Resizing retains the running WebView. After activity recreation, Mira can restore tab URLs and the selected tab. Unsaved forms and history may be lost if Android kills the process.

## Build

Use JDK 17, Android SDK platform 35 and build tools 35.0.0. The repository includes the Gradle wrapper.

```sh
cd UI/Android
./gradlew testDebugUnitTest assembleDebug assembleRelease
```

Debug APKs are under app/build/outputs/apk/debug. The release build is unsigned until you sign it with your own key. The published preview uses the package name `org.ladybird.androidport`. Android requires the same signing key to upgrade an existing installation, including previous development builds.

## Native port

The [original port notes](NATIVE-PORT.md), C++ sources, patches and experimental JNI frontend are preserved. The native prototypes live in app/src/nativePrototype and app/src/nativePrototypeTest, outside the preview build. Linking LibWeb and LibJS, implementing page loading and painting, and integrating renderer isolation are outstanding work. This is an independent project, unaffiliated with the Ladybird Browser Initiative.
