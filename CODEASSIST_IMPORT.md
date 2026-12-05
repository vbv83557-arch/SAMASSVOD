# Open SAMAVOD in CodeAssist (Android)

1. Extract the ZIP to a project folder, for example `Internal storage/CodeAssistProjects/SAMAVOD`.
2. In CodeAssist choose **Open project** (or Import Android project) and select the **root** `SAMAVOD` folder. The root folder is the one containing `settings.gradle.kts`, `build.gradle.kts`, and `app/`.
3. Allow Gradle sync/downloads. Internet is required the first time to fetch the Android Gradle Plugin and Kotlin plugin.
4. Use JDK 17 or later. Project is configured for Gradle 8.9, Android Gradle Plugin 8.7.3, Kotlin Android plugin 2.0.21, compile/target SDK 35 and Build Tools 35.x.
5. Install Android SDK Platform 35 and Android SDK Build-Tools 35.0.0 (or a compatible 35.x build-tools package) from the IDE's SDK manager if prompted.
6. Run Gradle task `:app:assembleDebug` or use Build APK.
7. Expected output after a successful build: `app/build/outputs/apk/debug/app-debug.apk`.

## Notes

- This archive includes `gradle/wrapper/gradle-wrapper.properties`, but does not include `gradlew`, `gradlew.bat`, or the wrapper JAR. Use CodeAssist's project Gradle integration; if it requires wrapper scripts, generate them from Gradle 8.9 within the IDE/Termux rather than using a fabricated wrapper binary.
- This package has not been built inside this delivery environment. The import instructions are not a claim of successful CodeAssist sync/build. Please report the first Gradle sync/build error verbatim if CodeAssist rejects a plugin or SDK.
- OpenList remote behavior requires your server to be reachable and credentials configured.
