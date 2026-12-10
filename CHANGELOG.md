# Changelog

All notable changes to this project are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses
[Semantic Versioning](https://semver.org/). Add every user-visible change under `Unreleased`; the release
workflow publishes the matching section as the GitHub Release notes.

## [Unreleased]

## [0.1.0] - 2026-12-10


### Changed
- Remotes list: each remote is now one compact row (name and details on the left, actions on the right), about half the height.
- Buttons: per-row actions (edit, delete, rename, move, duplicate, favourite, set room) are now compact icons, and main actions (add, save, run, stop, open) show an icon next to the text.
- Scenes: while a scene runs the screen shows the current step and the wait, and afterwards the result of every step. A scene that is stopped or fails no longer leaves the screen stuck, and stopping it during a send no longer counts as a failed send.
- Custom buttons: the red, green, blue and amber colours now actually colour the button, and icons are drawn as real vector icons instead of text glyphs.
- Settings: language and theme are one-line rows showing the current choice; tapping opens a dialog with radio buttons.
- About dialog: the project link itself opens the page; the Open link and Copy link buttons are gone.

### Added
- Bundled profiles beyond TVs, from the IRDB code tables: LG sound bar and Sony receiver (audio), Epson and Optoma projectors, LG and Sony Blu-ray players (media player). Not yet tested on real hardware.
- Advanced tools: a Profiles section to create your own profiles and keep signals in them. Raw editor, Protocols and the capture analysis have an Add to profile button; signals can be sent, renamed, reordered and deleted, and bundled profiles can be duplicated into an editable copy. Saved profiles also appear in the add-remote wizard.
- Languages: English, Spanish, German, French and Italian. The app follows the system language by default; Settings has a language selector.
- New launcher icon: an emitter dot with three infrared waves, white on indigo, with a themed (monochrome) version.
- Advanced tools: every section has an info button that explains it, and the inputs (carrier frequency, timings, repeat, address, command, import, compare) show what they mean and their allowed ranges. Messages that were English-only now come from the string resources.
- Visual style "Material You Soft": indigo tonal palette (light and dark), bundled Figtree font, rounded shapes, and shared remote components (`RemoteKey`, `SelectChip`, `StatusPill`, `AppPanel`).
- Bottom navigation with the five main destinations (placeholder screens).
- Settings: theme choice (System, Light, Dark) that is remembered, and an About dialog.
- Home shows whether this phone has a built-in IR emitter and which carrier frequencies it supports.
- IR transmission: encoders and decoders for NEC, NEC extended, Samsung, Sony, RC5, RC6, Panasonic, JVC, Pioneer and Mitsubishi, and sending through the built-in emitter. It reports a clear error when there is no emitter.
- Home has a "Test transmit" action and a short list of recent transmissions.
- Add-remote wizard: choose a device type and manufacturer (or "unknown"), test candidate codes on the real device, and save the remote. Works offline.
- Remotes tab lists saved remotes; each opens a TV remote screen built from its profile. Bundled TV profiles: LG, Samsung, Sony and Philips.
- Learn screen for any remote: captured signals are analysed, recognised protocols are named, unknown ones are kept as raw timings, and saved commands are replayed from the remote. It needs an external IR receiver, which is not supported yet, so the screen says so.
- Advanced tools (Settings): dashboard, raw IR editor with pulse preview, protocol-specific editor, timing analysis, transmission monitor, protocol tests against stored vectors, capture comparison, and JSON import/export of profiles. Manually edited or imported signals ask for confirmation before they are sent.
- Rooms: create rooms (Living room, Bedroom, Kitchen, Office or your own), put remotes in them, filter the remote list by room, and rename remotes.
- Favorites: star a remote, a scene or single commands; the Favorites tab opens or sends them.
- Scenes: ordered steps across remotes with delays and optional repeats (for example Watch TV). Runs can be stopped. The app says IR is one-way.
- Custom remote designer: your own buttons with label, colour, icon, width and group; a button can run several commands. Buttons can be reordered, duplicated, and a whole layout copied to a new remote.
- Home-screen widget with up to four favorite commands or scenes, and launcher shortcuts for scenes and remotes.
- Backup and restore of everything you created to a JSON file you choose (Settings).
- Settings → Hardware: shows the IR transmitters, lets you choose the one in use, and lists USB devices that are plugged in. USB, Wi-Fi hub and Bluetooth transmitters are not supported yet.
- Home shows quick access to your remotes (favorites and by room) and an Add remote button.
- Screen titles are announced as headings by screen readers.
- Local database for devices, rooms, remote profiles, commands and learned signals (not yet used by screens).
- The About dialog links to the project page on GitHub.

### Known gaps
- No learning from an IR receiver, no USB, Wi-Fi or Bluetooth transmitters, and no air-conditioner profiles yet.
- Bundled codes come from published tables and have not been tested on real hardware.
