# Coal Mill Abnormality Log — Android starter project

Native Android project: Kotlin + Jetpack Compose + Room, designed for offline recording.

## App scope
- Mill selector A–H (2 rows × 4 tiles)
- Fast abnormality capture: area/component, short title, observation, optional action
- Photo capture, video capture (5 sec / 10 sec / 1 minute / custom), gallery attachment
- Automatic timestamp and shift label
- Offline records and status tracking (Open / Resolved)
- Separate Reports & Statistics section: daily count and 30-day repeated-problem groups

## Android build
1. Open the `CoalMill_Abnormality_Android` project root in Android Studio or a compatible Android IDE.
2. Sync Gradle; use JDK 17.
3. Build APK from the Build menu.

## GitHub upload
Upload the contents of this folder to the repository root (do not upload the enclosing ZIP). For existing files, choose replace/overwrite when prompted. The empty `.github/workflows/main.yml` from the earlier upload is intentionally omitted.

## Notes
- Photo/video capture is delegated to the device camera app through Android capture intents; camera app behavior and video duration enforcement can vary.
- This project uses KSP, not KAPT, for Room code generation.
- Build has not been verified here because an Android SDK/Gradle build environment is not available in this session.
