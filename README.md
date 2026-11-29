# Coal Mill Abnormality Log — Android Project v1

Native Android source project (Kotlin + Jetpack Compose + Room local database).

## Included
- Mill A–H selector as 2 rows × 4 tiles
- New abnormality entry: area, short title, observation, action
- Camera photo capture, timed video capture (5 sec / 10 sec / 1 min), custom duration, gallery attachment
- Automatic timestamp and shift label
- Offline local Room storage
- Records and Pending screens; mark records resolved

## Build
1. Extract this ZIP.
2. Open the `CoalMill_Abnormality_Android` folder in Android Studio.
3. Allow Gradle sync and download dependencies.
4. Build > Build APK(s). Minimum Android 8.0 (API 26).

## Notes
- Video is recorded using the device camera app via Android's video capture intent. Duration limit is passed to the camera app; some camera apps may handle custom limits differently.
- Media URI is stored in the entry. Android camera/gallery behavior can vary by device.
- This is source v1. Build has not been executed in this environment because Android SDK/Gradle toolchain is not provisioned here.

## Reports & Statistics (separate section)
- Daily summary: today's occurrence count and distinct mill/problem combinations.
- Recurrence analysis: groups repeated problems by mill, area, and abnormality title over the last 30 days.
- Today's incidents list, separately from the recording workflow.

## Build plugin adjustment
- Switched Room annotation processing from KAPT to KSP to avoid the Kotlin KAPT plugin resolution failure reported during the first Android build.
