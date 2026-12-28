# Offline demo validation

## Environment

- Windows host, Gradle 9.5.0, AGP 9.2.1 and daemon JDK 25.
- Dedicated Android emulator, Android 17 / API 37.1, x86_64, software rendering; final UI run at 480 × 960 pixels / density 200.
- Demo package: `com.sharebite.app.demo`; original connected app data was not used.
- Synthetic accounts and records only; no live Supabase operations.

## Build and static checks

- Demo application and instrumented-test APKs compile successfully.
- `lintDemoDebug` succeeds: 0 errors, 71 warnings and 2 hints. Existing style, resource and API deprecation warnings are not represented as fixed.
- APK signature verification succeeds with Android's debug signing certificate.
- The demo manifest removes internet and fine/coarse location permissions.

## Repository workflow tests

All 20 `OfflineWorkflowTest` scenarios passed against the demo transport and persistent store:

1. Three role sign-ins, incorrect password rejection.
2. Registration for all roles and duplicate email rejection.
3. Current-password changes and disabled unverified email recovery.
4. Merchant listing create, edit and deletion of unused listings.
5. User reservation, stock deduction, schedule edit, pickup completion and history.
6. User cancellation returns stock once.
7. Merchant cancellation is idempotent and terminal states cannot reopen.
8. Invalid quantities, excess quantities and mismatched merchants are rejected.
9. Listing quantity edits preserve allocated stock; referenced listings cannot be deleted.
10. Linked charity requests, repeat approval and completed pickup behavior.
11. Charity withdrawal returns stock once.
12. Standalone charity request, merchant offer, updated details and completion.
13. Invalid charity quantities and cancellation.
14. Profile and address persistence, default address and deletion.
15. Local image copying and explicit offline AI unavailability.
16. Notification dismissal and ownership filtering.
17. Deadline parsing, timezone offsets, AM/PM pickup times and malformed values.
18. Password rules, byte length and hash verification.
19. Demo permission checks.
20. Saved record fixture and store reload.

## Interface and restart validation

All four `OfflineUiTest` scenarios passed in the same final 24-test run:

1. Merchant signs in, completes the three-step donation form, publishes it and checks the saved stock.
2. User filters food, reserves a pickup, switches to merchant for completion, then views the completed record in user history.
3. Charity selects a donation, applies for it, switches to merchant for pickup completion, then checks charity completion history/counts.
4. Login recovery messaging, reset confirmation and sample-account sign-in.

Final suite result: **OK (24 tests)** — 20 repository workflows and 4 interface workflows, with no failures.

An additional fixture test saved a `Persistence Proof` listing. The application was launched, force-stopped and relaunched in a different process. The saved JSON remained byte-for-byte identical. Its normal startup reload and repository store reload were both checked. The APK installed on the emulator has the same SHA-256 as the delivered APK.

Development runs exposed and corrected local transport metadata/default handling, stock initialization and allocation updates, repeated cancellation/approval behavior, password work on the UI thread, partial AM/PM time parsing, and a merchant reservation detail page that could not scroll to its pickup button on a small screen. Earlier failed/interrupted development runs are not counted as passing final results.

## Limits

These checks establish the tested single-device offline behavior. They do not validate the stopped Supabase backend, cross-device synchronization, production authorization, real email recovery, live maps, GPS, external contact actions or AI services.

The APK declares minimum API 24, but this validation does not certify every Android version, phone model or vendor installation policy. No physical phone was used in this test environment. The APK is a signed debug/demo build for academic demonstration.


## Delivered APK

| Field | Value |
|---|---|
| Filename | `ShareBite-Offline-Demo-v1.0.0.apk` |
| Version | `1.0.0-demo` / version code `1` |
| Package | `com.sharebite.app.demo` |
| Declared minimum SDK | API 24 |
| Size | 28,053,053 bytes |
| Included native ABIs | arm64-v8a, armeabi-v7a, x86, x86_64 |
| Signing | Android debug certificate; APK Signature Scheme v2 verified |
| SHA-256 | `33e91a7aaa1ff6bdb5619a5e7d221e8b03bc490181296b3e5758c50948b84726` |

See [machine-readable results](test-results.json) and [test output summary](test-output.txt).
