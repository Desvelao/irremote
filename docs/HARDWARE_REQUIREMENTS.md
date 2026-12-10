# External hardware: what a later session needs

Phase 7 (USB-C, Wi-Fi hub, Bluetooth) could not be implemented because no external IR hardware model was
available. Every device has its own wire protocol, so a driver cannot be written (or tested) without that model.
Nothing is guessed or simulated. This file lists what to provide, and how a driver plugs in.

## What exists

- `IrTransmitter` / `IrReceiver` interfaces (`core/ir/Hardware.kt`).
- `TransmitterEntry` and `SelectedTransmitter` (`core/ir/TransmitterCatalog.kt`): the engine sends through the
  user's chosen transmitter. `IrSender` is unchanged by a new driver.
- `TransmitterSelector` (app) collects all entries from a Hilt `@IntoSet` multibinding and stores the choice.
- Settings → Hardware lists transmitters and the USB devices that are plugged in (vendor/product ids).
- Receivers: `IrReceiver` is bound to `NoIrReceiver` in `ReceiverModule`.

## How to add a driver

1. Implement `IrTransmitter` (and `IrReceiver` if the device captures). Map every failure to
   `TransmitResult.Failed`; report success only when the device confirms it. Honour carrier ranges in
   `supportedFrequencies()`.
2. Add `@Provides @IntoSet fun entry(...) = TransmitterEntry("<stable id>", TransmitterKind.X, driver)` in
   `HardwareModule`. The id is stored in settings and must never change.
3. For a receiver, replace the binding in `ReceiverModule` (or make it select among receivers).
4. Add the permissions it needs to the manifest, and a Settings → Hardware section for pairing/addresses.
5. Unit-test the framing with captured byte exchanges from the real device. Add the model to this file.

## Information needed per transport

**USB-C IR dongle**
- Exact product name; USB vendor and product ids (Settings → Hardware prints them when it is plugged in).
- Transmit, receive or both.
- Protocol: document or a captured exchange (control / bulk / CDC-serial), framing, timing units, carrier setting.
- A unit for testing.

**Wi-Fi IR hub**
- Exact model and firmware.
- Local API documentation: HTTP/UDP/TCP, port, pairing/authentication, payload for raw timings and for protocols.
- Discovery (mDNS, SSDP or manual IP) and whether it can learn.
- Manifest: `INTERNET`, and local network access where the Android version requires it.

**Bluetooth IR**
- Exact model; BLE or classic.
- GATT service and characteristic ids, or SPP details; payload format; pairing flow.
- Manifest: `BLUETOOTH_CONNECT` and `BLUETOOTH_SCAN` (Android 12+).

**Receivers (also unblocks Phase 4 learning)**
- Which device captures, and its capture frame format including the carrier frequency (or that it has none).

## Not implemented

USB, Wi-Fi hub and Bluetooth drivers; Wi-Fi and Bluetooth discovery (needs permissions and a known protocol);
any external receiver.
