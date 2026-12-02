# Android (experimental native port)

This is the same C11 engine and SDL3 release as the desktop project, compiled for Android. No original game archives, translation, or game data are bundled. ARM64 is the primary handheld target; x86_64 is included for emulator testing. This is a sideload-oriented build; shared-folder access is optional and should not be assumed eligible for Google Play.

## Build an engine-only APK

Install JDK 17, Gradle 8.9, Python 3, curl, and the Android SDK (accept its licenses). Install Android SDK Platform 35, Build Tools 35.0.0, NDK 28.2.13676358 and CMake 3.22.1 using sdkmanager. Set ANDROID_HOME or create android/local.properties pointing to the SDK.

From the repository root:

    bash android/prepare.sh
    gradle -p android :app:assembleDebug

The APK is android/app/build/outputs/apk/debug/app-debug.apk. Install it using adb install -r or a file manager. The debug APK uses the standard debug signing key; for distribution create your own release signing configuration. No proprietary archives are needed for compilation.

## Prepare your own game data

**For exact desktop data parity, use the web builder's finished Windows Sayonara.exe directly.** Extract it from its ZIP and put it in the selected storage folder, or enter its absolute file path in the launcher. Android does not execute the Windows program: the native engine reads the appended SAYOPAK archive in place. This preserves the English patch's font, Scene.pck, Gameexe.dat and translated images byte for byte, without unpacking or duplicating the data. If both game.pak and Sayonara.exe are present, the directory picker prefers game.pak; select the EXE by its full path to override it.

Alternatively, use the original desktop build process, not an Android-specific conversion. With the original archives and normal dependencies available:

    make payload JA_ZIP=/path/to/original.zip EN_ZIP=/path/to/english-patch.zip

Copy build/payload/game.pak into the selected storage root. Alternatively run make data and copy build/data as data/, or put the original extracted GameData directory under the root. A standalone game.pak is recommended for an SD card (few filesystem lookups, unchanged English overlay). The desktop EXE is only a data source; install the Android APK separately. Prefer the canonical bilingual archive over loose GameData. The known flat English v1.1 scene pack is recognized as English, but the patched Gameexe.dat and sayooshieng-Regular.ttf (at the root or under font/) must also be present for matching configuration and typography.

## Storage

Open the launcher once to create app-specific storage directories. Select the removable card entry rather than the emulated internal storage. On Android 11 or newer, for a normal shared folder, tap the optional all-files permission button, grant the permission in system settings, return, then select the SD card shared entry or enter the absolute folder path. Example:

    /storage/1234-ABCD/Sayooshi/
        game.pak
        saves/

The serial is device-specific. The engine reads assets directly from the selected directory (no extraction into internal storage). Save slots, global data, settings, and backups go in saves/. You can also use the web-built Sayonara.exe, data/ or GameData/ in place of game.pak. The launcher checks it can write the save directory before launching. Keep the SD card mounted while playing. App-specific storage is deleted on uninstall and may not be accessible from ordinary file managers; the shared folder avoids both problems. Back up saves before uninstalling or changing cards. No all-files access is necessary when using an app-specific directory.

Android still controls APK placement and app-private metadata. On portable SD cards, Android generally keeps installed native code and private preferences in internal storage; the manifest requests external installation when the OS supports it (usually adopted storage). This port does not require root, and does not force the APK itself onto a portable card.

## Controls

The original SDL3 mappings are unchanged: A / south advances or confirms; B / east or Start opens/cancels the menu; X / west holds skip; Y / north opens backlog; D-pad navigates. On Android, left stick moves a virtual pointer; right shoulder clicks, left shoulder right-clicks. Touch uses SDL's touch-to-mouse events, Android Back maps to Escape. Xbox/PlayStation/generic SDL-mapped and Android handheld gamepads use SDL's normal Android controller driver. Pair or attach the controller through Android before launching. Touch and gamepad input can be interleaved without selecting an input mode. Controller buttons and joystick motion are routed at the Activity level so Android touch focus cannot swallow them; the active controller follows real button or left-stick input. Test a tap followed immediately by A, B, D-pad and left-stick/shoulder input, including in the language selector and menus.

## Name entry / on-screen keyboard

On Initial Start, tap either name field (or click it using the controller's virtual pointer and right shoulder) to open Android's keyboard. Dismissing the keyboard does not clear either field or permanently disable editing. Tap the same field or the other field to reopen the keyboard. Test repeated dismiss/reopen cycles with both fields, Back/keyboard-hide, text insertion and deletion, and then continuing the game.

## Validation status

Experimental: the native build and gameplay must be checked on a real device. Test both game languages using the same desktop payload, confirm Settings is translated and English dialogue uses the EN face (look for "font: EN face" in logs), compare line breaks at the game's logical resolution, test touch including letterboxing, gamepad hotplug and analog cursor, audio, pause/resume, saving/loading, and access to a physical removable card. No full runtime validation or proprietary game assets are included in this branch.
