Universal IR Remote Control for Android
Product Specification and Implementation Plan

Project type: Native Android application
Platform: Android
Primary language: Kotlin
UI framework: Jetpack Compose
Architecture: MVVM + Clean Architecture
Project status: New project
Primary objective: Build a universal infrared remote control application capable of controlling TVs, air conditioners, audio systems, projectors and other IR-controlled devices.

1. Project Vision

Build a powerful, extensible and user-friendly Android application that allows users to replace their physical infrared remote controls.

The application should support:

Controlling different household appliances using infrared.
Discovering and configuring devices through an IR code database.
Automatically testing compatible remote codes.
Learning IR commands from existing physical remote controls.
Creating custom remotes for unknown or unsupported devices.
Inspecting, defining, editing and transmitting IR codes through a dedicated Developer/Debug Mode.
Supporting multiple IR transmission hardware options.
Working offline whenever possible.

The application should be designed as a universal IR platform rather than a collection of hardcoded remote interfaces.

2. Supported Devices

The application should support the following categories:

2.1 Television
Samsung
LG
Sony
Philips
Panasonic
Hisense
TCL
Xiaomi
Sharp
Toshiba
Other manufacturers

Supported commands:

Power
Volume up/down
Mute
Channel up/down
Numeric keypad
Navigation arrows
OK/Enter
Back
Home
Menu
Input/source selection
Play/pause
Rewind/forward
Custom buttons
2.2 Air Conditioners

Support manufacturers such as:

Daikin
Mitsubishi
LG
Samsung
Panasonic
Fujitsu
Toshiba
Hisense
Haier
Midea
Gree
Carrier
Other manufacturers

Supported functions:

Temperature adjustment
Cool mode
Heat mode
Dry mode
Fan mode
Auto mode
Fan speed
Vertical swing
Horizontal swing
Sleep
Turbo
Eco
Timer
Display/LED control

Important: AC remotes frequently transmit complete device-state messages rather than individual button commands.

The application must maintain an AC state model and generate complete IR messages based on the desired configuration.

2.3 Other Appliances

Support:

Soundbars
Audio receivers
DVD/Blu-ray players
Projectors
Fans
Set-top boxes
Satellite receivers
Media players
Other IR-controlled appliances

The architecture must allow new categories to be added without changing the core IR engine.

3. IR Hardware Compatibility

Create an abstraction layer called IrTransmitter.

All transmission implementations must use this interface.

Initial implementations:

3.1 Built-in IR

Use Android's ConsumerIrManager.

Requirements:

Detect IR emitter availability.
Retrieve supported carrier frequencies.
Transmit supported IR patterns.
Handle unsupported hardware gracefully.
Display hardware compatibility information.

Do not assume that every Android phone has an IR emitter.

3.2 USB-C IR Transmitters

Design an adapter architecture for compatible USB-C IR transmitters.

Requirements:

Device detection.
USB permission handling.
Hardware-specific drivers.
Transmission capability.
Connection status.

Implement this as an optional extension, not a dependency of the MVP.

3.3 Wi-Fi IR Hubs

Design an adapter architecture for network-connected IR hubs.

Requirements:

Discover compatible hubs.
Configure connection details.
Send commands over supported network protocols.
Support local-network operation.
Display connection status.

Implement generic infrastructure first. Add specific hardware integrations through separate adapters.

3.4 Bluetooth IR Transmitters

Design an optional Bluetooth hardware adapter.

Requirements:

Device discovery.
Pairing.
Connection management.
Transmission support.
4. Core Architecture

Use Clean Architecture with clear separation between:

Presentation
Domain
Data
Hardware

Suggested package structure:

text
com.example.universalremote/
|
+-- app/
|
+-- core/
|   +-- common/
|   +-- database/
|   +-- logging/
|   +-- preferences/
|   +-- serialization/
|
+-- domain/
|   +-- model/
|   +-- repository/
|   +-- usecase/
|
+-- data/
|   +-- database/
|   +-- repository/
|   +-- remote/
|   +-- importer/
|
+-- ir/
|   +-- core/
|   +-- transmitter/
|   +-- receiver/
|   +-- decoder/
|   +-- encoder/
|   +-- protocol/
|   +-- learning/
|   +-- debugging/
|
+-- devices/
|   +-- tv/
|   +-- airconditioner/
|   +-- audio/
|   +-- projector/
|   +-- generic/
|
+-- features/
|   +-- home/
|   +-- remotes/
|   +-- device_setup/
|   +-- ir_learning/
|   +-- developer_mode/
|   +-- scenes/
|   +-- favorites/
|   +-- settings/
|
+-- ui/
|   +-- components/
|   +-- theme/
|   +-- navigation/
|
+-- hardware/
    +-- builtin/
    +-- usb/
    +-- wifi/
    +-- bluetooth/


