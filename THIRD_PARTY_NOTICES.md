# Third-party notices and binary provenance

## Included third-party binary

| Component | File | License | Provenance evidence |
| --- | --- | --- | --- |
| Gradle Wrapper bootstrap JAR 8.9 | `gradle/wrapper/gradle-wrapper.jar` | Apache License 2.0 | The JAR manifest identifies it as the Gradle Wrapper, its archive contains `org/gradle` classes and `META-INF/LICENSE`, and `gradle/wrapper/gradle-wrapper.properties` selects Gradle 8.9. Its SHA-256 (`498495120a03b9a6ab5d155f5de3c8f0d986a449153702fb80fc80e134484f17`) matches Gradle's official 8.9 Wrapper JAR checksum. |

A readable copy of the Apache License 2.0 is in [`licenses/Apache-2.0.txt`](licenses/Apache-2.0.txt). The license is also embedded in the wrapper JAR. The root-level `gradle-wrapper.jar` was an identical duplicate and is omitted.

Upstream references: [Gradle 8.9 Wrapper documentation](https://docs.gradle.org/8.9/userguide/gradle_wrapper.html), [Gradle 8.9 source project](https://github.com/gradle/gradle/tree/v8.9.0), [official Gradle release checksums](https://gradle.org/release-checksums/), and [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0).

## Runtime binaries withheld from this source-only commit

The local project copy contains 59 files under `app/src/main/jniLibs/arm64-v8a/` and a compiled `app/src/main/assets/routing-helper.jar`. They are not included in this commit.

The `libadb.so` version string identifies ADB 37.0.0p1 from an Android-tools build. ELF metadata on the native files records Android NDK r30 and r28c toolchains; dependency names include Abseil, Brotli, fmt, LZ4, Protocol Buffers, zlib, and Zstandard. Those identifiers are not enough to establish the exact source revisions, package archives, or binary build provenance. The local copies did not byte-match the currently installed Termux package files. Therefore this notice does not attribute a license to those exact copies, and none of those native binaries are redistributed here.

The routing-helper JAR contains a `classes.dex` file for the app's helper rather than a third-party library. A Java reconstruction is kept under `tools/routing-helper-src/`, but there is not yet a reproducible DEX build recipe; the compiled DEX is also omitted from this source-only commit.

The original local project folder retains these files as a backup. See the README for the effect of their omission on runtime behavior.
