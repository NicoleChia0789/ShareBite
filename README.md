# ShareBite

An Android food-sharing application built with Kotlin and Jetpack Compose. ShareBite connects merchants with surplus food, individuals looking for available donations, and charities requesting food support.

## Try the Offline Android Demo

**Want to install and explore ShareBite without setting up a backend? Use the offline demo.**

- [View the offline demo source and setup instructions](https://github.com/NicoleChia0789/ShareBite/tree/offline-demo)
- [Download the Android APK from Releases](https://github.com/NicoleChia0789/ShareBite/releases)
- [View the offline demo test report](https://github.com/NicoleChia0789/ShareBite/blob/offline-demo/docs/TEST-RESULTS.md)

Under the demo release's **Assets**, download:

**`ShareBite-Offline-Demo-v1.0.0.apk`**

The automatically generated Source code ZIP is for developers and cannot be installed on a phone.

### Install the demo

1. Download the APK from Releases.
2. Open it on your Android phone.
3. Allow installation from your browser or file manager if prompted.
4. Install and open **ShareBite Demo**.
5. Choose an account button and select **Sign In**.

The APK declares Android 7.0 / API 24 or newer. Validation was performed on an Android emulator; compatibility with every physical phone has not been certified.

### Demo accounts

All three accounts use the password **`DemoPass123!`**.

| Role | Email |
|---|---|
| Merchant | `merchant@sharebite.demo` |
| Individual user | `user@sharebite.demo` |
| Charity | `charity@sharebite.demo` |

The demo supports merchant donation management, user reservations, charity requests and pickup completion.

**Demo data is simulated and stored on the current device.** Changes survive app restarts, but different phones do not synchronise. No real food is reserved and no organisation is contacted.

Live maps, GPS address lookup, external contact actions and AI suggestions are unavailable in the offline demo. Use manually entered pickup details.

## Repository Versions

| Branch | Purpose | Backend |
|---|---|---|
| [`master`](https://github.com/NicoleChia0789/ShareBite/tree/master) | Original connected application, preserved for reference | Requires a working Supabase backend |
| [`offline-demo`](https://github.com/NicoleChia0789/ShareBite/tree/offline-demo) | Standalone offline demonstration with local data and workflow tests | No Supabase setup required |

The offline application is maintained separately and is not merged into the original application on `master`.

The demo package is `com.sharebite.app.demo`. It installs separately from the original application, `com.sharebite.app`.

## Original Application Status

**The original Supabase backend is currently unavailable.**

This `master` branch preserves the original connected implementation. Registration, sign-in and other backend-dependent operations cannot currently be used against the stopped service.

Compiling the original application does not restore its backend. To experience the application immediately, use the offline demo linked above.

## Original Application Features

The original source includes the following workflows. Their connected operation depends on the required backend services being available.

| Role | Features |
|---|---|
| Merchant | Create and edit food donations, manage listings, review user reservations and charity requests, and update pickup status |
| Individual user | Browse food, view donation details, reserve pickups, edit eligible reservations, cancel active reservations and view history |
| Charity | Browse donations, apply for food, post standalone requests for support, and manage eligible requests |
| Shared | Account registration and sign-in, profile editing, saved addresses, photos, notifications and password settings |

Connected integrations include Supabase data and storage services, maps and location features, and AI-assisted food listing suggestions.

## Technology Stack

- Kotlin
- Jetpack Compose and Material 3
- Android Navigation
- Kotlin coroutines and serialization
- Supabase Kotlin with PostgREST and Storage
- Ktor
- Coil
- bcrypt
- Google Maps Compose and Google Play Services Location
- Supabase Edge Function source for AI-assisted listing suggestions

Dependency declarations are maintained in:

- `app/build.gradle.kts`
- `gradle/libs.versions.toml`

## Build the Original Application

These instructions apply to **`master`**. For the offline version, follow the README on the `offline-demo` branch.

### Requirements

The current original project configuration uses:

| Component | Configuration |
|---|---|
| Gradle wrapper | 9.5.0 |
| Android Gradle Plugin | 9.2.1 |
| Kotlin | 2.2.10 |
| Compile SDK | 37 |
| Target SDK | 37 |
| Minimum SDK | 24 |
| Gradle daemon JDK | 25 |
| Java source compatibility | 11 |

The JDK used to run Gradle is distinct from the Java source compatibility setting.

### Open in Android Studio

1. Clone this repository and check out `master`.
2. Open the project root in Android Studio.
3. Install the Android SDK platform and compatible Build Tools required by the project.
4. Use the Gradle wrapper and the daemon JDK requested by the project.
5. Allow Gradle sync to complete.
6. Select an Android device or emulator and run the app.

Android Studio creates a machine-specific `local.properties` file for the SDK location. Keep that file local.

### Build an APK from the terminal

Windows:

```bat
gradlew.bat :app:assembleDebug
```

Linux or macOS:

```bash
chmod +x gradlew
./gradlew :app:assembleDebug
```

APK output:

```text
app/build/outputs/apk/debug/app-debug.apk
```

This output is the original connected application. It is different from the offline demo APK provided in Releases.

### Connected-service setup

To restore the original connected functionality, the project requires a working Supabase project with the necessary database tables, access policies and storage configuration.

Review the service configuration in:

```text
app/src/main/java/com/sharebite/app/data/remote/SupabaseClient.kt
app/src/main/AndroidManifest.xml
supabase/functions/
```

Maps, location and AI-assisted features also require their corresponding service configuration.

A complete database bootstrap is not supplied with the original project. Creating a new Supabase project alone is not sufficient to restore every workflow.

## Source Structure

```text
app/src/main/                 Original Android screens, models and repositories
app/src/test/                 Local unit tests
app/src/androidTest/          Android instrumented tests
gradle/                       Gradle wrapper and version configuration
supabase/functions/           Connected AI edge-function source
```

The offline implementation and its additional tests are available on the `offline-demo` branch.

## Offline Demo Validation

The offline demo passed:

- 20 repository workflow tests
- 4 interface workflow tests
- Additional process-restart persistence checks

These results apply to the offline demo and do not establish that the stopped original backend has been restored.

See the [offline test report](https://github.com/NicoleChia0789/ShareBite/blob/offline-demo/docs/TEST-RESULTS.md) for the tested environment, coverage and limitations.

## Project Credit

ShareBite is an academic/team project. Original source authorship and comments are retained.

The offline demo extends the project for local demonstrations while preserving the original connected implementation on `master`.
