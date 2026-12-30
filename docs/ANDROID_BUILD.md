# Android Build Guide (Digital Chat)

## Prerequisites
- Android Studio or Android CodeAssist supporting Kotlin + Jetpack Compose + AGP from `gradle/libs.versions.toml`.
- JDK 17+.
- Firebase configuration files (`app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml`) matching `applicationId = "com.aistudio.zolarachat.vkpzrt"`.

## Build Commands

```bash
# Compile debug APK
./gradlew :app:assembleDebug

# Run local JVM tests (if configured)
./gradlew :app:testDebugUnitTest
```

## Notes for Android CodeAssist & Local Builds
- Do **not** commit `local.properties` or keystore secrets to Git.
- Changing `applicationId` requires registering the new package name and SHA-1/SHA-256 fingerprints in your Firebase project and downloading a fresh `google-services.json`.
- Camera (`CAMERA`), microphone (`RECORD_AUDIO`), and notification (`POST_NOTIFICATIONS`) permissions are requested at runtime when scanning QR codes, initiating/answering calls, or enabling notification alerts.
