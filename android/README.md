# RISEUP — Smart Clock & Alarm (Android v1.1.0)

**Tagline:** Wake Up. Level Up.  
**Package:** `com.riseup.smartalarm`  
**Stack:** Kotlin · Jetpack Compose · Material 3 · Room · DataStore · AlarmManager · MediaExtractor/MediaCodec · Pure-Java LAME MP3 (`jump3r`)

## What's New in v1.1.0

1. **iOS-Inspired AMOLED Design & Splash Screen**
   - Deep AMOLED black (`#000000`), electric blue accents (`#0A84FF` / `#38BDF8`), glassmorphism cards, crisp typography.
   - New minimalist glowing electric-blue launcher icon and animated cold-launch `SplashScreen`.

2. **Clean 4-Tab Bottom Navigation**
   - Exactly four tabs: **Clock**, **Alarm**, **Timer**, **Stopwatch**.
   - **Unified Settings** accessed via the top-right gear icon on every main screen (no separate Sound tab).
   - Existing **Motivation** and **Morning Routine** features remain accessible right from the Alarm screen.

3. **Clock & Integrated World Clock**
   - Animated **Digital** clock plus **4 animated analog clock faces**: *Classic Swiss*, *Minimal Electric*, *Chronograph*, and *Radial Night* with smooth sweeping hands.
   - Automatic device timezone detection, pinned Myanmar Standard Time (`UTC+6:30`), and searchable add/remove World Clock cities with offset differences.

4. **Countdown Timer & Precision Stopwatch**
   - **Timer**: Hours/Minutes/Seconds picker, quick presets, animated circular progress ring, custom label, sound/vibration toggles, background countdown notifications, and `AlarmManager` completion wakeup (`TimerForegroundService` + `TimerReceiver` + `BootReceiver` restore).
   - **Stopwatch**: Millisecond precision tabular display, lap splits, **Best (fastest)** and **Slowest** lap highlighting, state preserved across tab navigation.

5. **Unified Settings · Custom Audio Only · Audio Editor & Real MP4-to-MP3**
   - **General**: Myanmar / English language switch, AMOLED Dark / Light mode, 12/24h format, haptics, vibration, alarm volume, notifications, and live Android 12+/13+/14+/Battery permissions.
   - **Alarm Sound**: No preset sample sounds bundled. Import your own MP3, M4A, WAV, AAC, or MP4 files into internal app storage (`filesDir/custom_alarms/`). Play/pause/stop preview with seek scrubber and assign custom sounds per alarm.
   - **Audio Editor & MP4 → MP3**: Decodes real waveform peaks (`MediaExtractor` + `MediaCodec`), supports start/end trim selection with region preview playback, and encodes genuine **128 kbps MP3** frames via `PureMp3Encoder` (`io.github.raphimc:jump3r:1.0.6`).

## Build & Verify

### Option A: GitHub Actions (Cloud APK Build)
Push this repository to GitHub — the included workflow `.github/workflows/build-android.yml` builds and uploads `RISEUP-debug-apk` automatically under the **Actions** tab.

### Option B: Android Studio
1. Open the `android/` folder in Android Studio (Ladybug or newer).
2. Let Gradle sync (`compileSdk 35`, `minSdk 26`, JDK 17).
3. Run unit tests: `./gradlew testDebugUnitTest`
4. Build debug APK: `./gradlew assembleDebug`

## Important Android Permissions
- **Exact Alarms (Android 12+)**: Required for exact second-level alarm and timer wakeups. Falls back gracefully if denied.
- **Notifications (Android 13+)**: Required for alarm controls, countdown timer status, and morning routine reminders.
- **Full-Screen Intent (Android 14+)**: Lets the wake-up screen appear over the lock screen.
- **Battery Optimization Exemption**: Optional toggle to prevent OEM battery savers from delaying alarms.
