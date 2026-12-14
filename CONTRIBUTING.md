# Contributing to Bunting Android SDK

## Prerequisites

- **JDK 21.** Every module sets `jvmToolchain(21)`, and the build doesn't download toolchains, so Gradle must find an installed JDK 21 (CI uses Temurin 21). The published libraries still compile to Java 17 bytecode.
- **Android SDK** with platform `android-36` and build tools `36.0.0` (`compileSdk = 36`; CI installs exactly these). Point Gradle at it with `ANDROID_HOME`, or with `sdk.dir` in `local.properties` (git-ignored). Android Studio sets this up for you.
- Nothing else: use the Gradle wrapper (`./gradlew`, Gradle 8.13), not a system Gradle.

Open the repository root in Android Studio, not `example/`: the example apps are modules of this build.

## Build and test gate

All contributions must pass the full build before review:

```bash
./gradlew build
```

It compiles and tests every module, including the Robolectric tests in `:bunting-android` and the included `bunting-codegen-gradle` build. CI (`.github/workflows/ci.yml`) also runs these, and you can run them on their own:

```bash
./gradlew :bunting:test --tests 'com.bunting.conformance.*'   # the conformance gate only
./gradlew -p bunting-codegen-gradle build                     # the codegen plugin build only
./gradlew :example:assembleDebug                              # demo app; proves the codegen plugin works in an app
./gradlew publishToMavenLocal                                 # publishing dry run, no signing keys needed
./gradlew -p bunting-codegen-gradle publishToMavenLocal
```

No pull request will be merged with build errors or failing tests.

## Conformance bundle

`bunting/src/test/resources/conformance/` is a vendored copy of the admin's conformance bundle, and the conformance tests are the contract gate: they prove this SDK decodes configs, evaluates flags, buckets devices, computes fingerprints, verifies signatures and reads bootstrap documents exactly like the admin's reference implementation. The bundle version is pinned in `BuildInfo.CONFORMANCE_BUNDLE_VERSION` (`bunting/src/main/kotlin/com/bunting/BuildInfo.kt`) and asserted again in `bunting/src/test/kotlin/com/bunting/BuildSmokeTest.kt`.

- **Never edit the vectors**, not even to make a test pass. A failing case means this SDK and the reference disagree: fix the implementation, or change the contract in the admin through [Changing the Wire Contract](https://benjaminbriggs.github.io/Bunting-Documentation/latest/contributing/changing-the-contract/).
- **To move to a new bundle**, re-sync the whole directory from the admin's committed bundle rather than copying single files (copying the working tree would pick up uncommitted edits and the admin's ignored private test key). With the admin checked out next to this repository as `bunting-admin`, at the commit to vendor (normally an up-to-date `main`):

  ```bash
  git -C ../bunting-admin archive -o "${TMPDIR:-/tmp}/conformance.tar" HEAD conformance && rm -rf bunting/src/test/resources/conformance && mkdir bunting/src/test/resources/conformance && tar -xf "${TMPDIR:-/tmp}/conformance.tar" --strip-components=1 -C bunting/src/test/resources/conformance
  ```

  Then update the version in `BuildInfo.kt` and `BuildSmokeTest.kt`, and run `./gradlew build`. The full procedure, including the compatibility matrix on the docs site, is in [Vendor the bundle into each SDK](https://benjaminbriggs.github.io/Bunting-Documentation/latest/contributing/changing-the-contract/#5-vendor-the-bundle-into-each-sdk).

## Pull requests

Work on a branch and open a pull request against `main`. The template asks for:

- **What changed**, and why.
- **Docs**: a link to the companion docs pull request, or **No docs needed** with the reason (see below).
- **Checks**: `./gradlew build` passes, and `CHANGELOG.md` is updated for user-facing changes.

The CI and **Docs gate** checks must pass before merge.

## Documentation

Product documentation lives on the [docs site](https://benjaminbriggs.github.io/Bunting-Documentation/latest/), not in this repository. When a change is user-facing (an API, a default, a behavior, an error message, anything someone using Bunting could notice), it needs a pull request in [Bunting-Documentation](https://github.com/BenjaminBriggs/Bunting-Documentation) too:

1. Find the page to update with [Which page to update](https://benjaminbriggs.github.io/Bunting-Documentation/latest/contributing/writing-docs/#which-page-to-update), and follow [Writing Docs](https://benjaminbriggs.github.io/Bunting-Documentation/latest/contributing/writing-docs/) for the workflow and style.
2. Link the docs pull request from this one's **Docs** section, and this one from the docs pull request by its full URL.
3. The **Docs gate** check enforces this, and fact-checks the docs against this repository (Maven coordinates and versions, the Gradle plugin id, minSdk, the conformance bundle version, and every link to the site). Run the same check locally, with the docs checked out next to this repository as `bunting-documentation`:

   ```bash
   python3 ../bunting-documentation/scripts/check_facts.py --docs ../bunting-documentation --android . --scope android
   ```

Don't restate product facts in this repository's README, KDoc or other files; link to the docs page with an absolute `/latest/` URL instead.

## Changelog

[`CHANGELOG.md`](CHANGELOG.md) follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Add an entry under `[Unreleased]` for every user-facing change, in the matching section (`Added`, `Changed`, `Fixed` or `Known issues`). Start the entry with `**BREAKING**:` when existing apps must change code or will behave differently. Write it for someone upgrading the SDK, not as a commit message.

## Code style

- Keep the pure-JVM modules pure: `:bunting`, `:bunting-verify` and `:bunting-cli` depend only on kotlinx-serialization and coroutines. Anything that touches `android.*` belongs in `:bunting-android` or above.
- `bool == false` rather than `!bool`.
- Libraries log through `java.util.logging`, never `println`; the CLI's console output is the exception.
- Match the surrounding file's naming and comment density.

## Releasing

Releases are cut by tagging `v<VERSION_NAME>`; the libraries go to Maven Central, the codegen plugin to the Gradle Plugin Portal, and `bunting-cli` to the GitHub release. The steps and one-time setup are in [docs/releasing.md](docs/releasing.md).
