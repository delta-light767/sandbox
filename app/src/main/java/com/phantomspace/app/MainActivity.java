package com.phantomspace.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.entity.pm.InstallResult;

public class MainActivity extends Activity {
    private static final int PICK_APK = 410;
    private static final int BG = Color.rgb(10, 14, 24);
    private static final int PANEL = Color.rgb(22, 29, 43);
    private static final int ACCENT = Color.rgb(91, 190, 255);
    private static final int WHITE = Color.rgb(240, 245, 252);
    private static final int MUTED = Color.rgb(151, 164, 184);

    private final ArrayList<ApkEntry> imported = new ArrayList<>();
    private final Set<String> busyPackages = new HashSet<>();
    private SharedPreferences prefs;
    private LinearLayout list;
    private TextView summary;
    private boolean restoreStarted;

    private static class ApkEntry {
        String label;
        String packageName;
        String uri;
        ApkEntry(String label, String packageName, String uri) {
            this.label = label;
            this.packageName = packageName;
            this.uri = uri;
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("phantom_virtual_library", MODE_PRIVATE);
        loadLibrary();
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        render();
    }

    @Override protected void onResume() {
        super.onResume();
        if (!restoreStarted) {
            restoreStarted = true;
            restoreMissingApps();
        } else {
            refreshList();
        }
    }

    private void render() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(26), dp(20), dp(28));
        scroll.addView(page);

        TextView brand = text("PHANTOM SPACE", 12, ACCENT, true);
        brand.setLetterSpacing(.12f);
        page.addView(brand);

        TextView heading = text("My apps", 30, WHITE, true);
        heading.setPadding(0, dp(7), 0, 0);
        page.addView(heading);

        TextView subtitle = text("Your apps, kept in one private library.", 13, MUTED, false);
        subtitle.setPadding(0, dp(3), 0, dp(18));
        page.addView(subtitle);

        Button importButton = button("+  IMPORT APK", true);
        importButton.setOnClickListener(v -> pickApk());
        page.addView(importButton, new LinearLayout.LayoutParams(-1, dp(52)));

        summary = text("", 12, MUTED, false);
        summary.setPadding(0, dp(18), 0, dp(10));
        page.addView(summary);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        page.addView(list);

        TextView note = text("Only compatible APKs can run here. Some games need split APK files, Google services or device features that this runtime does not yet support.", 11, MUTED, false);
        note.setPadding(0, dp(18), 0, 0);
        page.addView(note);

