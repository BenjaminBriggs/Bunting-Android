# Bunting Android SDK — AI Assistant Guide

Kotlin counterpart to `bunting-sdk-swift`: fetches a signed `config.json`, verifies a
detached RS256 JWS offline, caches it, and evaluates all flags locally.

**See [README.md](README.md) for the overview, https://benjaminbriggs.github.io/Bunting-Documentation/latest/developers/android/installation/ for usage, and https://benjaminbriggs.github.io/Bunting-Documentation/latest/developers/android/differences/ for the documented differences from Swift.**

## Source tree

```
bunting-verify/        # Detached-JWS RS256 verification (⇄ Swift BuntingVerify)
bunting/               # Pure-JVM core (⇄ Swift Sources/Bunting)
  com/bunting/model/       # Config artifact models + ArtifactDecoder (v1 wire contract: tolerant, typed)
  com/bunting/evaluation/  # Bucketing, conditions, evaluator, fingerprint, memoization, ContextProvider seam
  com/bunting/storage/     # BootstrapConfig, Http, ConfigStore, KeyValueStore, OverridesStore
  com/bunting/identity/    # Per-install UUID
  com/bunting/             # BuntingClient + object Bunting facade, StateFlow, events
  src/test/resources/conformance/  # Vendored cross-language vectors — THE contract gate
bunting-cli/           # JVM CLI: fetch / verify / decode (⇄ Swift bunting-cli)
bunting-android/       # AGP binding: configure(context), AndroidContextProvider, assets, foreground refresh
bunting-debug/         # Compose Info/Debug screens over the FlagInfo presenter
bunting-codegen-gradle/  # Included build: io.github.benjaminbriggs.bunting.codegen Gradle plugin (⇄ Swift codegen plugin)
example/               # Compose demo app consuming everything above
```

## Dev commands

```bash
./gradlew build                       # everything, incl. the included codegen build
./gradlew :bunting:test --tests 'com.bunting.conformance.*'   # conformance gate
./gradlew :example:assembleDebug      # demo app (also proves codegen integration)
```

## Documentation

Product documentation lives on the docs site, not in this repository: https://benjaminbriggs.github.io/Bunting-Documentation/latest/ (source: https://github.com/BenjaminBriggs/Bunting-Documentation, usually checked out at `../bunting-documentation`). It is the single source of truth for the wire contract, the bootstrap file, and every SDK guide (installation, reading flags, codegen, debugging, advanced use, differences from Swift). Don't restate those facts here, in READMEs or in code comments; link to the page with an absolute `/latest/` URL instead. Never link out of this repository with a relative path (`../docs/...`).

This repository keeps only this file, `README.md` (front door), `CHANGELOG.md`, `CONTRIBUTING.md`, `SECURITY.md`, `docs/releasing.md`, and the `example-local` README.

When a change is user-facing (anything someone using or running Bunting could notice), update the docs in the same piece of work:

1. Find the page to update in https://benjaminbriggs.github.io/Bunting-Documentation/latest/contributing/writing-docs/#which-page-to-update.
2. Open a pull request in Bunting-Documentation and link it in this pull request's **Docs** section; link this pull request from the docs one. If nobody could notice the change, tick **No docs needed** and say why.
3. The **Docs gate** check enforces this and fact-checks the docs against this repository (Maven coordinates and versions, the Gradle plugin id, minSdk, the conformance bundle version, and every link to the site). Run the same check locally: `python3 ../bunting-documentation/scripts/check_facts.py --docs ../bunting-documentation --android . --scope android`.

## Key conventions

**Conformance is the contract.** The vendored bundle (version pinned in
`BuildInfo.CONFORMANCE_BUNDLE_VERSION`) must stay green; never edit vectors to make
tests pass. Re-sync from the admin's committed bundle instead, as `CONTRIBUTING.md`
"Conformance bundle" shows.

**The wire contract** (decoding, evaluation, bucketing, the fingerprint and the
signature) is defined in [Config Artifact](https://benjaminbriggs.github.io/Bunting-Documentation/latest/reference/config-artifact/) and
[Config Fingerprint](https://benjaminbriggs.github.io/Bunting-Documentation/latest/reference/config-fingerprint/), and pinned by the
conformance bundle. `ArtifactDecoder` mirrors the admin's `src/lib/artifact-decoder.ts`.
Change any of it only through [Changing the Wire Contract](https://benjaminbriggs.github.io/Bunting-Documentation/latest/contributing/changing-the-contract/).
Android-specific pitfalls: Java's `UUID.toString()` is lowercase, so uppercase it before
bucketing; keep verify, then decode, then cache, with the signature written before the
config; `FlagEvaluator.resolve` produces the value and the fingerprint path in one pass, so
they can't disagree.

**Synchronous flag reads.** Accessors read an `AtomicReference` snapshot and take a
short `synchronized(lock)` only around the memoization cache, so they are callable from
any thread and never wait on I/O; only `refresh()`, `resetIdentity()`,
`awaitInitialLoad()` suspend.

**Pure-JVM core stays pure.** `:bunting`/`:bunting-verify`/`:bunting-cli` depend only on
kotlinx-serialization + coroutines; anything touching `android.*` lives in
`:bunting-android` (Robolectric-tested) or above.

**Codegen never fails the build over seed content** — missing/invalid seed emits a
fallback file; a flag the reference decoder would skip (C1, values read per C2 in
`WireContract`, mirroring `bunting-admin/src/lib/artifact-decoder.ts`) gets no accessor
and a warning. The one hard error is two keys mapping to the same Kotlin identifier.
Generated accessors go through the default-returning `Bunting.bool(...)` facade, never
`Bunting.instance` (which throws before `configure`).
Generated dirs register on the **java** source set (`sources.kotlin` did not feed
compileKotlin on AGP 8.9; the java wiring is kept on later AGP versions as the
known-good path).

**Style**: `bool == false` over `!bool`; libraries log via `java.util.logging`, never
`println` (CLI output is the exception). Unit tests run once against the debug variant
in AGP modules.

**Publishing**: one version (`VERSION_NAME` in `gradle.properties`, also read by the
codegen build). Libraries go to Maven Central as `io.github.benjaminbriggs:<module>` via
`com.vanniktech.maven.publish` 0.35.0 (0.36+ needs Gradle 9); the plugin goes to the
Plugin Portal by the manual `publish-plugin.yml`, only after the libraries are on
Central. Signing is only required when `mavenCentralUsername` is set, so
`publishToMavenLocal` needs no keys. See `docs/releasing.md`.

**Repo policy**: changes reach `main` through pull requests. Work on a branch and open a
pull request against `main`; CI (`.github/workflows/ci.yml`) must pass, and `./gradlew build`
should be green locally before you push. A user-facing change also needs the docs pull
request described under Documentation, which the **Docs gate** check enforces. Add a
`CHANGELOG.md` entry under `[Unreleased]` for user-facing changes. See
[CONTRIBUTING.md](CONTRIBUTING.md).