The IR core must not depend on Jetpack Compose or Android UI classes.

5. Main Application Navigation

Implement five main navigation destinations:

Home
My Remotes
Scenes
Favorites
Settings

Developer Mode and IR Learning should be accessible from the appropriate device configuration and settings screens.

6. Home Screen

Display:

Saved devices.
Device categories.
Recently used remotes.
Favorite devices.
Quick access to device controls.
Add device button.
Hardware availability status.

Allow users to organize devices into rooms:

Living room
Bedroom
Kitchen
Office
Custom rooms

Allow custom device names and icons.

7. Device Setup Wizard

Implement a guided setup process.

Steps:

Select device category.
Select manufacturer.
Select model, if known.
Search the local IR database.
Present compatible remote profiles.
Test candidate IR configurations.
Ask the user whether the command worked.
Save the selected configuration.

Provide an alternative path:

Unknown device / Unknown manufacturer

This path must allow users to:

Learn commands from the physical remote.
Create a generic remote.
Import an IR profile.
Define commands manually in Developer Mode.

The user must not be forced to select a known manufacturer.

8. IR Database

Build a local database of IR remote profiles.

Each profile should include:

Unique ID.
Device category.
Manufacturer.
Model.
Protocol.
Carrier frequency.
Command definitions.
Device metadata.
Source.
Version.
User notes.

Support:

Multiple profiles per model.
Multiple protocols per manufacturer.
Unknown models.
User-created profiles.
Imported profiles.
Exported profiles.

The database must be available offline.

Design the data model to support future online database synchronization and community contributions.

Never assume that two devices from the same manufacturer use the same IR protocol.

9. IR Engine

Implement a protocol-independent IR engine.

Core capabilities:

Encode IR commands.
Decode supported protocols.
Transmit raw IR timings.
Store raw IR signals.
Receive IR signals when compatible hardware exists.
Identify protocols.
Preserve unknown signals.
Convert between supported representations.
Validate IR messages.
Manage carrier frequencies.
Manage transmission repeats and timing.

Use an extensible protocol registry.

Initially investigate and support common protocols such as:

NEC
NEC extended
Samsung
Sony SIRC
RC5
RC6
Panasonic/Kaseikyo
JVC
Pioneer
Mitsubishi
Daikin and other AC-specific protocols.

Do not assume all protocols are interchangeable.

Each protocol should have its own encoder and decoder implementation, supported by test vectors.

10. IR Learning Mode

This is a major application feature.

The purpose is to allow users to configure devices even when the manufacturer or model is unknown and no compatible profile exists in the database.

10.1 Learning Wizard

Provide a dedicated screen called:

Learn from Physical Remote

Workflow:

Select an existing device or create a new unknown device.
Connect or select compatible IR receiving hardware.
Ask the user to point the original remote toward the receiver.
Press a button on the physical remote.
Capture the received signal.
Analyze the signal.
Identify the protocol if possible.
Store the raw signal regardless of whether decoding succeeds.
Ask the user to assign a name to the command.
Allow testing the captured command.
Save it to the custom remote profile.

Example button names:

Power
Volume Up
Volume Down
Mute
Temperature Up
Temperature Down
Mode
Fan Speed
Custom Button 1
10.2 Signal Capture

Create an IR receiver abstraction:

kotlin
interface IrReceiver {
    suspend fun startCapture(): Flow<IrCaptureEvent>
    suspend fun stopCapture()
    fun isAvailable(): Boolean
}


The actual implementation must depend on compatible receiving hardware.

Important hardware limitation:

Android's standard ConsumerIrManager API supports transmission, not general-purpose IR reception.

Do not claim that every Android phone can learn IR signals.

Learning may require:

USB-C IR receiver hardware.
A compatible external IR learning device.
A Wi-Fi IR hub with learning functionality.
Other supported hardware adapters.
10.3 Signal Analysis

For each captured signal, store:

Raw timing sequence.
Carrier frequency, when measurable.
Protocol name, if detected.
Decoded address, if available.
Decoded command, if available.
Bit count.
Repeat information.
Capture timestamp.
Receiver hardware information.
Confidence or decoding status.

The raw capture must always be preserved.

