# Testing report

## Build and unit tests

- `assembleDebug`: passed.
- `testDebugUnitTest`: passed.
- Built with Gradle 9.8.1, Android SDK platform 35, and Java 26 on macOS arm64.
- Android SDK emits a warning about SDK XML metadata version 4; compilation and packaging still succeed.

## Device testing

- No emulator image or connected Android device was available during this build.
- Manual UI behavior, notification permission prompts, exact-alarm settings, reboot rescheduling, and notification delivery still need verification on a device.
- Android 12 and later may require the user to grant **Alarms & reminders** access for the selected time to be precise. The app offers a flexible alarm if that access is declined.

## Scope not covered

Backup/restore, CSV export, and budget management UI are not implemented. The automated suite currently covers money conversion only.
