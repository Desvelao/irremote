# Development progress

## Phase 1 - Project foundation

Done:
- Project builds in Docker (`make check`, `make dev`, `make install`).
- Style A theme (colours, Figtree font, shapes), shared components, bottom navigation with the five destinations.
- Core domain models and IR hardware abstractions with unit tests (signal validation, protocol registry).
- Room database v1 (entities, DAOs, mappers) with exported schema; mapper unit tests.
- DataStore settings: theme mode (System / Light / Dark); Settings screen with About dialog (tappable link); language selector (System, English, Spanish, German, French, Italian).
- Home shows the real built-in IR emitter status and carrier ranges (read-only detection).

Remaining / known limits:
- Room has no instrumented test yet (needs a device/emulator run); only the mappers are unit-tested.
- No repositories or use cases yet: screens do not read the database. They arrive with Phase 3.
- Language selector is not implemented: only English ships (see `docs/APP_STANDARDS.md`).
- My Remotes, Scenes and Favorites are placeholders.
- No IR transmission, protocols or learning (Phase 2 and later). The emulator has no IR emitter, so the emitter
  detection could only be checked on the "not available" path.

## Phase 2 - IR transmission engine

Done:
- `IrProtocol` has an encoder and a decoder. Protocols: NEC, NEC extended, Samsung, Sony SIRC (12/15/20 bit), RC5, RC6 (mode 0), Panasonic/Kaseikyo, JVC, Pioneer, Mitsubishi. Each has unit tests (round trips, a spec frame check for NEC and Sony, rejection of corrupted frames and wrong carriers).
- `defaultProtocolRegistry()` lists them all.
- `IrSender` validates signals and carrier ranges, resolves protocols, appends repeats (max 5, 40 ms gap), refuses when there is no hardware, and writes one `TransmitLogEntry` per attempt.
- `BuiltInIrTransmitter` sends through `ConsumerIrManager`; errors become `Failed`, never a fake success.
- Home has a "Test transmit" action and shows the last transmissions (in-memory log, newest first).

Remaining / known limits:
- Daikin and other air-conditioner protocols are not implemented: they send the whole device state, which `ProtocolSignal` (address + command) cannot hold. They need a state model first.
- Timings come from the published protocol specs, not from captured remotes. Pioneer (NEC framing at 40 kHz) and Mitsubishi in particular need checking against real devices. Nothing has been tested on a phone with an IR emitter.
- RC5/RC6 always send toggle bit 0.
- The transmission log is in memory only; persisting it needs a Room migration.
- A plain NEC frame is not decoded as NEC extended (their address rules are disjoint), but NEC and Pioneer share framing and differ only by carrier, so decoding relies on the reported carrier.

## Phase 3 - Remote database and device setup

Done:
- Bundled TV profiles (LG NEC 0x04, Samsung, Sony SIRC12, Philips RC5) plus audio (LG sound bar, Sony receiver), projectors (Epson, Optoma) and Blu-ray players (LG, Sony) from IRDB, copied into the Room database on first use and when a bundled version increases. Profile search, manufacturer lists and the candidate-testing state machine live in `core/profiles` with tests.
- Command rows are now keyed by profile and command id (`profileId:commandId`), because several profiles define the same command id. No schema change; the mapper strips the prefix.
- Add-remote wizard (category, manufacturer or unknown, code test with "did it react?", name and model), saved remotes list, and a TV remote screen driven by the profile.

Remaining / known limits:
- Air conditioners: no profiles, because AC protocols need a device-state model (see Phase 2 limits). The wizard offers the category but lists no manufacturers; a generic device can be created.
- Codes come from published tables, not captures. LG is the one meant to be tested on a real TV; record the result here: (not tested yet). The audio, projector and Blu-ray profiles (IRDB tables) are also untested on hardware. Fan, set-top box and generic still have no bundled profiles.
- Holding a volume/channel key does not repeat; each tap sends one frame.
- Generic devices have no commands until Phase 4 (learning) or Phase 5 (manual editor).
- No import/export of profiles, no room selection in the wizard, no model-level profile matching yet.
- Seeding and the repositories are unit-tested with a fake DAO; there is no instrumented Room test.

## Phase 4 - IR learning

Done (hardware-independent):
- `CaptureAnalyzer` (core): turns a capture into a replayable raw signal, tries every registered protocol, keeps raw data when the protocol is unknown, flags an assumed carrier, rejects unusable captures. Unit tested.
- `LearningRepository`: saves the raw capture in `learned_signals` and adds the command to the device's own `custom_<deviceId>` profile (bundled profiles are copied, never edited). Learned commands replay the exact captured timings.
- Learn screen (from a remote) and learned commands section on the remote screen.
- `IrReceiver` is bound to `NoIrReceiver`, which is never available and never reports a capture.

Remaining / known limits:
- **No receiver hardware is integrated**, so capture has never run end to end. Integrating a USB or hub receiver means providing an `IrReceiver` implementation and replacing the binding in `ReceiverModule`.
- Protocol identification only knows the Phase 2 protocols; partial matches are not reported.
- Learned commands cannot be renamed, deleted or reordered yet.
- No unit test for `LearningRepository` or `LearnViewModel`.

## Phase 5 - Advanced tools (formerly Developer Mode)