If the decoder cannot identify the protocol, the signal should still be usable as a raw learned command if the transmitter supports its representation.

10.4 Unknown Protocols

Support a generic raw IR representation.

Example:

json
{
  "type": "raw",
  "frequencyHz": 38000,
  "timingsMicros": [9000, 4500, 560, 560, 560, 1690],
  "repeat": null
}


This is an illustrative schema, not a real captured remote command.

Allow users to:

Replay a learned signal.
Rename it.
Edit its metadata.
Duplicate it.
Delete it.
Assign it to a custom button.
Export it.

Do not silently discard signals that cannot be decoded.

10.5 Learning Air Conditioner Remotes

AC learning deserves special treatment.

An AC button may transmit a complete state representation.

The learning interface should allow users to capture several configurations:

Power on, cooling, 24°C.
Power on, heating, 22°C.
Power off.
Fan speed change.
Swing change.

When supported, attempt to identify state fields and protocol structure.

If decoding is incomplete, allow the user to store individual complete-state signals as named presets rather than pretending that individual button commands have been identified.

10.6 Learning Limitations

Display clear explanations:

Some signals may not be decodable.
Some remotes use unusual carrier frequencies.
Some protocols require specialized receiving hardware.
Raw signal replay depends on transmitter capabilities.
Toggle bits and dynamic checksums may require protocol-specific handling.
Learning an IR command does not necessarily reveal the actual state of the controlled device.
11. Developer / Debug Mode

Implement a dedicated Developer Mode for advanced users and developers.

It should be accessible through:

Settings → Developer Mode.

Optionally, provide an advanced-device configuration shortcut.

This mode must allow complete visibility into the IR engine.

11.1 Developer Dashboard

Display:

IR hardware availability.
Selected transmitter.
Supported carrier frequencies.
Last transmitted command.
Last captured signal.
Selected protocol.
Transmission status.
Error information.
IR engine version.
11.2 Manual IR Code Editor

Allow users to manually create IR commands.

Supported representations:

Protocol-based command.
Raw timing sequence.
Learned signal.
Imported command.

Fields:

Command name.
Protocol.
Carrier frequency.
Address.
Command value.
Bit length.
Repeat settings.
Raw timings.
Notes.

Provide validation before transmission.

11.3 IR Protocol Editor

Allow the developer to configure supported protocol parameters.

Examples:

NEC address.
NEC command.
Sony SIRC bit length.
Samsung command.
RC5 address and command.
Carrier frequency.
Repeat behavior.

Do not create a universal protocol editor that assumes all protocols have identical fields. Use protocol-specific forms.

11.4 Raw IR Editor

Provide an advanced editor for:

Carrier frequency in Hz.
Timing sequence in microseconds.
Repeat sequence.
Leading and trailing pulses.
Command metadata.

Include:

Syntax validation.
Timing validation.
Preview of the pulse sequence.
Save command.
Duplicate command.
Test transmission.
Export command.
11.5 IR Capture Monitor

Display received IR signals in real time.

For every capture, show:

Raw timing data.
Detected carrier frequency.
Protocol identification.
Decoded values.
Bit length.
Repeat frames.
Capture duration.
Decoder errors.

Provide copy-to-clipboard functionality.

11.6 Transmission Monitor

Log every transmission.

Fields:

Timestamp.
Device.
Command.
Protocol.
Frequency.
Number of timings.
Repeat count.
Transmitter.
Result.
Error details.
11.7 Protocol Testing

Allow developers to:

Test known protocol encoders.
Compare generated signals against stored test vectors.
Decode captured signals.
Validate checksums.
Inspect repeat frames.
Compare two IR captures.

Include automated unit tests for every supported protocol.

11.8 Import and Export

Support JSON export/import for:

Device profiles.
Commands.
Learned signals.
Custom remotes.
Complete device configurations.

Include schema versioning.

Never execute imported data as code.

11.9 Developer Mode Safety
Require explicit user action before transmitting manually edited signals.
Show a confirmation when transmitting imported or unverified commands.
Limit unusually long transmissions and prevent accidental continuous transmission.
Validate timing data and frequency values.
Keep diagnostic logs local by default.
12. Remote Control Interfaces

Create dedicated remote layouts for each category.

TV Remote

Include:

Power.
Navigation pad.
OK.
Volume.
Channels.
Number keypad.
Back.
Home.
Menu.
Input.
Playback controls.
AC Remote

Include:

