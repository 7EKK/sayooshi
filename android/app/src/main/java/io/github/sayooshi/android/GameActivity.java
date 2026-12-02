package io.github.sayooshi.android;

import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import org.libsdl.app.SDLActivity;
import org.libsdl.app.SDLControllerManager;

/** SDL owns the native thread, rendering, audio, touch, IME, and Android lifecycle. */
public final class GameActivity extends SDLActivity {
    // Controller input belongs to the Activity, not the currently focused child view.
    // Touch mode and the IME can change that view; route mapped controller events
    // directly to SDL before Android's focus-based navigation consumes them.
    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        int key = event.getKeyCode();
        if (!mBrokenLibraries && mSurface != null &&
                key != KeyEvent.KEYCODE_VOLUME_DOWN && key != KeyEvent.KEYCODE_VOLUME_UP &&
                key != KeyEvent.KEYCODE_CAMERA && key != KeyEvent.KEYCODE_ZOOM_IN &&
                key != KeyEvent.KEYCODE_ZOOM_OUT &&
                SDLControllerManager.isDeviceSDLJoystick(event.getDeviceId())) {
            boolean handled = false;
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                handled = SDLControllerManager.onNativePadDown(event.getDeviceId(), key, event.getScanCode());
            } else if (event.getAction() == KeyEvent.ACTION_UP) {
                handled = SDLControllerManager.onNativePadUp(event.getDeviceId(), key, event.getScanCode());
            }
            if (handled) return true; // never send the same mapped event to SDL twice
        }
        return super.dispatchKeyEvent(event);
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent event) {
        if (!mBrokenLibraries && mSurface != null &&
                (event.getSource() & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK &&
                SDLControllerManager.handleJoystickMotionEvent(event)) return true;
        return super.dispatchGenericMotionEvent(event);
    }

    @Override protected String[] getArguments() {
        String data = getIntent().getStringExtra("data");
        String saves = getIntent().getStringExtra("saves");
        return new String[]{"--gamedata", data, "--save-dir", saves, "--fullscreen"};
    }
}
