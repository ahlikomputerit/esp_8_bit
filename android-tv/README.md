# ESP_8_BIT Android TV port

This directory defines the Android TV target for ESP_8_BIT. The original Arduino/ESP32 target remains unchanged and continues to generate composite video from the ESP32 DAC.

## Why Android TV

Android TV / Google TV exposes Bluetooth HID gamepads through the Android input stack, which is more reliable for this project than the Web Bluetooth Gamepad API on TV browsers. The target should run the existing Atari 8-bit, NES, and Sega Master System cores natively and render their frame buffers to a `SurfaceView` or `TextureView`.

## Architecture

- `input/GamepadMapper.kt` converts Android `KeyEvent` and analog-stick `MotionEvent` values into platform-neutral emulator buttons.
- A native adapter will own one `Emu` instance and call `update()`, `video_buffer()`, and `audio_buffer()` from the existing core interface in `src/emu.h`.
- The Android renderer will consume the indexed frame buffer and the selected core palette; it must not use `src/video_out.h`, because that file is the ESP32 composite-video/DAC implementation.
- ROMs and ATR disk images will be selected with Android's Storage Access Framework and copied into app-private storage. The existing built-in `data/` games can be packaged as sample content.

## Gamepad mapping

| Android TV input | Emulator action |
|---|---|
| D-pad / left stick | Up, Down, Left, Right |
| A / Enter | Fire / Button A |
| B / Back | Button B |
| Start / D-pad center | Start |
| Select / Menu | Select |
| Mode | GUI/Menu |
| X | Reset |

The final core adapter should translate these buttons to the existing `Emu::key()` or `Emu::hid()` interface so Atari, NES, and SMS retain their current control semantics.

## Build status

This is the first platform-separation step. The repository currently has no Gradle project, Android SDK/NDK configuration, or SDL/native rendering dependency. A complete APK requires adding those dependencies and compiling the three emulator cores behind an Android JNI adapter. The ESP32 firmware is intentionally not modified by this target.

## Required next implementation steps

1. Add a Gradle Android TV application with a Leanback-compatible launcher intent.
2. Add Android NDK/CMake and compile the portable emulator sources, excluding ESP32-only files (`video_out.h`, `hid_server/hci_transport_esp32.cpp`, `ir_input.h`).
3. Add JNI methods for core selection, ROM insertion, frame retrieval, and button events.
4. Add an audio output path using Android `AudioTrack`.
5. Add remote-friendly ROM browser, save-state support, and a gamepad settings screen.
6. Build and test on a real Android TV/Google TV device with at least one Bluetooth controller.