Large temperature display.
Temperature up/down.
Mode selector.
Fan speed.
Swing.
Timer.
Sleep.
Eco.
Turbo.
Power.

Maintain an internal AC state model.

Generic Remote

Allow:

Custom button creation.
Button renaming.
Button repositioning.
Icon selection.
Button grouping.
Assignment of learned or manually defined IR commands.
13. Custom Remote Designer

Provide a visual editor.

Users should be able to:

Create a remote from scratch.
Add buttons.
Change labels.
Select icons.
Change colors.
Reorder buttons.
Resize buttons.
Assign commands.
Assign learned IR signals.
Duplicate layouts.
Export configurations.

Allow multiple commands to be associated with one button through macros.

14. Scenes and Macros

Implement a basic automation engine.

Example:

Scene: Watch TV

Send TV Power.
Send TV Input HDMI 1.
Send Soundbar Power.
Set Soundbar Input TV.

Allow delays between commands.

Important: IR is generally one-way communication. The application cannot guarantee that a command was received or that a device reached the expected state.

Provide user-configurable delays and optional repeated transmissions where appropriate.

15. Android Widgets and Shortcuts

Support:

Home-screen widgets.
Favorite command shortcuts.
Device shortcuts.
Scene shortcuts.
Quick Settings integration where practical.

Ensure that hardware access and Android background execution restrictions are handled correctly.

16. Data Model

Use Room for persistent local storage.

Suggested entities:

Device
kotlin
data class Device(
    val id: String,
    val name: String,
    val category: String,
    val manufacturer: String?,
    val model: String?,
    val roomId: String?,
    val profileId: String?,
    val createdAt: Long
)

RemoteProfile
kotlin
data class RemoteProfile(
    val id: String,
    val manufacturer: String?,
    val model: String?,
    val category: String,
    val protocol: String?,
    val commands: List<String>,
    val version: Int
)

IrCommand
kotlin
data class IrCommand(
    val id: String,
    val name: String,
    val representationType: String,
    val protocol: String?,
    val frequencyHz: Int?,
    val address: Long?,
    val command: Long?,
    val bitLength: Int?,
    val rawTimings: List<Int>?,
    val metadata: String?
)

LearnedSignal
kotlin
data class LearnedSignal(
    val id: String,
    val deviceId: String,
    val commandId: String,
    val capturedAt: Long,
    val rawData: String,
    val protocol: String?,
    val frequencyHz: Int?,
    val decodingStatus: String
)


These are initial domain models. Adapt them to appropriate Room entities, converters and relationships.

Avoid storing all command data in a single unstructured JSON column when relational fields would be more useful.

17. Recommended Technologies
Kotlin.
Jetpack Compose.
Material 3.
MVVM.
Clean Architecture.
Coroutines.
Kotlin Flow.
Hilt.
Room.
DataStore.
Kotlin Serialization.
Android ConsumerIrManager.
USB Host API.
Bluetooth APIs where applicable.
Retrofit/OkHttp for future cloud synchronization.
WorkManager for appropriate background tasks.

Use current stable dependency versions at implementation time.

18. UI/UX Requirements

Design principles:

Modern Android interface.
Material 3.
Dark and light themes.
Responsive layouts.
Large, accessible buttons.
Minimal interaction required for common commands.
Clear feedback after transmissions.
Consistent icons.
Smooth navigation.
Good accessibility support.

Developer Mode should use a more technical interface with tables, structured data and diagnostic information.

Do not expose technical complexity in normal remote-control screens.

19. Offline and Online Functionality

Offline functionality is a core requirement.

Must work offline:

Saved remotes.
Saved commands.
IR transmission.
Learned signals.
Custom remotes.
Local database searches.
Developer Mode.
IR diagnostics.

Optional online functionality:

Download updated IR profiles.
Community database.
Profile sharing.
Cloud backup.
Synchronization between devices.

Online features must never be required for normal IR transmission.

20. Security and Reliability
Validate all imported data.
Use schema versioning.
Do not execute imported content.
Prevent malformed timing sequences.
Handle hardware disconnections.
Handle missing IR emitters.
Handle transmission failures.
Use structured logging.
Avoid collecting unnecessary personal information.
Keep user-created IR data private by default.
21. Testing Strategy

Implement automated tests for:

