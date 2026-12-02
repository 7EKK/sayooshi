package io.github.sayooshi.android;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;

/** Choose a real filesystem path rather than copying multi-GB assets into internal storage. */
public final class LauncherActivity extends Activity {
    private EditText path;
    private TextView status;
    private LinearLayout choices;
    private String selected = "";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int pad = (int)(20 * getResources().getDisplayMetrics().density);
        content.setPadding(pad, pad, pad, pad);
        scroll.addView(content);
        setContentView(scroll);
        TextView intro = new TextView(this);
        intro.setText("Sayooshi — select game storage\nPlace the web-built Sayonara.exe or game.pak (recommended), or data/ or GameData/ in the selected folder. Saves and settings remain in its saves/ directory. No game assets are included.");
        intro.setTextSize(18);
        content.addView(intro);
        choices = new LinearLayout(this);
        choices.setOrientation(LinearLayout.VERTICAL);
        content.addView(choices);
        path = new EditText(this);
        path.setSingleLine(true);
        path.setHint("Absolute game folder or SAYOPAK file");
        selected = state != null ? state.getString("path", "") :
            getPreferences(MODE_PRIVATE).getString("root", "");
        path.setText(selected);
        content.addView(path);
        Button permissions = new Button(this);
        permissions.setText("Optional: allow shared SD-card folders");
        permissions.setOnClickListener(v -> openStorageSettings());
        permissions.setVisibility(Build.VERSION.SDK_INT >= 30 ? View.VISIBLE : View.GONE);
        content.addView(permissions);
        Button launch = new Button(this);
        launch.setText("Start game");
        launch.setOnClickListener(v -> launchGame());
        content.addView(launch);
        status = new TextView(this);
        content.addView(status);
    }

    @Override protected void onResume() {
        super.onResume();
        refreshVolumes();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putString("path", path.getText().toString());
        super.onSaveInstanceState(state);
    }

    private void addChoice(String title, File directory, List<File> roots, boolean prefer) {
        if (directory == null || roots.contains(directory)) return;
        if (!directory.isDirectory() && !directory.mkdirs()) return;
        roots.add(directory);
        Button button = new Button(this);
        button.setAllCaps(false);
        button.setText(title + "\n" + directory.getAbsolutePath());
        button.setOnClickListener(v -> path.setText(directory.getAbsolutePath()));
        choices.addView(button);
        if (path.getText().toString().isEmpty() && prefer) path.setText(directory.getAbsolutePath());
    }

    private void refreshVolumes() {
        choices.removeAllViews();
        List<File> roots = new ArrayList<>();
        File[] directories = getExternalFilesDirs(null);
        // Prefer removable storage, not Android's emulated primary storage.
        for (File dir : directories) {
            if (dir != null && Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState(dir))
                    && Environment.isExternalStorageRemovable(dir)) {
                addChoice("SD card (app-specific; no permission needed)", dir, roots, true);
            }
        }
        if (Build.VERSION.SDK_INT >= 30 && Environment.isExternalStorageManager()) {
            StorageManager manager = getSystemService(StorageManager.class);
            if (manager != null) {
                for (StorageVolume volume : manager.getStorageVolumes()) {
                    File dir = volume.getDirectory();
                    if (dir != null && Environment.MEDIA_MOUNTED.equals(volume.getState())) {
                        addChoice(volume.isRemovable() ? "SD card (shared)" : "Internal shared storage",
                            new File(dir, "Sayooshi"), roots, volume.isRemovable());
                    }
                }
            }
        }
        for (File dir : directories) {
            if (dir != null && Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState(dir))) {
                addChoice("App-specific storage", dir, roots, false);
            }
        }
        if (path.getText().toString().isEmpty() && !roots.isEmpty()) path.setText(roots.get(0).getAbsolutePath());
        status.setText("For a shared folder on Android 11+, grant optional All files access. "
            + "App-specific SD storage needs no permission, but Android may restrict file managers from accessing it.");
    }

    private void openStorageSettings() {
        if (Build.VERSION.SDK_INT < 30) return;
        try {
            startActivity(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:" + getPackageName())));
        } catch (RuntimeException e) {
            try { startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)); }
            catch (RuntimeException ignored) { status.setText("Open Settings > Special app access > All files access."); }
        }
    }

    // The native engine validates the full header, table and offsets. This cheap check
    // only prevents choosing a plain Windows executable with no appended game data.
    static boolean hasPayload(File file) {
        if (!file.isFile() || !file.canRead() || file.length() < 64) return false;
        try (RandomAccessFile in = new RandomAccessFile(file, "r")) {
            byte[] magic = new byte[8];
            in.seek(in.length() - magic.length);
            in.readFully(magic);
            return Arrays.equals(magic, "SAYOPAK1".getBytes(StandardCharsets.US_ASCII));
        } catch (IOException | SecurityException e) {
            return false;
        }
    }

    private File findData(File root) {
        File pak = new File(root, "game.pak");
        if (hasPayload(pak)) return pak;
        File exe = new File(root, "Sayonara.exe");
        if (hasPayload(exe)) return exe;
        for (String name : new String[]{"data", "GameData"}) {
            File candidate = new File(root, name);
            if (candidate.isDirectory() && candidate.canRead()) return candidate;
        }
        return null;
    }

    private void launchGame() {
        File root = new File(path.getText().toString().trim());
        if (!root.isAbsolute() || (!root.isDirectory() && !root.isFile())) {
            status.setText("Choose an existing absolute folder or SAYOPAK file on mounted storage.");
            return;
        }
        try {
            root = root.getCanonicalFile();
            File data = root.isFile() ? (hasPayload(root) ? root : null) : findData(root);
            if (data == null) {
                status.setText("No readable SAYOPAK (game.pak or web-built Sayonara.exe), data/, or GameData/ at " + root);
                return;
            }
            File saveRoot = root.isFile() ? root.getParentFile() : root;
            File saves = new File(saveRoot, "saves");
            if (!saves.isDirectory() && !saves.mkdirs()) throw new IOException("Cannot create saves directory");
            // Verify a real write, not just File.canWrite(), before starting SDL.
            File probe = File.createTempFile("sayooshi-", ".tmp", saves);
            if (!probe.delete()) throw new IOException("Cannot remove storage test file");
            getPreferences(MODE_PRIVATE).edit().putString("root", root.getPath()).apply();
            Intent intent = new Intent(this, GameActivity.class);
            intent.putExtra("data", data.getCanonicalPath());
            intent.putExtra("saves", saves.getCanonicalPath());
            startActivity(intent);
        } catch (IOException | SecurityException e) {
            status.setText("Storage error: " + e.getMessage());
        }
    }
}
