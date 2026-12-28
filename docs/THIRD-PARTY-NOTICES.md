# Third-party libraries and project credit

ShareBite uses the Android platform and dependencies declared in `app/build.gradle.kts` and `gradle/libs.versions.toml`.

| Component | Purpose | Upstream |
|---|---|---|
| AndroidX / Jetpack Compose | Android UI, lifecycle, navigation and tests | https://developer.android.com/jetpack |
| Kotlin / kotlinx | Language support, coroutines and serialization | https://kotlinlang.org/ |
| supabase-kt | Client models and the connected transport | https://github.com/supabase-community/supabase-kt |
| Ktor | HTTP client and the demo-only in-process transport | https://ktor.io/ |
| Coil | Local/profile/listing images | https://coil-kt.github.io/coil/ |
| bcrypt | Local demo password hash/verification | https://github.com/patrickfav/bcrypt |
| Google Maps and Play services | Connected-mode maps/location code | https://developers.google.com/maps/documentation/android-sdk |
| osmdroid | Original map component | https://github.com/osmdroid/osmdroid |
| Android desugaring library | Java API compatibility on older Android versions | https://github.com/google/desugar_jdk_libs |

Refer to upstream distributions for their license terms and notices. This document does not assign a new license to the original application or its artwork. Original source comments and project assets are retained.

The offline transport is part of the Demo variant. Its sample records are fictional, and it does not implement or certify a Supabase deployment or production authentication system.
