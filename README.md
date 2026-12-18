# WIFI CHAT (Hotspot) Android Project

This is a starter Android project for text chat between two phones on the same Wi-Fi hotspot.
It does not need mobile data or internet after both phones are connected to the same hotspot.

## How to use
1. Install the APK on both Android phones.
2. On phone A, turn on Personal Hotspot in Android Settings.
3. Connect phone B to phone A's hotspot.
4. Open WIFI CHAT on phone A and tap HOST.
5. On phone B, enter the hotspot host IP (commonly `192.168.43.1`) and tap CONNECT.
6. If that IP does not work, check the hotspot gateway IP in phone settings and enter that IP.
7. Once connected, type a message and press Send.

## Build on a phone
Open this folder in AndroidIDE (or another Android Gradle IDE), install the required JDK/Android SDK, sync Gradle, then build the debug APK.
Expected output: `app/build/outputs/apk/debug/app-debug.apk`

## Important
- This starter version supports text messages only.
- It does not automatically discover the host IP; enter it manually.
- Some Android phones use a different hotspot gateway IP. `192.168.43.1` is only a common default.
- The project source has not been compiled or tested on physical devices. AndroidIDE compatibility with this Gradle/Kotlin version may vary.
- Keep the app open on both phones while chatting.

## Build APK using GitHub Actions (phone-only cloud build)

1. Create a GitHub account and a new repository.
2. Extract this ZIP on your phone.
3. Upload the contents of this project folder to the repository root (including the hidden `.github` folder and its `workflows/android.yml` file).
4. Open the repository's **Actions** tab. If asked, enable GitHub Actions.
5. Open the workflow named **Build WIFI CHAT APK** and tap **Run workflow** (or push/upload files to `main` to trigger it).
6. When the run completes successfully, open the run, scroll to **Artifacts**, and download `WIFI-CHAT-debug-apk`.
7. Extract the downloaded artifact ZIP; it contains `app-debug.apk`.

This is an unsigned debug APK intended for testing. The source project has not been compiled or device-tested here. If the workflow fails, share the build log so the errors can be fixed.
