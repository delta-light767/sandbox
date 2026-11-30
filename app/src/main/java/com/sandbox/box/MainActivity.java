package com.sandbox.box;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

import top.niunaijun.blackbox.BlackBoxCore;

public class MainActivity extends Activity {
    private static final int PICK_APK = 1;
    private static final int VIRTUAL_USER = 0;

    private final List<ApplicationInfo> apps = new ArrayList<>();
    private final List<String> names = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        Button add = new Button(this);
        add.setText("Import APK");
        add.setOnClickListener(view -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/vnd.android.package-archive");
            startActivityForResult(intent, PICK_APK);
        });

        ListView list = new ListView(this);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, names);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) ->
                BlackBoxCore.get().launchApk(apps.get(position).packageName, VIRTUAL_USER));
        list.setOnItemLongClickListener((parent, view, position, id) -> {
            BlackBoxCore.get().uninstallPackageAsUser(
                    apps.get(position).packageName, VIRTUAL_USER);
            refresh();
            return true;
        });

        root.addView(add);
        root.addView(list);
        setContentView(root);
        refresh();
    }

    private void refresh() {
        apps.clear();
        names.clear();

        List<ApplicationInfo> installed =
                BlackBoxCore.get().getInstalledApplications(0, VIRTUAL_USER);

        if (installed != null) {
            for (ApplicationInfo app : installed) {
                apps.add(app);
                names.add(app.loadLabel(getPackageManager()) + "\n" + app.packageName);
            }
        }
        adapter.notifyDataSetChanged();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode != PICK_APK || resultCode != RESULT_OK
                || data == null || data.getData() == null) {
            return;
        }

        Uri uri = data.getData();
        new Thread(() -> {
            File apk = new File(getCacheDir(), "sandbox-import.apk");
            try {
                try (InputStream input = getContentResolver().openInputStream(uri);
                     OutputStream output = new FileOutputStream(apk)) {
                    if (input == null) {
                        throw new IllegalStateException("Unable to read the selected APK");
                    }
                    byte[] buffer = new byte[64 * 1024];
                    int count;
                    while ((count = input.read(buffer)) != -1) {
                        output.write(buffer, 0, count);
                    }
                }

                BlackBoxCore.get().installPackageAsUser(apk, VIRTUAL_USER);
                runOnUiThread(() -> {
                    refresh();
                    Toast.makeText(this, "Install request completed",
                            Toast.LENGTH_SHORT).show();
                });
            } catch (Exception error) {
                runOnUiThread(() -> Toast.makeText(this,
                        "Import failed: " + error.getMessage(),
                        Toast.LENGTH_LONG).show());
            } finally {
                // Best-effort cleanup; the engine should have copied what it needs.
                //noinspection ResultOfMethodCallIgnored
                apk.delete();
            }
        }).start();
    }
}