        setContentView(scroll);
        refreshList();
    }

    private void refreshList() {
        if (list == null || summary == null) return;
        list.removeAllViews();
        int installed = 0;
        for (ApkEntry entry : imported) {
            if (isVirtualInstalled(entry.packageName)) installed++;
            addAppCard(entry);
        }
        summary.setText(imported.size() + " app" + (imported.size() == 1 ? "" : "s")
                + "  •  " + installed + " ready");
        if (imported.isEmpty()) {
            TextView empty = text("No apps yet", 18, WHITE, true);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(38), 0, dp(8));
            list.addView(empty);
            TextView hint = text("Tap IMPORT APK to add your first app.", 12, MUTED, false);
            hint.setGravity(Gravity.CENTER);
            list.addView(hint);
        }
    }

    private void addAppCard(ApkEntry entry) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(15), dp(14), dp(15), dp(13));
        card.setBackgroundColor(PANEL);

        TextView name = text(entry.label, 16, WHITE, true);
        card.addView(name);

        boolean installed = isVirtualInstalled(entry.packageName);
        boolean busy = busyPackages.contains(entry.packageName);
        String state = busy ? "SETTING UP…" : installed ? "READY" : "NOT INSTALLED — RESTORING";
        TextView status = text(state, 10, installed ? ACCENT : MUTED, true);
        status.setPadding(0, dp(5), 0, dp(12));
        card.addView(status);

        LinearLayout actions = new LinearLayout(this);
        Button open = button(busy ? "PLEASE WAIT" : installed ? "OPEN" : "RETRY", true);
        open.setEnabled(!busy);
        open.setOnClickListener(v -> {
            if (isVirtualInstalled(entry.packageName)) launchVirtualApp(entry.packageName);
            else installEntry(entry, false);
        });
        Button remove = button("REMOVE", false);
        remove.setOnClickListener(v -> confirmRemove(entry));
        actions.addView(open, new LinearLayout.LayoutParams(0, dp(44), 1));
        LinearLayout.LayoutParams removeParams = new LinearLayout.LayoutParams(0, dp(44), 1);
        removeParams.leftMargin = dp(8);
        actions.addView(remove, removeParams);
        card.addView(actions);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(10);
        list.addView(card, params);
    }

    private void pickApk() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try { startActivityForResult(intent, PICK_APK); }
        catch (Exception e) { toast("File picker is unavailable."); }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK_APK || result != RESULT_OK || data == null || data.getData() == null) return;

        File apk = null;
        try {
            File dir = new File(getFilesDir(), "imports");
            if (!dir.exists() && !dir.mkdirs()) throw new Exception("Cannot create private APK storage.");

            apk = new File(dir, "app_" + System.currentTimeMillis() + ".apk");
            try (InputStream in = getContentResolver().openInputStream(data.getData());
                 FileOutputStream out = new FileOutputStream(apk)) {
                if (in == null) throw new Exception("Cannot read the selected file.");
                byte[] buffer = new byte[16384];
                int n;
                while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
            }

            PackageInfo info = getPackageManager().getPackageArchiveInfo(apk.getAbsolutePath(), 0);
            if (info == null || info.applicationInfo == null) throw new Exception("This is not a readable single APK. XAPK/APKM or split bundles are not supported yet.");
            info.applicationInfo.sourceDir = apk.getAbsolutePath();
            info.applicationInfo.publicSourceDir = apk.getAbsolutePath();
            String label = getPackageManager().getApplicationLabel(info.applicationInfo).toString();

            // Replace an older library entry for the same package, but keep its virtual installation if possible.
            for (int i = imported.size() - 1; i >= 0; i--) {
                ApkEntry old = imported.get(i);
                if (old.packageName.equals(info.packageName)) {
                    File oldFile = getApkFile(old);
                    if (oldFile != null) oldFile.delete();
                    imported.remove(i);
                }
            }

            ApkEntry entry = new ApkEntry(label, info.packageName, Uri.fromFile(apk).toString());
            imported.add(entry);
            saveLibrary();
            refreshList();
            installEntry(entry, false);
        } catch (Exception e) {
            if (apk != null) apk.delete();
            new AlertDialog.Builder(this).setTitle("Could not import APK")
                    .setMessage(e.getMessage() == null ? "The file could not be imported." : e.getMessage())
                    .setPositiveButton("OK", null).show();
        }
    }

    // The APK stays in files/imports. If the virtual package database ever loses an entry,
    // restore it automatically at app startup instead of asking the user to import/install again.
    private void restoreMissingApps() {
        new Thread(() -> {
            for (ApkEntry entry : new ArrayList<>(imported)) {
                if (!isVirtualInstalled(entry.packageName)) {
                    File apk = getApkFile(entry);
                    if (apk != null && apk.isFile()) installEntry(entry, true);
                }
            }
            runOnUiThread(this::refreshList);
        }).start();
    }

    private void installEntry(ApkEntry entry, boolean automatic) {
        File apk = getApkFile(entry);
        if (apk == null || !apk.isFile()) {
            if (!automatic) toast("The saved APK is missing. Import it again.");
            return;
        }
        synchronized (busyPackages) {
            if (busyPackages.contains(entry.packageName)) return;
            busyPackages.add(entry.packageName);
        }
        runOnUiThread(this::refreshList);

        new Thread(() -> {
            String failure = null;
            try {
                InstallResult result = BlackBoxCore.get().installPackageAsUser(apk, 0);
                if (result == null) failure = "The virtual runtime returned no installation result.";
                else if (!result.success) failure = result.msg == null ? "The virtual runtime rejected this APK." : result.msg;
                else if (!BlackBoxCore.get().isInstalled(entry.packageName, 0))
                    failure = "The runtime reported success, but the package is not present afterwards.";
            } catch (Throwable error) {
                failure = error.getClass().getSimpleName() + ": " + error.getMessage();
            }
            final String message = failure;
            synchronized (busyPackages) { busyPackages.remove(entry.packageName); }
            runOnUiThread(() -> {
                refreshList();
                if (message != null && !automatic) {
                    new AlertDialog.Builder(this).setTitle("This app could not run here")
                            .setMessage(message + "\n\nThe APK remains saved in your library. Some apps require split APKs, Google Play services, native features or newer runtime support.")
                            .setPositiveButton("OK", null).show();
                } else if (message == null && !automatic) {
                    toast(entry.label + " is ready.");
                }
            });
        }).start();
    }

    private void launchVirtualApp(String packageName) {
        try {
            Intent launch = BlackBoxCore.getBPackageManager().getLaunchIntentForPackage(packageName, 0);
            if (launch == null) {
                toast("No launchable screen was found for this app.");
                return;
            }
            BlackBoxCore.get().startActivity(launch, 0);
        } catch (Throwable error) {
            new AlertDialog.Builder(this).setTitle("Could not open app")
                    .setMessage(error.getClass().getSimpleName() + ": " + error.getMessage())
                    .setPositiveButton("OK", null).show();
        }
    }

    private void confirmRemove(ApkEntry entry) {
        new AlertDialog.Builder(this).setTitle("Remove " + entry.label + "?")
                .setMessage("This removes its virtual installation and the saved APK from PHANTOM SPACE.")
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("REMOVE", (dialog, which) -> removeEntry(entry)).show();
    }

    private void removeEntry(ApkEntry entry) {
        try {
            if (isVirtualInstalled(entry.packageName))
                BlackBoxCore.get().uninstallPackageAsUser(entry.packageName, 0);
        } catch (Throwable ignored) { }
        File apk = getApkFile(entry);
        if (apk != null) apk.delete();
        imported.remove(entry);
        saveLibrary();
        refreshList();
    }

    private File getApkFile(ApkEntry entry) {
        if (entry == null || entry.uri == null) return null;
        String filename = Uri.parse(entry.uri).getLastPathSegment();
        if (filename == null || filename.contains("/") || filename.contains("\\")) return null;
        return new File(new File(getFilesDir(), "imports"), filename);
    }

    private boolean isVirtualInstalled(String packageName) {
        if (packageName == null || packageName.isEmpty()) return false;
        try { return BlackBoxCore.get().isInstalled(packageName, 0); }
        catch (Throwable ignored) { return false; }
    }

    private void loadLibrary() {
        imported.clear();
        try {
            JSONArray array = new JSONArray(prefs.getString("items", "[]"));
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.getJSONObject(i);
                String uri = item.optString("uri", "");
                String filename = uri.isEmpty() ? null : Uri.parse(uri).getLastPathSegment();
                File apk = filename == null ? null : new File(new File(getFilesDir(), "imports"), filename);
                if (apk != null && apk.isFile()) {
                    imported.add(new ApkEntry(item.optString("label", "App"),
                            item.optString("package", ""), uri));
                }
            }
        } catch (Exception ignored) { }
    }

    private void saveLibrary() {
        JSONArray array = new JSONArray();
        try {
            for (ApkEntry entry : imported) {
                JSONObject item = new JSONObject();
                item.put("label", entry.label);
                item.put("package", entry.packageName);
                item.put("uri", entry.uri);
                array.put(item);
            }
            prefs.edit().putString("items", array.toString()).commit();
        } catch (Exception ignored) { }
    }

    private Button button(String label, boolean primary) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(11);
        b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setTextColor(primary ? Color.rgb(7, 18, 29) : WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(primary ? ACCENT : Color.rgb(53, 64, 82)));
        return b;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
