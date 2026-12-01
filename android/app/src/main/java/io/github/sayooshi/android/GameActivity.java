package io.github.sayooshi.android;

import org.libsdl.app.SDLActivity;

/** SDL owns the native thread, rendering, audio, touch, IME, and Android lifecycle. */
public final class GameActivity extends SDLActivity {
    @Override protected String[] getArguments() {
        String data = getIntent().getStringExtra("data");
        String saves = getIntent().getStringExtra("saves");
        return new String[]{"--gamedata", data, "--save-dir", saves, "--fullscreen"};
    }
}
