# Expance Tracker

An offline Android personal finance tracker built with Java, XML layouts, Material Components, AndroidX, and Room. The app uses INR by default and stores amounts as integer paise. Package name: `com.personal.expensetracker`.

## Features

- Record income and expenses with categories, notes, and date.
- View the total balance, income, expenses, and recent activity.
- Filter transaction history by month, year, or an inclusive from/to date range.
- View spending totals and category breakdowns for a selected month or date range.
- Schedule a daily local spending summary notification and send a test notification.
- Data stays on the device; the app has no backend or networking permission.

## Tech stack

- Java and Android SDK (minimum API 26, target API 35)
- AndroidX AppCompat, Lifecycle ViewModel/LiveData, RecyclerView
- Material Components for Android
- Room over SQLite
- Gradle and Android Gradle Plugin 8.7.3

## Build

Install Android SDK platform/build tools for API 35 and a supported JDK. There is no Gradle wrapper in this repository, so use an installed Gradle version.

Run `gradle assembleDebug` to build the debug app and `gradle test` to run the unit tests. The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. A release build is unsigned unless signing is configured.

## Daily notification

On Android 13 and later, allow notifications when asked. For reminders close to the chosen time on Android 12 and later, also allow **Alarms & reminders** access in system settings. If that access is declined, the app can schedule a flexible reminder that Android may deliver later. Battery settings and force-stopping the app can also affect delivery.

## Limitations

Backup/restore and CSV export are not implemented. The project currently has a small unit-test suite for money conversion; UI behavior should also be checked on a device or emulator.
