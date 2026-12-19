# Bluewired
Android audio routing project for simultaneous wired and Bluetooth audio.

BlueWired is an experimental Android app for routing media to Bluetooth and USB audio outputs. It also includes a Quick Settings tile.

## Current implementation and status

The published source describes the existing ADB-based implementation. It requires Android **Wireless debugging** and Developer options. The app pairs with the same phone over local ADB, then runs a routing helper that calls the non-SDK `IAudioService` interface through an ADB shell process. This implementation does not capture or copy audio and does not use `AudioPlaybackCapture`, `MediaProjection`, `AudioRecord`, or independent `AudioTrack` outputs.

The requirement to work with Developer options completely off is **not implemented or verified** in this source snapshot. A separate prototype using public Android APIs has not been physically verified. Do not treat this project as meeting that requirement yet.

ADB authentication material is generated at runtime, encrypted with Android Keystore for app storage, and temporary key files are deleted after each ADB command. Do not commit pairing codes, ADB keys, or release signing keys.

## Device support

- Intended runtime target: Android 11 (API 30) or newer on a 64-bit ARM (`arm64-v8a`) device.
- The manifest permits installation on Android 10 (API 29), but the existing wireless pairing flow requires Android 11 or newer.
- The phone must expose Bluetooth and USB audio outputs to Android. Adapter, Bluetooth profile, and vendor audio-policy behavior vary by device.
- The project has not been validated across a device matrix. Seeing both outputs in Android does not prove simultaneous playback.

## Build

Requirements:

- JDK 17
- Android SDK Platform 36 and Build Tools 36.0.0
- Android Gradle Plugin 8.7.3; Gradle 8.9 is selected by the wrapper

Open the project in Android Studio, or configure an untracked `local.properties` with your Android SDK path and run:

```sh
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Build outputs, APKs, machine-local SDK paths, and signing keys are ignored by Git.

On Android-hosted environments such as Termux, Gradle's downloaded desktop Linux AAPT2 may not run. If needed, pass a compatible local AAPT2 as a one-off property without committing its machine-specific path:

```sh
./gradlew -Pandroid.aapt2FromMavenOverride=/path/to/aapt2 assembleDebug
```

The current `release` build type uses Gradle's debug signing configuration. Do not publish that APK as a production release; configure signing with a private key kept outside the repository first.

## Source-only publication

This public source snapshot intentionally omits the prebuilt native ADB bundle in `app/src/main/jniLibs/arm64-v8a/` and the compiled helper asset `app/src/main/assets/routing-helper.jar`. Their exact source revisions and binary package provenance could not be verified, so they are not distributed in this repository.

The Java helper reconstruction for inspection is in `tools/routing-helper-src/`; it is not compiled by the normal app build and no reproducible DEX build recipe is included yet. A debug APK may compile from this source snapshot, but the ADB routing feature will not work until the omitted runtime files are replaced with verified, properly noticed builds.

`THIRD_PARTY_NOTICES.md` records the provenance and license for the Gradle wrapper bootstrap JAR and explains which runtime artifacts were withheld.

## Known limitations

- The existing implementation needs Developer options and Wireless debugging enabled, plus user-approved ADB pairing with Android's temporary pairing code.
- The routing helper calls a non-SDK Android service interface through a shell process. Android releases and device vendors can change or restrict it.
- The helper uses fixed USB and Bluetooth output addresses instead of discovering them dynamically; it may not match other adapters or headsets.
- The existing implementation targets ARM64 (arm64-v8a); other architectures are not supported or verified.
- The Quick Settings tile is available through the app on Android 13 (API 33) and newer. On older versions, add it through the system Quick Settings editor if the ROM exposes it.
- Simultaneous Bluetooth-plus-USB playback has not been verified across devices.

## License

Original BlueWired source code is licensed under the MIT License in [`LICENSE`](LICENSE). Third-party components retain their respective licenses; see [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).
