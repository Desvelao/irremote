# IrRemote

Native Android app (Kotlin, Jetpack Compose, Material 3). Everything builds inside Docker; nothing but Docker
(and `make`) is needed on the host.

## What it does

- Controls TVs and other IR devices from the phone's own IR emitter (many phones have none; the app says so).
- Bundled profiles: TVs (LG, Samsung, Sony, Philips), audio, projectors and Blu-ray players, a setup wizard that tests codes on your device, rooms, favorites,
  scenes with delays, a custom remote designer, a favorites widget, launcher shortcuts, and backup/restore.
- Learning from a physical remote and external transmitters (USB, Wi-Fi hub, Bluetooth) need hardware the app does
  not support yet: see `docs/HARDWARE_REQUIREMENTS.md`.
- Advanced tools (Settings) exposes the IR engine: raw editor, protocol tests, transmission log, JSON import/export.

## Screenshots

Release build on an Android 16 emulator (no IR emitter, so the Home screen reports it).

| Home | Remotes | Remote |
|---|---|---|
| <img src="docs/screenshots/01-home.png" width="240" alt="Home with remotes grouped by room and the IR emitter status"> | <img src="docs/screenshots/02-remotes.png" width="240" alt="List of remotes with room filters"> | <img src="docs/screenshots/03-remote.png" width="240" alt="TV remote built from the LG profile"> |

| Scenes | Favorites | Dark theme |
|---|---|---|
| <img src="docs/screenshots/04-scenes.png" width="240" alt="Scenes with run, edit, favorite and delete actions"> | <img src="docs/screenshots/05-favorites.png" width="240" alt="Favorite remotes, scenes and commands"> | <img src="docs/screenshots/06-remote-dark.png" width="240" alt="The remote screen in the dark theme"> |

## Documentation

- `PLAN.md`: product spec and roadmap
- `docs/ARCHITECTURE.md`: packages, data model, Android IR limits
- `docs/APP_STANDARDS.md`: settings, theme and visual style rules
- `docs/PROGRESS.md`: what is done per phase
- `docs/HARDWARE_REQUIREMENTS.md`: what external hardware support needs
- `docs/HARDWARE_TEST_PLAN.md`: manual checks on real phones and devices
- `docs/RELEASE_CHECKLIST.md`: steps before tagging a release

## Commands

```bash
make image      # build the dev image (once, and after Dockerfile changes)
make check      # unit tests and lint
make dev        # debug APK in dist/<app>-<version>-<yyyymmddhhmm>.apk (versionName `<version>-YYYYMMDDHHmm`, versionCode `yyMMddHH`)
make install    # install on a device/emulator
make release    # signed APK and AAB (needs signing, see below)
make help       # every target
```

Without `make`: `docker compose run --rm dev ./gradlew :core:test testDebugUnitTest lint`.
CI runs the same targets with `RUN=` (no Docker wrapper).

## App parameters

The name, id and URL are build parameters. Precedence: `-P` Gradle property, then environment variable, then the
tracked `app.properties`, then the default in `app/build.gradle.kts`.

| Parameter | `app.properties` |
|---|---|
| `APP_NAME` | `IrRemote` |
| `APP_ID` | `io.github.desvelao.irremote` |
| `APP_URL` | `https://github.com/Desvelao/irremote` |
| `APP_VERSION_NAME` / `APP_VERSION_CODE` | not set (the release workflow sets them; defaults `0.1.0` / `1`) |

```bash
APP_NAME="My App" APP_ID=com.example.myapp make dev
```

`make dev` and `make install` set their own version: `<version>-<stamp>`, where the version is `APP_VERSION_NAME` or
else the latest release in `CHANGELOG.md`. The version code comes from the stamp, so `APP_VERSION_CODE` is ignored.

## Release signing

Create a keystore inside the container (kept out of git) and `keystore.properties`:

```bash
docker compose run --rm dev bash -c '
  PW=$(head -c 24 /dev/urandom | base64 | tr -dc A-Za-z0-9 | head -c 24)
  keytool -genkeypair -keystore release.jks -alias release -keyalg RSA -keysize 4096 -validity 10000 \
    -dname "CN=Release" -storepass "$PW" -keypass "$PW"
  printf "storeFile=release.jks\nstorePassword=%s\nkeyAlias=release\nkeyPassword=%s\n" "$PW" "$PW" > keystore.properties'
```

Or pass `SIGNING_KEYSTORE`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD` as environment
variables. A release build without signing details fails on purpose. Back up the keystore: losing it means you
cannot update an installed app.

## Releases

`.github/workflows/release.yml` tests, signs and builds the app on GitHub and publishes a GitHub Release.

1. Add repository secrets: `SIGNING_KEYSTORE_BASE64` (`base64 -w0 release.jks`), `SIGNING_STORE_PASSWORD`,
   `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`.
2. Move the `Unreleased` entries in `CHANGELOG.md` under a new `## [x.y.z] - date` heading.
3. Tag and push: `git tag v1.2.3 && git push origin v1.2.3`. Pre-release tags (`v1.2.3-rc.1`, `-beta.N`, `-alpha.N`)
   create a GitHub pre-release.

Release tags use `versionCode = major*10000 + minor*100 + patch` and `versionName` `1.2.3+<sha>`.
