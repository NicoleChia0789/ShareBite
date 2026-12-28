## ShareBite Offline Android Demo

Download **ShareBite-Offline-Demo-v1.0.0.apk** under Assets and install it on your Android phone. Open **ShareBite Demo**.

### Three roles

- Merchant: create/manage donations, process reservations and charity requests, and complete or cancel pickups.
- Individual user: browse, reserve, edit eligible pickup details, cancel active reservations and view history.
- Charity: apply for donations, post standalone requests, update eligible requests and withdraw active requests.

### Demo accounts

All three accounts use **DemoPass123!**:

- `merchant@sharebite.demo`
- `user@sharebite.demo`
- `charity@sharebite.demo`

Use the buttons on the sign-in screen to fill these credentials, then select Sign In.

### Local-only behavior

- No Supabase connection or internet permission in the Demo APK.
- Data is saved on the current device and survives app restarts.
- Different phones do not synchronise.
- Reset demo data restores the sample records after confirmation.
- Maps/routing, GPS address lookup, external contact actions and AI suggestions are unavailable; use manual pickup details.
- All donations, organisations, reservations and pickups are simulated.

Package: `com.sharebite.app.demo`. This signed debug/demo build installs separately from the original connected app. See README and the test report in the source repository for setup, coverage and limitations.

Validation: 24 workflow/interface tests passed on an Android emulator, plus process-restart persistence checks.

APK SHA-256: `33e91a7aaa1ff6bdb5619a5e7d221e8b03bc490181296b3e5758c50948b84726`
