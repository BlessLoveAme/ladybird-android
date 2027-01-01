# Android application

[Project overview and installation](../../README.md) · [Native port history](NATIVE-PORT.md)

Run `./gradlew testDebugUnitTest assembleDebug assembleRelease` with JDK 17 and Android SDK 35. The application sources are under app/src/main/java/org/ladybird/androidport. Browser.kt owns tab state and WebView lifetime. Layout.kt calculates the panes around the hinge. MainActivity.kt observes Jetpack WindowManager and renders the controls. The optional native experiment is excluded from this build.

The [CI workflow](../../.github/workflows/android.yml) starts an isolated API 35 emulator. Its smoke script resizes that emulator and records screenshots. Unit tests exercise the layout calculations for book and tabletop modes.
