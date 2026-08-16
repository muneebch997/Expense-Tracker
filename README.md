<div align="center">
<img width="1200" height="475" alt="GHBanner" src="https://ai.google.dev/static/site-assets/images/share-ais-513315318.png" />
</div>

# Run and deploy your AI Studio app

This contains everything you need to run your app locally.

View your app in AI Studio: https://ai.studio/apps/8525adf0-eac7-4a59-a53c-4d8aaa6ca753

## Run Locally

**Prerequisites:**  [Android Studio](https://developer.android.com/studio)


1. Install Android Studio with Android SDK Platform 36 and set `ANDROID_HOME`, or create an untracked `local.properties` containing `sdk.dir=C:\\path\\to\\Android\\Sdk`.
2. Run `./gradlew :app:assembleDebug` and `./gradlew :app:testDebugUnitTest` (Windows: `gradlew.bat`).
3. Install the generated debug APK on an API 24+ emulator or phone.

## Release builds

Release signing credentials are never committed. Set `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, and `RELEASE_KEY_PASSWORD` as Gradle properties or environment variables, then run `./gradlew :app:assembleRelease`. The build fails with a clear message if any are missing.
