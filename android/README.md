# RISEUP — Native Android Smart Alarm

**Tagline:** Wake Up. Level Up.  
**Package:** `com.riseup.smartalarm`  
**Stack:** Kotlin · Jetpack Compose · Material 3 · Room · DataStore · AlarmManager

## Project Structure

- `app/src/main/java/com/riseup/smartalarm/alarm/` — Native alarm engine (`AlarmScheduler`, `AlarmReceiver`, `AlarmForegroundService`, `AlarmAudioPlayer`, `AlarmActivity`, `BootReceiver`, `TimeChangeReceiver`, `RoutineReminderReceiver`, `NotificationHelper`, `PermissionHelper`)
- `app/src/main/java/com/riseup/smartalarm/data/` — Room database (`alarms`, `motivation_quotes`, `routine_tasks`, `routine_completions`, `sound_items`), Jetpack DataStore (`SettingsDataStore`), and `RiseUpRepository`
- `app/src/main/java/com/riseup/smartalarm/domain/` — Pure scheduling math (`AlarmScheduleCalculator`), localization/time formatting (`TimeFormatting`), and `WorldClockCatalog`
- `app/src/main/java/com/riseup/smartalarm/ui/` — AMOLED dark & light Compose theme, glassmorphism components, bottom navigation, and all 7 screens (`HomeClock`, `Alarms`, `AlarmEditorDialog`, `Motivation`, `Routine`, `SoundLibrary`, `WorldClock`, `Settings`)
- `app/src/main/res/values/` & `values-my/` — Full English and Myanmar (Burmese) string resources
- `app/src/test/` — JUnit4 unit tests for `AlarmScheduleCalculator` and `TimeFormatting`

## Required Android Permissions (User Approval Explained)

| Permission | Android Version | Why RISEUP Needs It | If Denied |
|---|---|---|---|
| `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` | Android 12+ (API 31+) | Calls `AlarmManager.setAlarmClock()` so alarms ring on the exact second even in Doze mode. | Falls back gracefully to `setAndAllowWhileIdle()`, shows a banner & action row in Settings. |
| `POST_NOTIFICATIONS` | Android 13+ (API 33+) | Displays high-priority alarm notifications (with Snooze/Dismiss actions), motivational messages, and routine reminders. | Alarm audio/activity can still start via service where permitted, but notification alerts won't appear. |
| `USE_FULL_SCREEN_INTENT` | Android 14+ (API 34+) | Shows the full-screen wake-up `AlarmActivity` over the lock screen. | Alarm appears as a heads-up/ongoing notification instead of taking over the screen. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Optional (All) | Reduces aggressive OEM background killing (Xiaomi, Oppo, Vivo, Samsung). | Alarms use `AlarmClockInfo` which is prioritized by stock Android, though OEM battery savers may delay background work. |
| `RECEIVE_BOOT_COMPLETED` | Normal (Install-time) | Automatically restores enabled alarms and routine reminders after device reboot or app update. | Automatic — no user dialog required. |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Normal (Install-time) | Keeps alarm audio and vibration running reliably when the screen is off or app is closed. | Automatic — no user dialog required. |
| `WAKE_LOCK` / `VIBRATE` | Normal (Install-time) | Briefly keeps CPU awake while launching alarm audio and triggers alarm vibration patterns. | Automatic — no user dialog required. |

## How to Open, Build & Test in Android Studio

1. Open **Android Studio Ladybug (2024.2+)** or newer with **JDK 17**.
2. Select **File → Open...** and choose this `android/` directory.
3. Let Gradle sync (`gradle-8.11.1`, AGP `8.7.3`, Kotlin `2.1.0`, Compose BOM `2024.12.01`, Room `2.6.1`).
4. Run unit tests:
   ```bash
   ./gradlew testDebugUnitTest
   ```
5. Build debug APK:
   ```bash
   ./gradlew assembleDebug
   ```
6. Install on a physical Android device (recommended for real alarm, vibration, lock-screen, and reboot testing):
   - Open **RISEUP → Settings → Alarm Reliability & Permissions** and verify all 4 permission rows show **Allowed**.
   - Test a 1-minute alarm with the app swiped away from recents and screen locked.
   - Test Snooze, Dismiss, custom imported audio, Myanmar/English language switch, and reboot restoration (`adb reboot`).

## Important Note on Verification

This project was generated inside a web-only workspace without JDK, Gradle, or the Android SDK. Static XML/Kotlin structure checks were executed, **but Gradle compilation and on-device alarm execution have NOT been tested yet** and must be verified in Android Studio.
