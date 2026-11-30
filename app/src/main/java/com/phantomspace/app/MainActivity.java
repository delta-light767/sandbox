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
import android.view.View;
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

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.entity.pm.InstallResult;

public class MainActivity extends Activity {
    private static final int PICK_APK = 410;
    private static final int BG = Color.rgb(7, 11, 21);
    private static final int PANEL = Color.rgb(17, 25, 42);
    private static final int ACCENT = Color.rgb(77, 190, 255);
    private static final int WHITE = Color.rgb(239, 245, 255);
    private static final int MUTED = Color.rgb(145, 162, 187);

    private LinearLayout root;
    private String activeTab = "home";
    private SharedPreferences prefs;
    private final ArrayList<ApkEntry> imported = new ArrayList<>();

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

    private void render() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(28));
        scroll.addView(root);

        TextView brand = text("PHANTOM SPACE  /  VIRTUAL APP ENVIRONMENT", 10, ACCENT, true);
        brand.setLetterSpacing(.08f);
        root.addView(brand);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading = text("PHANTOM\nSPACE", 32, WHITE, true);
        heading.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        header.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
        TextView mode = text("EMBEDDED\nRUNTIME", 10, ACCENT, true);
        mode.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        header.addView(mode);
        root.addView(header);

        TextView subtitle = text("Install and run compatible apps inside this space.", 13, MUTED, false);
        subtitle.setPadding(0, dp(5), 0, dp(18));
        root.addView(subtitle);

        addNavigation();
        if ("library".equals(activeTab)) showLibrary();
        else if ("import".equals(activeTab)) showImport();
        else showHome();

        TextView footer = text("PRIVATE VIRTUAL LIBRARY  •  v1.2.0", 10, MUTED, true);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(25), 0, 0);
        root.addView(footer);
        setContentView(scroll);
    }

    private void addNavigation() {
        LinearLayout nav = new LinearLayout(this);
        nav.setPadding(dp(4), dp(4), dp(4), dp(4));
        nav.setBackgroundColor(PANEL);
        addNavButton(nav, "HOME", "home");
        addNavButton(nav, "MY APPS", "library");
        addNavButton(nav, "IMPORT APK", "import");
        root.addView(nav, margin(-1, dp(48), 0, 0, 0, 18));
    }

    private void addNavButton(LinearLayout nav, String label, String tab) {
        TextView b = text(label, 10, activeTab.equals(tab) ? ACCENT : MUTED, true);
        b.setGravity(Gravity.CENTER);
        b.setOnClickListener(v -> { activeTab = tab; render(); });
        nav.addView(b, new LinearLayout.LayoutParams(0, -1, 1));
    }

    private void showHome() {
        int installed = countVirtualInstalled();
        addMetricCard("VIRTUAL APPS", installed + " installed inside PHANTOM SPACE",
                imported.size() + " APK files in your private import library");
        addAction("IMPORT & INSTALL APK", "Choose a package and install it into the virtual environment", true,
                () -> { activeTab = "import"; render(); });
        addAction("OPEN MY APPS", "Launch applications from inside PHANTOM SPACE", false,
                () -> { activeTab = "library"; render(); });

        section("HOW THIS SPACE WORKS");
        addInfoCard("Internal installation",
                "PHANTOM SPACE uses its embedded virtual package manager. Imported APKs are installed into the container's private package store, not Android's normal app installer.");
        addInfoCard("Separate app data",
                "The virtual runtime keeps app data in its own managed storage, separate from a normal installation of the same package. Compatibility varies by app.");
        addInfoCard("Compatibility note",
                "Apps that depend on Play Integrity, DRM, advanced Google Play services, hardware-backed security, or unsupported native features may not work in a third-party container.");
    }

    private void showLibrary() {
        section("INSTALLED INSIDE PHANTOM SPACE");
        if (imported.isEmpty()) {
            addInfoCard("Your virtual library is empty",
                    "Choose IMPORT APK. PHANTOM SPACE will import the APK and attempt to install it inside the embedded runtime.");
        }
        for (ApkEntry entry : imported) {
            boolean installed = isVirtualInstalled(entry.packageName);
            LinearLayout card = card();
            card.addView(text(entry.label, 15, WHITE, true));
            card.addView(text(entry.packageName + (installed ? "\nINSTALLED IN VIRTUAL SPACE" : "\nIMPORTED — INSTALLATION NEEDED"),
                    11, installed ? ACCENT : MUTED, false));

            LinearLayout actions = new LinearLayout(this);
            Button open = button(installed ? "OPEN INSIDE" : "INSTALL INSIDE", true);
            open.setOnClickListener(v -> {
                if (isVirtualInstalled(entry.packageName)) launchVirtualApp(entry.packageName);
                else installEntry(entry);
            });
            Button remove = button("REMOVE", false);
            remove.setOnClickListener(v -> removeEntry(entry));
            actions.addView(open, new LinearLayout.LayoutParams(0, dp(44), 1));
            actions.addView(remove, new LinearLayout.LayoutParams(0, dp(44), 1));
            card.addView(actions);
            root.addView(card, margin(-1, -2, 0, 0, 0, 10));
        }
    }

    private void showImport() {
        section("IMPORT INTO YOUR VIRTUAL SPACE");
        addInfoCard("This is the internal install workflow",
                "Select an APK. PHANTOM SPACE copies it into private storage and calls the embedded virtual package manager to install it. Android's external package installer is not used.");
        addAction("CHOOSE APK FILE", "Import and install an .apk inside PHANTOM SPACE", true, this::pickApk);
        addInfoCard("Supported APKs",
                "Standard APKs are the first target. Split APK bundles, apps requiring Google Play certification, and some native or protected apps may need additional support.");
    }

    private void pickApk() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try { startActivityForResult(intent, PICK_APK); }
        catch (Exception e) { toast("No document picker is available."); }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK_APK || result != RESULT_OK || data == null || data.getData() == null) return;

        Uri source = data.getData();
        try {
            File dir = new File(getFilesDir(), "imports");
            if (!dir.exists() && !dir.mkdirs()) throw new Exception("Could not create private import storage");
            File apk = new File(dir, "package_" + System.currentTimeMillis() + ".apk");

            try (InputStream in = getContentResolver().openInputStream(source);
                 FileOutputStream out = new FileOutputStream(apk)) {
                if (in == null) throw new Exception("Could not read the selected file");
                byte[] buffer = new byte[8192];
                int n;
                while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
            }

            PackageInfo info = getPackageManager().getPackageArchiveInfo(apk.getAbsolutePath(), 0);
            if (info == null || info.applicationInfo == null) {
                apk.delete();
                throw new Exception("The selected file is not a readable Android APK");
            }
            info.applicationInfo.sourceDir = apk.getAbsolutePath();
            info.applicationInfo.publicSourceDir = apk.getAbsolutePath();
            String label = getPackageManager().getApplicationLabel(info.applicationInfo).toString();
            ApkEntry entry = new ApkEntry(label, info.packageName, Uri.fromFile(apk).toString());
            imported.add(entry);
            saveLibrary();
            activeTab = "library";
            render();
            installEntry(entry);
        } catch (Exception e) {
            new AlertDialog.Builder(this).setTitle("APK import failed")
                    .setMessage(e.getMessage() == null ? "The file could not be imported." : e.getMessage())
                    .setPositiveButton("OK", null).show();
        }
    }

    private void installEntry(ApkEntry entry) {
        File apk = getApkFile(entry);
        if (apk == null || !apk.isFile()) {
            toast("The imported APK is missing. Import it again.");
            return;
        }
        toast("Installing " + entry.label + " inside PHANTOM SPACE…");
        new Thread(() -> {
            String failure = null;
            try {
                InstallResult result = BlackBoxCore.get().installPackageAsUser(apk, 0);
                if (result == null) failure = "The virtual package manager returned no result.";
                else if (!result.success) failure = result.msg == null ? "Virtual installation failed." : result.msg;
            } catch (Throwable error) {
                failure = error.getClass().getSimpleName() + ": " + error.getMessage();
            }
            final String message = failure;
            runOnUiThread(() -> {
                if (message == null) {
                    toast(entry.label + " is installed inside PHANTOM SPACE.");
                } else {
                    new AlertDialog.Builder(this).setTitle("Virtual installation failed")
                            .setMessage(message + "\n\nThe app was not sent to Android's normal installer.")
                            .setPositiveButton("OK", null).show();
                }
                render();
            });
        }).start();
    }

    private void launchVirtualApp(String packageName) {
        try {
            Intent launch = BlackBoxCore.getBPackageManager().getLaunchIntentForPackage(packageName, 0);
            if (launch == null) {
                toast("No launchable activity was found in the virtual package.");
                return;
            }
            BlackBoxCore.get().startActivity(launch, 0);
        } catch (Throwable error) {
            new AlertDialog.Builder(this).setTitle("Virtual launch failed")
                    .setMessage(error.getMessage() == null ? "The container could not start this app." : error.getMessage())
                    .setPositiveButton("OK", null).show();
        }
    }

    private void removeEntry(ApkEntry entry) {
        try {
            if (isVirtualInstalled(entry.packageName)) {
                BlackBoxCore.get().uninstallPackageAsUser(entry.packageName, 0);
            }
        } catch (Throwable ignored) { }
        File apk = getApkFile(entry);
        if (apk != null) apk.delete();
        imported.remove(entry);
        saveLibrary();
        render();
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

    private int countVirtualInstalled() {
        int count = 0;
        for (ApkEntry entry : imported) if (isVirtualInstalled(entry.packageName)) count++;
        return count;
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
                    imported.add(new ApkEntry(item.optString("label", "Imported APK"),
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
            prefs.edit().putString("items", array.toString()).apply();
        } catch (Exception ignored) { }
    }

    private void section(String value) {
        TextView title = text(value, 11, ACCENT, true);
        title.setLetterSpacing(.08f);
        title.setPadding(0, dp(7), 0, dp(10));
        root.addView(title);
    }

    private void addMetricCard(String title, String value, String detail) {
        LinearLayout box = card();
        box.addView(text(title, 10, ACCENT, true));
        box.addView(text(value, 21, WHITE, true));
        box.addView(text(detail, 12, MUTED, false));
        root.addView(box, margin(-1, -2, 0, 0, 0, 16));
    }

    private void addInfoCard(String title, String body) {
        LinearLayout box = card();
        box.addView(text(title, 14, WHITE, true));
        TextView detail = text(body, 12, MUTED, false);
        detail.setPadding(0, dp(6), 0, 0);
        box.addView(detail);
        root.addView(box, margin(-1, -2, 0, 0, 0, 10));
    }

    private void addAction(String title, String detail, boolean primary, Runnable action) {
        LinearLayout box = card();
        box.addView(text(title, 13, primary ? ACCENT : WHITE, true));
        TextView subtitle = text(detail, 11, MUTED, false);
        subtitle.setPadding(0, dp(5), 0, 0);
        box.addView(subtitle);
        box.setClickable(true);
        box.setFocusable(true);
        box.setOnClickListener(v -> action.run());
        root.addView(box, margin(-1, -2, 0, 0, 0, 10));
    }

    private LinearLayout card() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(15), dp(14), dp(15), dp(14));
        box.setBackgroundColor(PANEL);
        return box;
    }

    private Button button(String label, boolean primary) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(10);
        button.setAllCaps(true);
        button.setTextColor(primary ? Color.rgb(4, 15, 27) : WHITE);
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(primary ? ACCENT : PANEL));
        return button;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private LinearLayout.LayoutParams margin(int width, int height, int left, int top, int right, int bottom) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(width, height);
        params.setMargins(dp(left), dp(top), dp(right), dp(bottom));
        return params;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
