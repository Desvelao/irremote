# Hardware compatibility test plan

Automated tests cannot cover real IR hardware. Run these by hand and record results in `docs/PROGRESS.md`
(phone model, Android version, device, result). Nothing here has been run yet.

## Phone with a built-in IR emitter
1. Settings → Hardware: the emitter is listed as ready and shows carrier ranges.
2. Home → Send test signal, with the phone camera pointed at the emitter: a flash is visible on the front-facing or
   back camera preview (IR shows as purple/white). Result is "Sent".
3. Advanced tools → Dashboard shows the same emitter, carriers, and the last transmission.

## Phone without an emitter (also any emulator)
1. Hardware and Home say there is no IR emitter. Add remote → test signal reports "Not sent", never "Sent".
2. Scenes and custom buttons report the failure instead of finishing silently.

## Per device (start with the LG TV)
1. Add remote → Television → manufacturer → test signal. Answer honestly; try the next candidate if it does not react.
2. On the remote screen test: power, volume +/-, mute, channel +/-, D-pad and OK, back, home, menu, input, digits.
3. Record which keys work. Wrong keys: fix the codes in `BundledProfiles.kt`; some models use another address.
4. Distance and angle: try 1 m and 3 m, direct and about 45 degrees.

## Scenes, widget, shortcuts
1. Create a scene (power on, 2 s delay, input), run it, stop it half way.
2. Add favorites; place the Favorites widget; tap each button (commands send without opening the app; a scene opens
   a blank screen that closes by itself).
3. Long-press the app icon: scene and remote shortcuts work.

## Backup
1. Settings → Back up to file; clear app data; Restore from file; remotes, scenes and layouts return.
2. Upgrade test: install a build from before database v2, create a remote, install this build over it, the remote
   is still there.

## Not testable yet
USB, Wi-Fi hub, Bluetooth, and learning (no supported hardware): see `docs/HARDWARE_REQUIREMENTS.md`.
