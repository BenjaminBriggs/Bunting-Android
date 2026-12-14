<div align="center">
  <img src="docs/assets/logotype-kotlin.png" alt="Bunting Android SDK" width="400" />
</div>

# Bunting Android SDK

The Kotlin client for [Bunting](https://benjaminbriggs.github.io/Bunting-Documentation/), a self-hosted, open-source feature flag and rollout system, and the Android counterpart to the [Swift SDK](https://github.com/BenjaminBriggs/Bunting-Swift). It fetches a signed `config.json`, verifies the detached RS256 JWS on the device, caches it, and evaluates flags locally.

> [!TIP]
> This README is the short version. The full guides for installing, reading flags, codegen, overrides and the debug UI are on the **[documentation site](https://benjaminbriggs.github.io/Bunting-Documentation/latest/developers/)**.

## Modules

| Artifact (`io.github.benjaminbriggs:…`) | Type | Contents |
|---|---|---|
| `bunting-android` | Android library | `Bunting.configure(context, …)`, device context, asset bootstrap and seed loading, foreground auto-refresh |
| `bunting-debug` | Android library (Compose) | `BuntingInfoScreen` and `BuntingDebugScreen` |
| `bunting` | Pure JVM | Models, evaluation, config store, identity, overrides, the `Bunting` / `BuntingClient` facade |
| `bunting-verify` | Pure JVM | Detached-JWS (RS256) signature verification |
| `io.github.benjaminbriggs.bunting.codegen` | Gradle plugin | Typed accessors from the seed config, plus the `fetchBuntingConfig` task |

`bunting-cli` (fetch, verify and decode from the command line) is not on Maven; each GitHub release attaches `bunting-cli-<version>.zip`. The `example` and `example-local` modules are demo apps.

## Requirements

- `minSdk` 26; the libraries target Java 17 bytecode
- A deployed [Bunting admin](https://github.com/BenjaminBriggs/Bunting-Admin) with an app created

## Installation

The libraries are on Maven Central and the plugin is on the Gradle Plugin Portal. Make sure `settings.gradle.kts` lists `gradlePluginPortal()`, `google()` and `mavenCentral()`, then:

```kotlin
// app/build.gradle.kts
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("io.github.benjaminbriggs.bunting.codegen") version "1.0.0"   // optional: typed accessors
}

dependencies {
    implementation("io.github.benjaminbriggs:bunting-android:1.0.0")   // brings in bunting and bunting-verify
    implementation("io.github.benjaminbriggs:bunting-debug:1.0.0")     // optional: Compose debug screens
}
```

A pure-JVM project depends on `io.github.benjaminbriggs:bunting:1.0.0` instead. The Kotlin packages are `com.bunting.*`.

## Quick start

1. **Add the bootstrap.** Download `bunting_config.json` for your app from the admin (`/api/bootstrap/json?appIdentifier=<your-app>`) into `src/main/assets/`. It holds your config URL, the public signing keys and the fetch policy. Optionally add a bundled seed config as `src/main/assets/BuntingConfig.json`.

2. **Configure once, in `Application.onCreate`, with an explicit environment:**

    ```kotlin
    import com.bunting.Bunting
    import com.bunting.android.configure
    import com.bunting.model.BuntingEnvironment

    Bunting.configure(this, BuntingEnvironment.PRODUCTION)
    ```

3. **Read flags.** Reads are synchronous and safe from any thread; `Bunting.state` is a `StateFlow<BuntingState>` for Compose:

    ```kotlin
    if (Bunting.bool("store/use_new_paywall_design", default = false)) {
        showNewPaywall()
    }
    ```

The [Android quickstart](https://benjaminbriggs.github.io/Bunting-Documentation/latest/getting-started/android-quickstart/) walks through this end to end.

## Documentation

- [Installation & Configuration](https://benjaminbriggs.github.io/Bunting-Documentation/latest/developers/android/installation/)
- [Reading Flags](https://benjaminbriggs.github.io/Bunting-Documentation/latest/developers/android/reading-flags/)
- [Typed Accessors & Gradle Plugin](https://benjaminbriggs.github.io/Bunting-Documentation/latest/developers/android/codegen/)
- [Overrides & Debug UI](https://benjaminbriggs.github.io/Bunting-Documentation/latest/developers/android/debugging/)
- [Events, Identity & Advanced](https://benjaminbriggs.github.io/Bunting-Documentation/latest/developers/android/advanced/)
- [Differences from the Swift SDK](https://benjaminbriggs.github.io/Bunting-Documentation/latest/developers/android/differences/)
- [Config artifact reference](https://benjaminbriggs.github.io/Bunting-Documentation/latest/reference/config-artifact/): how `config.json` is decoded (the v1 contract)

## Build and test

Open the repository root in Android Studio, not `example/`: the example is a module of this multi-module build and has no Gradle build of its own. After sync, pick the `example` run configuration. [`example-local/`](example-local/README.md) runs against a local admin stack.

```bash
./gradlew build                                               # compile and test every module, including the codegen plugin
./gradlew :bunting:test --tests 'com.bunting.conformance.*'   # conformance gate
./gradlew :example:assembleDebug                              # demo app
```

The conformance vectors under `bunting/src/test/resources/conformance/` are a vendored copy of the admin's `conformance/` bundle. Releasing is covered in [docs/releasing.md](docs/releasing.md), and version history in [CHANGELOG.md](CHANGELOG.md).

## License

MIT. See [LICENSE](LICENSE).