Done:
- Settings switch (off by default) that reveals "Open advanced tools". The tools use `DeveloperTheme`.
- Dashboard (hardware, transmitter, carriers, last transmission, errors, protocols, version), raw editor (validation, pulse preview, send, copy as JSON), protocol editor (per-protocol fields, generated timings), capture monitor, transmission monitor, import/export, protocol tests.
- Core (`core/dev`, unit tested): JSON reader/writer, versioned profile and command JSON (`schema` 1, data only, signals validated, imported profiles stored as `imported_<id>` copies), raw timing text parser and preview, `ProtocolTester` with two stored vectors (NEC, Sony) derived from the specs plus round trips, capture comparison.
- Safety: manual and imported signals need a confirmation dialog; `IrSender` still enforces the length and frequency limits.

Remaining / known limits:
- The capture monitor cannot show live captures (no receiver); it analyses timings the user pastes, labelled as manual.
- The raw editor has no separate leading/trailing pulse fields. Profiles can be created and filled from the Profiles section (Add to profile); it was not run on a device.
- Export copies to the clipboard; there is no file picker. Learned signals and device configurations are not exported, only profiles and single commands.
- Only NEC and Sony have stored vectors; the other protocols are covered by round trips and their own unit tests.
- The developer screens have no UI tests and were not run on a device.

## Phase 6 - Advanced features

Done:
- Database v2 (real `MIGRATION_1_2`, schema `2.json` committed): favorites, scenes, custom buttons and macro steps. `MigrationSchemaTest` checks the migration SQL against the exported schema.
- Core (`core/advanced`, tested): `MacroRunner` (ordered steps, delays, repeats, reports every failure, limits: 50 steps, 10 s per delay, 60 s total, 5 repeats), `BackupJson` (versioned, validated, data only).
- Rooms (create, delete, assign, filter, rename remotes), Favorites tab, Scenes tab with editor and Stop, Custom remote designer (buttons, macros, reorder, duplicate button, duplicate remote with layout), Settings backup/restore through the system file picker.
- Widget (`FavoritesWidget`, four favorite commands/scenes; commands are sent from a receiver, scenes open an invisible activity so they can run longer) and dynamic launcher shortcuts for two scenes and two remotes, kept in sync by `ShortcutSync`.

Remaining / known limits:
- **Not run on a device**: widget, shortcuts, the file pickers and all new screens have only been compiled and unit-tested at the data layer.
- No Quick Settings tile. The Home tab still only shows emitter status and the test transmit; it does not list favorites, recent remotes or rooms yet.
- The designer is form-based (move up/down, width 1-3, colour and icon chips), not drag and drop or free resize. Icons are text glyphs, not a drawable set. Custom buttons are shown inside the remote screen, not as a standalone remote.
- Shortcuts need Android 7.1+ (the app's minimum is 8). Widget scene buttons start a short-lived screen.
- Restore merges by id; a restored learned signal needs its profile in the same backup. No cloud backup.
- Scene and button editors do not have UI tests; macro execution is tested with fakes only.

## Phase 7 - External hardware

Done (hardware-independent):
- `SelectedTransmitter` / `TransmitterEntry` (core, tested): the engine sends through the user's chosen transmitter, falls back to the built-in emitter if the choice disappears, and fails honestly when there is none.
- `TransmitterSelector` with a Hilt `@IntoSet` multibinding and a stored choice; Settings → Hardware screen (transmitters, in-use choice, unsupported external sections, read-only list of attached USB devices with vendor/product ids); the Advanced tools dashboard shows the selected transmitter.
- `docs/HARDWARE_REQUIREMENTS.md`: what to provide and how a driver plugs in.

**Not implemented, needs input (no hardware model was available):**
- USB-C IR transmitter driver: needs product name, vendor/product ids, protocol or captured exchange, a unit.
- Wi-Fi IR hub driver and discovery: needs model, local API documentation, pairing method.
- Bluetooth IR driver and discovery: needs model, BLE/classic, GATT ids or SPP details, payload format.
- External receivers (also Phase 4 learning): needs the capture frame format.
Full list: `docs/HARDWARE_REQUIREMENTS.md`.

Known limits:
- Only the built-in emitter can be selected. The Hardware screen was compiled and the selection logic unit-tested, but not run on a device.

## Phase 8 - Polish and release

Done:
- Release build verified (R8 and resource shrinking, APK and AAB) with a temporary signing key that was deleted afterwards. The release APK has not been installed or run.
- Home: quick access to remotes (favorites, by room) and Add remote; screen titles are headings for screen readers (`ScreenTitle`); lint warnings fixed (count strings reworded, KTX); touch targets of all new buttons are at least 48 dp.
- Docs: README overview, ARCHITECTURE refreshed for phases 2-7, `docs/HARDWARE_TEST_PLAN.md` (manual checks), `docs/RELEASE_CHECKLIST.md`.
- Automated tests: core protocol, sender, profile, learning, macro, backup and dev-tool tests; app mapper, seeding, advanced repository and migration-schema tests.

Remaining / needs a person or hardware:
- **Hardware compatibility testing has not been done** (no run on a phone with an IR emitter, no LG TV test). Follow `docs/HARDWARE_TEST_PLAN.md`.
- No Compose UI tests or instrumented Room migration test; no TalkBack or large-font pass on a device; no performance profiling (queries are small; `observeButtons` and scenes re-read the whole step table on any change).
- Home has no "recently used" list (needs usage tracking).
- Known limits listed in earlier phases still apply: no learning, no external transmitters, no air-conditioner profiles, no Quick Settings tile.
- Release not tagged; see `docs/RELEASE_CHECKLIST.md`.
