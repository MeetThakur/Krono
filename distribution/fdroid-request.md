# Krono Store — competitive programming companion

I maintain Krono and would like to request inclusion of its separately signed store edition in F-Droid.

- Source: https://github.com/MeetThakur/Krono
- License: GPL-3.0
- Store application ID: `com.meet11.Krono.store`
- Original GitHub application ID: `com.meet11.Krono`
- Release: https://github.com/MeetThakur/Krono/releases/tag/v2.1.0
- Store APK: https://github.com/MeetThakur/Krono/releases/download/v2.1.0/krono-store-v2.1.0.apk
- Fastlane metadata: https://github.com/MeetThakur/Krono/tree/master/fastlane/metadata/android/en-US
- Privacy: https://github.com/MeetThakur/Krono/blob/master/PRIVACY.md

Krono combines Codeforces, LeetCode, CodeChef and AtCoder contest schedules, reminders (single contest or all new contests on a platform), public profile statistics, rating history where supported, rivals/standings and daily practice goals (automatic solve counting for Codeforces, LeetCode and AtCoder, plus manual logging). Version 2.1.0 also adds home screen widgets (with a launcher configure activity and background profile refresh when a profile card widget is placed), `FileProvider`-backed card image sharing (scoped to `cache/shared_cards/`), and profile avatars loaded via Coil 3.1.0 (OkHttp). It requires Android 8.0 or later. It is a native Kotlin/Jetpack Compose app and has no advertising or analytics SDK.

## Build information

The active app is the root Gradle project's `app` module. `legacy-rn/` is an archived predecessor and is not included by `settings.gradle.kts`.

The store variant is an Android build type named `storeRelease`. Build it from the repository root with:

```sh
gradle assembleStoreRelease -PkronoStoreUnsigned=true
```

This produces `app/build/outputs/apk/storeRelease/app-storeRelease-unsigned.apk` without requiring the private signing key. The property does not affect the original GitHub release signing guard. Gradle wrapper configuration, version catalog and build instructions are in the public source repository. JDK 17 and Android SDK 35 are used.

For earlier releases (`v2.0.1` and `v2.0.2`), the published Linux CI store APKs matched clean macOS unsigned rebuilds using `apksigcopier compare --unsigned` (details for `v2.0.2` are in `distribution/releases/v2.0.2-verification.md`). For `v2.1.0`, see `distribution/releases/v2.1.0-verification.md` for published hashes, CI/Release workflow runs, manifest/dependency deltas, and checks not run locally (no unsigned rebuild comparison or `fdroidserver` scan has been run for `v2.1.0` yet). This is upstream verification, not an independent F-Droid build. See `distribution/STORE_REVIEW.md` for the earlier code and policy audit.

## Signing and services

The store APK has a private release key whose public SHA-256 fingerprint is in `distribution/store-certificate.sha256`. It intentionally uses a different package from the older GitHub APK, which retained a legacy certificate for existing users' updates. We would like to establish developer-signature reproducible builds if possible; this has not yet been verified by F-Droid.

The app depends on public services operated by Codeforces, LeetCode, CodeChef, AtCoder and the AtCoder Problems community API at kenkoooo.com. Please assess any appropriate non-free-network-service anti-feature during review. No platform passwords or API keys are required.

The repository includes AI-assisted/assistant-authored code. We are disclosing this rather than asserting otherwise.

Existing request last updated for v2.0.2 on 13 November 2026 (v2.1.0 update pending posting): https://gitlab.com/fdroid/rfp/-/work_items/4789
