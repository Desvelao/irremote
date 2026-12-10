# Architecture

Native Android app (Kotlin, Compose, Material 3). Clean Architecture with MVVM. See `PLAN.md` for the product spec.

## Modules and packages

```
core/   pure Kotlin/JVM, no Android. Domain rules, tested with JUnit.
  model/     Device, HomeRoom, RemoteProfile, IrCommand, IrSignal (RawSignal | ProtocolSignal), LearnedSignal,
             IrLimits + validation
  ir/        IrTransmitter, IrReceiver, IrSender (validation, repeats, logging), TransmitterCatalog
             (SelectedTransmitter), protocol registry; ir/protocols: NEC, NEC extended, Samsung, Sony, RC5, RC6,
             Panasonic, JVC, Pioneer, Mitsubishi (encoder + decoder each)
  profiles/  BundledProfiles (TV, audio, projector, media player), ProfileSearch, CodeTesting
  learning/  CaptureAnalyzer (capture -> raw + protocol identification)
  advanced/  scenes, macros (MacroRunner), custom buttons, favorites, BackupJson
  dev/       Json, ProfileJson, RawText, ProtocolTester (Advanced tools)
app/    Android application (namespace app.ir_remote)
  data/database/     Room (v2): entities, DAOs, mappers, MIGRATION_1_2. Schema exported to app/schemas/
  data/preferences/  DataStore settings (theme, developer mode, chosen transmitter)
  data/repository/   Profile, Device, Advanced, Learning, Backup repositories and MacroExecutor
  hardware/          BuiltInIrTransmitter/Detector, TransmitterSelector, UsbDiscovery, NoIrReceiver, log store
  widget/            favorites widget, shortcut sync, ShortcutActivity
  ui/                theme, components, navigation, home, remotes, devicesetup, learn, scenes, favorites,
                     designer, hardware, developer, settings
```

The IR core never depends on Compose or Android UI classes. Hardware is always behind an interface
(`IrTransmitter`, `IrReceiver`); no implementation may simulate success when hardware is missing. All sending goes
through `IrSender`; scenes, custom buttons, widgets and shortcuts go through `MacroExecutor`, which uses it.

## Data model

Relational tables, no single JSON blob: `rooms`, `profiles`, `devices`, `commands`, `learned_signals`, `favorites`,
`scenes`, `custom_buttons`, `macro_steps`. A command is either `raw` (frequency + timings) or `protocol` (protocol,
address, command, bit length). Command rows are keyed `profileId:commandId`. Timings are stored as comma-separated
microseconds (`TimingsCodec`). Raw timings of learned signals are always kept, decoded or not. Bundled profiles are
copied into the database on first use. Schema changes need a version bump and a real `Migration` (never
destructive); `MigrationSchemaTest` compares the migration SQL with the exported schema.

## Visual style

Style "A · Material You Soft" (see `docs/APP_STANDARDS.md`). Styles plug in through `AppStyle`; Advanced tools screens
use `DeveloperTheme`, which can later point to a flat, monospace "Technical Minimal" style without touching screens.

## Android and hardware limits

- `ConsumerIrManager` only **transmits**. It cannot receive, so IR learning needs external hardware (USB receiver,
  learning hub). Learning must never be simulated.
- Many phones have **no IR emitter** (`hasIrEmitter()` is false; emulators never have one). The app installs anyway
  (`android.hardware.consumerir` is not required) and says so on Home.
- The emitter reports its supported carrier ranges; raw replay depends on them.
- IR is one-way: the app cannot know the device state or that a command was received.
- Toggle bits (RC5/RC6) are always sent as 0; air-conditioner protocols need a device-state model that does not exist yet.
