# NOVA GUARD Control Panel (Parent Application) — v1.0

The parent app of a consent-based parental control system. Since the Firebase update this app
connects to the **NOVA GUARD Child** app: real pairing, live child status, App Limits delivered to
the child phone, and the child's events in the notification panel. Follow `FIREBASE_SETUP.md` once
(Firebase project, `app/google-services.json`, rules). Without `google-services.json` the app still
builds and honestly shows "server not set up".

- Kotlin · Jetpack Compose · Material 3 · MVVM · Gradle (Kotlin DSL)
- minSdk 30 (Android 11) · targetSdk 34 · compileSdk 35 · Java 17
- Package: `com.novaguard` · Application id: `com.novaguard.controlpanel`

## What works in v1.0, and what does not

| Area | Status in v1.0 |
|---|---|
| Dark navy/cyan dashboard, animations, bottom navigation | Working |
| Child device status card | Live from Firestore once a child is paired: battery, charging, Wi-Fi name, last sync. "Connected" means the child reported in the last 3 minutes. Without Firebase it shows **Not paired**. Nothing is invented. |
| CONNECT CHILD pairing screen | QR code and secure code are generated locally (`SecureRandom`) and published to Firestore. Success is reported only after the child app confirms on its phone. |
| App Limits | Saved locally (DataStore). **Send to child device** uploads them and waits for the child's confirmation; the child app enforces them. |
| Notification panel | Local history plus events from the child (time warnings, limits reached, low battery, connected/disconnected, extra-time requests). Imported while this app is running. |
| Device Interaction (camera / screen share / recording / voice) | Placeholder screen only. All requests are disabled. |
| Remote commands, push notifications to the parent | Not implemented |

### Privacy and consent principles
No hidden or covert monitoring. The future interaction module must require explicit consent on
the child's device, show a visible indicator during the whole session, and offer a clear stop
control. None of that is implemented in v1.0, and no covert recording or hidden camera/microphone
code exists. The app declares **no permissions** in v1.0 (INTERNET will be added with Firebase).

## Project structure

```
app/src/main/java/com/novaguard/
  NovaGuardApp.kt, MainActivity.kt      application + manual DI container (AppContainer)
  domain/
    model/        ChildDevice, Pairing, AppLimits, Notifications, Interaction
    repository/   interfaces (DeviceStatus, Pairing, AppLimits, AppLimitsSync, Notification, Interaction)
    usecase/      PairingCodeGenerator, AppLimitValidator, TimeFormatter (pure Kotlin, unit tested)
  data/
    local/        DataStore repositories + JSON codecs (app limits, notification history)
    remote/       NoBackend* stubs that report "unavailable" honestly
  services/       NoBackend* stubs for the future child sync / interaction channels
  presentation/   dashboard, pairing, applimits, notifications, interaction, settings, navigation
  ui/theme, ui/components   Material 3 dark theme and reusable components
```

UI -> ViewModel (StateFlow, lifecycle-aware via `collectAsStateWithLifecycle`) -> domain
interfaces -> data implementations.

## Build instructions

### Android Studio (recommended)
1. Install Android Studio (Koala or newer) with JDK 17 and Android SDK Platform 35.
2. **File > Open** and choose this folder. Let Gradle sync finish.
3. Run on a device/emulator (Android 11+), or build the APK as below.

### Command line
This repo does not include `gradle-wrapper.jar` (a binary). Create it once with a local Gradle 8.9:

```bash
gradle wrapper --gradle-version 8.9
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

Without the wrapper you can run `gradle :app:assembleDebug` directly using Gradle 8.9.

## Debug APK

Output: `app/build/outputs/apk/debug/app-debug.apk`

Install on a phone (e.g. POCO M5s):
- USB: enable Developer options and USB debugging, then `adb install -r app-debug.apk`
- Or copy the APK to the phone and allow "Install unknown apps" for your file manager.

## GitHub Actions

`.github/workflows/android-build.yml` runs on every push, pull request and manually. It sets up
JDK 17 and Gradle 8.9, runs unit tests, builds the debug APK and uploads it as the artifact
**nova-guard-control-panel-debug-apk** (plus test reports). Download it from the run's
"Artifacts" section.

## Integrating Firebase and the Child Application later

Replace the `NoBackend*` classes in `AppContainer` (`NovaGuardApp.kt`) with real implementations
of the same interfaces; no screen or ViewModel changes are needed:

| Interface | Purpose |
|---|---|
| `DeviceStatusRepository` | Emit `ChildDeviceState` (battery, charging, Wi-Fi, last sync, online/offline) |
| `PairingRepository` | Register the generated session and await the child's confirmation |
| `AppLimitsSyncService` | Deliver `AppLimitSettings` to the child device |
| `NotificationRepository.add` | Record connect/disconnect, battery, time-limit and extension events |
| `InteractionService` | Consent-based sessions, once the child app can show consent, indicator and stop control |

## Verification status

The Android build could not be run where this project was authored (no Android SDK or network
access), so **it has not been compiled yet**. Treat the first GitHub Actions run (or an Android
Studio sync) as the real compile check, and report any error output so it can be fixed.
