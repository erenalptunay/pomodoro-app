# pomodoro-app
A native Kotlin Pomodoro timer app developed as a university coursework project.

Every finished focus session ripens a tomato: tasks grow from green to red as you work on them, and your week turns into a small tomato garden.

## Features
- **Timer:** focus, short break and long break phases with a knife-cut animation, a cut tomato face that dries as time passes, a progress ring and a percentage
- **Timer settings:** durations in minutes (focus up to 90), ±1 / ±5 / ±10 buttons, hold to repeat, back to defaults and auto start of the next phase. New durations apply after a reset, so a running session is never changed
- **Background timer:** a foreground service keeps counting when the app is closed or the screen is locked
- **Notifications:** the phase, time left, end time, progress bar, current task, round and today's tomatoes, with pause, skip and reset buttons. A notification also tells you when a phase ends. Notifications can be turned off in Settings
- **Focus mode:** full screen with only the remaining time. One tap pauses or resumes, a double tap or the back button exits, and the screen stays on
- **My tomatoes:** tasks with an estimated number of tomatoes, your own labels and colours, editing, harvesting and automatic harvest when a task is ripe
- **Statistics:** a weekly garden view and a report view with today, the last 7 days, streaks, a bar chart, a written summary and a by-task list
- **Badges:** 18 badges with progress, tap one to see what it needs
- **Sounds:** soft sounds on the media volume, with a volume slider that follows how loud sounds feel and an option to keep only the start and end sounds
- **Settings:** language, system, light or dark theme, theme and accent colours from an 8-colour palette, text size, big timer text, sounds, notifications and a fast mode for demos
- **Languages:** English and Turkish. The first launch uses the phone's language (Turkish if the phone is in Turkish, English otherwise) and you can switch in Settings

## Tech stack
- Kotlin, Jetpack Compose, Material 3
- Navigation Compose
- DataStore Preferences for settings
- kotlinx.serialization for tasks, labels and focus history, stored as a JSON file
- SoundPool for sounds
- JUnit for unit tests

Minimum Android version: 8.0 (API 26).

## Build and run
Open the project in Android Studio and run the `app` configuration, or from the command line:

```
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Project structure
```
app/src/main/java/com/example/pomodoro/
  data/          tasks, labels, history, settings and statistics
  timer/         timer state machine and configuration
  service/       foreground service and notifications
  sound/         sound effects
  ui/            screens: timer, tasks, stats, settings, theme and navigation
```