Unit Tests
Protocol encoders.
Protocol decoders.
Checksums.
Timing conversions.
AC state serialization.
Profile validation.
Import/export.
Command mapping.
Integration Tests
Room persistence.
Repository behavior.
Device setup.
Learning workflow.
Hardware abstraction.
Transmission dispatch.
Hardware Tests
Built-in IR transmission.
External transmitter connections.
IR receiving hardware.
Learned signal replay.
Different carrier frequencies.
Repeat behavior.
UI Tests
Device setup.
Remote controls.
Custom remote designer.
Developer Mode.
IR learning workflow.

Provide test vectors for every supported protocol.

Do not mark hardware-specific features as tested without actual hardware validation.

22. Development Roadmap
Phase 1 — Project Foundation
Create Android project.
Configure Kotlin and Compose.
Establish Clean Architecture.
Set up Room.
Create navigation.
Implement settings and themes.
Define core domain models.

Deliverable: Running application with navigation and persistent storage.

Phase 2 — IR Transmission Engine
Implement IrTransmitter interface.
Implement built-in IR transmitter.
Detect supported hardware.
Implement frequency validation.
Implement raw transmission.
Implement protocol registry.
Implement initial protocols.
Add transmission diagnostics.

Deliverable: Ability to transmit supported IR commands.

Phase 3 — Remote Database and Device Setup
Build initial IR database.
Implement device categories.
Implement manufacturer selection.
Implement remote profile search.
Implement automatic code testing.
Implement saved remotes.

Deliverable: Functional TV and AC remote controls.

Phase 4 — IR Learning
Implement IrReceiver abstraction.
Integrate supported receiving hardware.
Implement capture workflow.
Implement protocol identification.
Implement raw signal preservation.
Implement learned command storage.
Implement learned command replay.
Add custom unknown-device profiles.

Deliverable: Users can learn and configure remotes for unknown devices using compatible receiver hardware.

Phase 5 — Developer Mode
Build developer dashboard.
Build raw IR editor.
Build protocol editor.
Build capture monitor.
Build transmission monitor.
Add JSON import/export.
Add protocol testing utilities.

Deliverable: Complete IR debugging and development environment.

Phase 6 — Advanced Features
Custom remote designer.
Scenes and macros.
Favorites.
Widgets.
Rooms.
Backup and restore.

Deliverable: Feature-rich universal remote application.

Phase 7 — External Hardware
USB-C IR transmitter support.
Wi-Fi IR hub support.
Bluetooth IR support.
Hardware discovery and configuration.

Deliverable: Extensible hardware compatibility.

Phase 8 — Polish and Release
UI improvements.
Performance.
Accessibility.
Documentation.
Automated tests.
Hardware compatibility testing.
Release preparation.
23. MVP Acceptance Criteria

The first production-quality MVP must satisfy all of the following:

The application detects whether built-in IR hardware is available.
The application can transmit IR signals using compatible hardware.
The application supports a protocol-independent transmission architecture.
Users can create and save multiple remotes.
Users can configure TVs and air conditioners.
Users can search available remote profiles.
Users can test and select compatible profiles.
Users can create generic devices without a known manufacturer.
Users can manually define IR commands.
Developer Mode exposes raw IR command data.
The local database works without internet access.
The application handles unsupported hardware gracefully.

IR learning through external receivers should be a clearly defined milestone and must not be simulated if receiving hardware is unavailable.

24. Instructions to the AI Development Agent

You are responsible for implementing this project incrementally.

Follow these rules:

First inspect the existing repository. If it is empty, create the Android project.
Before coding, produce a concise implementation architecture and identify hardware limitations.
Do not attempt to implement the entire application in one step.
Implement one roadmap phase at a time.
Keep the application buildable after every phase.
Use modular and maintainable Kotlin code.
Follow Clean Architecture principles.
Do not hardcode IR codes throughout UI components.
Keep IR protocol logic independent of UI logic.
Use interfaces for all hardware integrations.
Write automated tests for protocol implementations.
Document unsupported features and hardware requirements.
Never simulate successful IR reception or transmission when actual hardware is unavailable.
Preserve unknown IR signals as raw data whenever possible.
Do not discard information simply because a protocol cannot be decoded.
Use real test vectors and hardware testing where available.
Maintain a README with setup, architecture and build instructions.
Maintain a development progress document.
Report completed work, remaining work and known limitations after every phase.
Run Gradle builds and relevant tests before considering a phase complete.
First Task

Start with Phase 1.

Before implementing it:

Inspect the repository.
Propose the package structure.
Define the core data models.
Define the IR hardware abstractions.
Identify Android API limitations.
Produce a short implementation plan.

Then implement Phase 1 and verify that the project builds successfully.

Do not start Phase 2 until Phase 1 is complete and verified.
