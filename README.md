# ShareBite — Offline Demo

This is the `offline-demo` version. The original Supabase-based implementation is preserved on the [master branch](https://github.com/NicoleChia0789/ShareBite/tree/master).

An Android food-sharing project built with Kotlin and Jetpack Compose. Merchants can post surplus food, individuals can reserve it, and charities can request donations or post requests for support.

**This download is an offline demonstration.** All accounts, listings, reservations and pickup records are simulated and saved on one device. No real food is reserved, no organisation is contacted, and no data is sent to Supabase. The original Supabase service is stopped.

## Download and install

[Download the Android demo APK](https://github.com/NicoleChia0789/ShareBite/releases)

1. Open **Releases** and select **v1.0.0-demo** (or a newer offline demo release).
2. Under **Assets**, download **ShareBite-Offline-Demo-v1.0.0.apk**. The automatically generated Source code ZIP is for developers.
3. Open the APK on your Android phone. If prompted, allow your browser or file manager to install unknown apps, then select **Install**.
4. Open **ShareBite Demo**. Choose **Use Merchant**, **Use User** or **Use Charity**, then select **Sign In**.

The demo declares Android 7.0/API 24 or newer. See the test report for the actual devices and versions tested.

The demo package is `com.sharebite.app.demo`. It installs separately from the original connected app, `com.sharebite.app`. This is a signed debug/demo build for project demonstrations, not a Google Play production release.

## Demo accounts

| Role | Email | Password |
|---|---|---|
| Merchant | `merchant@sharebite.demo` | `DemoPass123!` |
| Individual user | `user@sharebite.demo` | `DemoPass123!` |
| Charity / NGO | `charity@sharebite.demo` | `DemoPass123!` |

The sign-in buttons fill these credentials; they still go through the normal sign-in validation. You can also register local demo accounts. Use invented details rather than a real account or password.

## Features

| Role | Demo workflow |
|---|---|
| Merchant | Create, edit and manage donations; inspect reservations and charity requests; offer help for standalone charity requests; mark pickups completed or cancel them. |
| Individual user | Browse available food, inspect details, reserve a pickup, edit its schedule, cancel an active reservation and view history. |
| Charity / NGO | Browse donations, apply for food, post standalone requests, edit eligible requests, withdraw active requests and view their status. |
| Shared | Local registration, sign-in/out, profile and address editing, local photos, current-password changes, notifications and persistent demo data. |

### Try all three roles

1. **Merchant:** sign in, open **My Listings**, choose **+**, fill in food details, then use **Use demo pickup details** or enter a future schedule. Review and publish the listing.
2. Log out and sign in as **User**. Open **Browse**, choose a listing and select **Reserve Now**. Review the pickup and confirm it.
3. Log out and sign in as **Merchant**. Open **Orders**, select the reservation and mark it as picked up. The user's history should now show it as completed.
4. Sign in as **Charity**, browse a donation, apply for it and enter the number of people served. Linked applications reserve the requested quantity immediately.
5. As **Merchant**, open that charity pickup and mark it completed. Separately, try a standalone charity request: the charity posts it, a merchant offers help, and the merchant completes the pickup.
6. Try cancelling an active user reservation or withdrawing an active charity request. Reserved stock should be returned once. Completed records cannot be reopened or cancelled.

All role switching happens on the same phone. Separate phones have separate demo data and do not synchronise with each other.

## Local data and reset

- Demo records are stored in the app's private `files/offline-demo.json`, using atomic file replacement.
- Changes survive leaving the app and process restarts. Sign in again after a fresh launch.
- Selected photos are copied into the app's private local photo folder.
- **Reset demo data** on the sign-in screen asks for confirmation and restores the sample accounts/listings and clears the saved demo records. Clearing Android app storage or uninstalling removes all local app data.
- Sample listings use future pickup dates when first created or reset. If they expire after keeping the demo installed, sign out and reset the demo to create fresh samples.
- This is a single-device demonstration, not a multi-device database or an implementation of Supabase row-level security.

## Offline limits

- **Live maps, routing, GPS address lookup and external contact actions:** unavailable in the demo. Use manually entered pickup addresses. The map area displays an offline explanation.
- **AI photo suggestions:** unavailable. Enter food details manually; no AI response is fabricated.
- **Email recovery:** there is no verified mailbox recovery service. Sample passwords can be restored with Reset demo data; signed-in users can change a password using the current one.
- **Impact:** the demo report uses saved local pickup counts and entered quantities. It does not claim measured food weight, meals or CO2 savings.
- The demo APK removes internet and location permissions. Images and operations use local data.

## Source structure

```text
app/src/main/        Shared screens, models and repositories
app/src/demo/        Persistent offline transport and demo manifest
app/src/connected/   Original Supabase-backed transport
app/src/androidTestDemo/ Offline workflow and UI tests
supabase/functions/ Original AI edge-function source for the connected app
```

There are two build flavors: **demo** and **connected**. The repository retains the original connected implementation, but its backend has not been restored or validated. Building the connected APK alone will not restore Supabase, its database, storage, policies or AI function. A complete backend schema bootstrap was not supplied in the original repository.

## Build from source

Use Android Studio with the Android SDK and the project's Gradle wrapper. Current project settings use:

- Gradle **9.5.0**.
- Android Gradle Plugin **9.2.1**.
- Android SDK platform **37** and compatible SDK Build Tools.
- Gradle daemon JDK **25**, as requested by `gradle/gradle-daemon-jvm.properties`. The wrapper can provision it when configured and connected to the internet.
- Java source compatibility **11**, which is distinct from the JDK required to run Gradle.

Main libraries include Jetpack Compose and Navigation, Kotlin coroutines/serialization, Supabase Kotlin, Ktor, Coil and bcrypt. The demo adds Ktor MockEngine for local request handling. Maps/location and the original Supabase integration remain in the shared/connected source, with their live operations disabled in the demo. Exact dependency declarations are in `app/build.gradle.kts` and `gradle/libs.versions.toml`.

Open the project in Android Studio, allow Gradle sync, choose the **demoDebug** build variant, and run on a device or emulator. Android Studio creates your own untracked `local.properties` SDK path.

Windows terminal:

```bat
gradlew.bat :app:assembleDemoDebug
```

Linux/macOS/Codespaces with a configured JDK and Android SDK:

```sh
chmod +x gradlew
./gradlew :app:assembleDemoDebug
```

Output: `app/build/outputs/apk/demo/debug/app-demo-debug.apk`.

The demo requires no Supabase, Maps or AI key. The connected flavor keeps its own backend configuration under `app/src/connected/`; a Maps key can be supplied as the `MAPS_API_KEY` Gradle property. Do not put server-side service-role keys in an Android app.

## Tests

```sh
./gradlew :app:testDemoDebugUnitTest :app:lintDemoDebug
./gradlew :app:connectedDemoDebugAndroidTest
```

Use `gradlew.bat` on Windows. Instrumented tests require a connected Android test device or emulator. They reset and modify only the **Demo** application's local data.

See [test results](docs/TEST-RESULTS.md) for evidence, coverage and limitations, and [upload steps](UPLOAD-STEPS.md) for source and Releases instructions.

## Project credit

This is an academic/team project. Original source authorship and comments are retained. This packaging update does not assign a new license to the original application. See [third-party notices](docs/THIRD-PARTY-NOTICES.md) for library references.
