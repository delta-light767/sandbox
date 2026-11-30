package com.sandbox.box;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.net.Uri;
import android.os.Bundle;
import android.widget.*;
import java.io.*;
import java.util.*;
import top.niunaijun.blackbox.BlackBoxCore;

public class MainActivity extends Activity {
    private static final int PICK = 1, USER = 0; // USER = virtual space id
    private final List<ApplicationInfo> apps = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private final List<String> names = new ArrayList<>();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        Button add = new Button(this);
        add.setText("Import APK");
        add.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            startActivityForResult(i, PICK);
        });
        Button log = new Button(this);
        log.setText("Share debug log (if app freezes/crashes)");
        log.setOnClickListener(v -> shareLog());
        ListView list = new ListView(this);
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, names);
        list.setAdapter(adapter);
        list.setOnItemClickListener((p, v, pos, id) ->
            BlackBoxCore.get().launchApk(apps.get(pos).packageName, USER));
        list.setOnItemLongClickListener((p, v, pos, id) -> {
            BlackBoxCore.get().uninstallPackageAsUser(apps.get(pos).packageName, USER);
            refresh();
            return true;
        });
        root.addView(add);
        root.addView(log);
        root.addView(list);
        setContentView(root);
        refresh();
    }

    private void shareLog() {
        new Thread(() -> {
            try {
                Process pr = Runtime.getRuntime().exec(new String[]{"logcat", "-d", "-t", "800", "*:W"});
                BufferedReader r = new BufferedReader(new InputStreamReader(pr.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = r.readLine()) != null) sb.append(line).append('\n');
                String text = sb.length() > 60000 ? sb.substring(sb.length() - 60000) : sb.toString();
                runOnUiThread(() -> {
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType("text/plain");
                    i.putExtra(Intent.EXTRA_TEXT, text);
                    startActivity(Intent.createChooser(i, "Share log"));
                });
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "Log failed: " + e, Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private void refresh() {
        apps.clear(); names.clear();
        List<ApplicationInfo> l = BlackBoxCore.get().getInstalledApplications(0, USER);
        if (l != null) for (ApplicationInfo a : l) {
            apps.add(a);
            names.add(a.loadLabel(getPackageManager()) + "\n" + a.packageName);
        }
        adapter.notifyDataSetChanged();
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != PICK || res != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        new Thread(() -> {
            try {
                File f = new File(getCacheDir(), "import.apk");
                try (InputStream in = getContentResolver().openInputStream(uri);
                     OutputStream out = new FileOutputStream(f)) {
                    byte[] buf = new byte[65536]; int n;
                    while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                }
                BlackBoxCore.get().installPackageAsUser(f, USER);
                f.delete();
                runOnUiThread(() -> { refresh(); Toast.makeText(this, "Installed in sandbox", Toast.LENGTH_SHORT).show(); });
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "Failed: " + e, Toast.LENGTH_LONG).show());
            }
        }).start();
    }
}
