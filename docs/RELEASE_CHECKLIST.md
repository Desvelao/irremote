# Release checklist

1. `make check` passes: unit tests and lint with 0 errors.
2. Move the `[Unreleased]` entries of `CHANGELOG.md` under a new `## [x.y.z] - date` heading and leave
   `[Unreleased]` empty (see `AGENTS.md`).
3. Run the manual checks in `docs/HARDWARE_TEST_PLAN.md` on at least one phone with an IR emitter, and update
   `docs/PROGRESS.md` with the results (LG TV first).
4. Release build: `make release` needs signing (`release.jks` and `keystore.properties`, never committed, never
   regenerated). The release build uses R8 with resource shrinking; it was built once with a temporary key and
   succeeded, but the installed release APK has not been run.
5. Install the debug build over an older one (database upgrade) and the release build on a clean phone.
6. Tag the version; the release workflow builds on GitHub's runner and publishes the changelog section.

Known gaps to state in the release notes: no learning, no USB/Wi-Fi/Bluetooth transmitters, no air-conditioner
profiles, bundled codes come from published tables.
