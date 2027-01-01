# Mira for Android

An experimental browser for Android 11 and newer. The APK renders pages with **Android System WebView**. The native Ladybird renderer is still under development.

**[Download the signed preview APK](https://github.com/BlessLoveAme/ladybird-android/releases/download/v0.2.0-preview/Mira-Android-0.2.0-preview.apk)** · [Releases](https://github.com/BlessLoveAme/ladybird-android/releases) · [Android tests](https://github.com/BlessLoveAme/ladybird-android/actions/workflows/android.yml)

<p>
  <img src="docs/cover.png" width="26%" alt="Mira new tab on a narrow cover display">
  <img src="docs/settings.png" width="26%" alt="Settings with the incognito button, accent palette and picture controls">
  <img src="docs/unfolded.png" width="45%" alt="Page and tab list on an unfolded display">
</p>

## Browsing

Enter an HTTPS address or search with DuckDuckGo, Google or Yandex. The bottom bar contains back, forward, home, bookmark, and tab controls. Mira supports up to 12 open tabs. Bookmarks stay on the device. The interface is in Russian.

The preview blocks cleartext connections, mixed content, third-party cookies and access to local files from web pages. Sites that depend on third-party cookies may behave differently. Keep your Android System WebView provider up to date. This preview does not support downloads, file uploads from websites or account sync.

## Settings and appearance

Tap the gear **Настройки** to choose a system, light or dark theme, a preset or six-digit RGB accent, a background and a new tab icon. Use the Android picker to import a picture. Mira keeps a resized copy in app storage. Resetting the appearance removes both imported pictures. You can also hide the clock or date, change the search provider and turn JavaScript off.

## Incognito tabs

Choose **Вкладка инкогнито** in Settings or open a private tab from the tab list. The lock identifies private tabs. They share one isolated WebView profile until the last private tab is closed. Use **Закрыть все инкогнито** to end the session. Mira omits private URLs from saved tabs and disables bookmarking in private tabs.

Incognito requires a WebView provider with multiple profile support. On unsupported devices the action is disabled. Update Android System WebView and restart the app. This feature does not hide network activity from sites or your provider. WebView can write profile data to disk. Mira requests cleanup at session end and removes retired profiles on the next process start. A crash can leave data on disk until that restart.

## Foldable screens

| Window or posture | Layout |
| --- | --- |
| Cover screen and narrow windows | One page with a tab switcher |
| Wide unfolded display | Page with a persistent tab and bookmark sidebar |
| Vertical separating hinge | Library on the left and page on the right, with space around the hinge |
| Horizontal separating hinge | Page above the fold and navigation controls below |
| Very small secondary pane | Larger side only |

Jetpack WindowManager reports the hinge bounds. If no separating feature is reported, the layout follows the available window size. Resizing retains the running WebView. After activity recreation, Mira can restore regular tab URLs and the selected tab. Unsaved forms and history may be lost if Android kills the process.

The screenshots above come from the [signed APK test on an Android 15 emulator](https://github.com/BlessLoveAme/ladybird-android/actions/runs/53184001215). It opened Settings, loaded a web page and switched between narrow and wide windows in the same process. [Separate tests](https://github.com/BlessLoveAme/ladybird-android/actions/runs/53176748398) exercise hinge layout decisions, cookie isolation and session restoration. Physical foldable devices still need testing.

## Build

Use JDK 17, Android SDK platform 35 and build tools 35.0.0. The repository includes the Gradle wrapper.

```sh
cd UI/Android
./gradlew testDebugUnitTest assembleDebug assembleRelease
```

Debug APKs are under app/build/outputs/apk/debug. The release build is unsigned until you sign it with your own key. The published preview uses the package name `org.ladybird.androidport`. Android requires the same signing key to upgrade an existing installation, including previous development builds.

## Native port

The [original port notes](NATIVE-PORT.md), C++ sources, patches and experimental JNI frontend are preserved. The native prototypes live in app/src/nativePrototype and app/src/nativePrototypeTest, outside the preview build. Linking LibWeb and LibJS, implementing page loading and painting, and integrating renderer isolation are outstanding work. This is an independent project, unaffiliated with the Ladybird Browser Initiative.
