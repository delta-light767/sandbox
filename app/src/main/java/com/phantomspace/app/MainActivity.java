package com.phantomspace.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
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
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class MainActivity extends Activity {
    private static final int PICK_APK = 410;
    private static final int INSTALL_PERMISSION = 411;
    private static final int BG = Color.rgb(7, 11, 21);
    private static final int PANEL = Color.rgb(17, 25, 42);
    private static final int PANEL_2 = Color.rgb(23, 34, 55);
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
        prefs = getSharedPreferences("phantom_library", MODE_PRIVATE);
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

        TextView brand = text("PHANTOM SPACE   /   PRIVATE APP ENVIRONMENT", 10, ACCENT, true);
        brand.setLetterSpacing(.08f);
        root.addView(brand);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);
        TextView heading = text("PHANTOM\nSPACE", 32, WHITE, true);
        heading.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        header.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
        TextView version = text("HYBRID\nMODE", 10, ACCENT, true);
        version.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        header.addView(version);
        root.addView(header);

        TextView subtitle = text("A separate library for the apps you choose.", 13, MUTED, false);
        subtitle.setPadding(0, dp(5), 0, dp(18));
        root.addView(subtitle);

        addNavigation();
        if ("library".equals(activeTab)) showLibrary();
        else if ("import".equals(activeTab)) showImport();
        else showHome();

        TextView footer = text("PHANTOM SPACE  •  LOCAL LIBRARY  •  v1.1", 10, MUTED, true);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(25), 0, 0);
        root.addView(footer);
        setContentView(scroll);
    }

    private void addNavigation() {
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setPadding(dp(4), dp(4), dp(4), dp(4));
        nav.setBackgroundColor(PANEL);
        addNavButton(nav, "HOME", "home");
        addNavButton(nav, "APP LIBRARY", "library");
        addNavButton(nav, "IMPORT APK", "import");
        root.addView(nav, margin(-1, dp(48), 0, 0, 0, 18));
    }

    private void addNavButton(LinearLayout nav, String label, String tab) {
        TextView b = text(label, 10, activeTab.equals(tab) ? ACCENT : MUTED, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(7), 0, dp(7), 0);
        b.setOnClickListener(v -> { activeTab = tab; render(); });
        nav.addView(b, new LinearLayout.LayoutParams(0, -1, 1));
    }

    private void showHome() {
        int installed = getInstalledApps().size();
        addMetricCard("YOUR SPACE", imported.size() + " imported APKs", installed + " launchable apps detected on this Android profile");
        addAction("IMPORT AN APK", "Add an APK to your PHANTOM SPACE library", true, () -> pickApk());
        addAction("OPEN APP LIBRARY", "Browse imported packages and apps available on this device", false, () -> { activeTab = "library"; render(); });

        section("HYBRID RUNTIME");
        addInfoCard("Embedded runtime", "Not active in this build. An embedded container can only run compatible apps and requires a verified runtime engine. PHANTOM SPACE will not pretend an APK is running virtually when it is not.");
        addInfoCard("Android installation layer", "Imported APKs are handed to Android's official package installer. Installed apps launch through Android. This keeps the workflow compatible with normal Android security controls.");
        addInfoCard("Profile fallback", "A managed Android profile can provide OS-level app separation when configured by the device owner or administrator. A regular app cannot silently create or administer that profile.");
        Button settings = button("ANDROID SETTINGS", false);
        settings.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_SETTINGS)));
        root.addView(settings, margin(-1, dp(48), 0, 12, 0, 0));
    }

    private void showLibrary() {
        section("IMPORTED APK LIBRARY");
        if (imported.isEmpty()) addInfoCard("No imported APKs yet", "Choose Import APK to add a package file. Imported entries are stored in this app's private library until you remove them.");
        for (int i = 0; i < imported.size(); i++) {
            final ApkEntry entry = imported.get(i);
            LinearLayout card = card();
            card.addView(text(entry.label, 15, WHITE, true));
            card.addView(text(entry.packageName == null ? "Package details unavailable" : entry.packageName, 11, MUTED, false));
            LinearLayout actions = new LinearLayout(this);
            Button install = button("INSTALL", true);
            install.setOnClickListener(v -> installEntry(entry));
            Button remove = button("REMOVE", false);
            remove.setOnClickListener(v -> {
                imported.remove(entry);
                saveLibrary();
                render();
            });
            actions.addView(install, new LinearLayout.LayoutParams(0, dp(42), 1));
            actions.addView(remove, new LinearLayout.LayoutParams(0, dp(42), 1));
            card.addView(actions);
            root.addView(card, margin(-1, -2, 0, 0, 0, 10));
        }

        section("APPS ON THIS DEVICE");
        List<ApplicationInfo> apps = getInstalledApps();
        if (apps.isEmpty()) addInfoCard("No apps found", "Android did not return any launchable apps for this profile.");
        for (ApplicationInfo info : apps) {
            String label;
            try { label = getPackageManager().getApplicationLabel(info).toString(); }
            catch (Exception e) { label = info.packageName; }
            LinearLayout item = card();
            item.setOrientation(LinearLayout.HORIZONTAL);
            TextView name = text(label + "\n" + info.packageName, 13, WHITE, true);
            item.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
            Button launch = button("OPEN", true);
            String pkg = info.packageName;
            launch.setOnClickListener(v -> launchPackage(pkg));
            item.addView(launch);
            root.addView(item, margin(-1, -2, 0, 0, 0, 8));
        }
    }

    private void showImport() {
        section("ADD TO PHANTOM SPACE");
        addInfoCard("APK import", "Select an APK from your device. PHANTOM SPACE copies it into its private app storage and adds it to your library. Installation is still completed by Android's package installer.");
        addAction("CHOOSE APK FILE", "Browse device storage for an .apk package", true, () -> pickApk());
        addInfoCard("Separate app data", "Android normally allows only one installed instance of a package in the same user profile. A second independent copy requires a supported work/secondary profile or a compatible container runtime; importing an APK alone does not create a clone.");
        addInfoCard("Play Store", "This build does not embed Google Play Store inside a virtual Android system. Play Store apps that require Google services or Play Integrity may not run in third-party containers.");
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
        Uri uri = data.getData();
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            File dir = new File(getFilesDir(), "imports");
            if (!dir.exists() && !dir.mkdirs()) throw new Exception("Could not create private import storage");
            File apk = new File(dir, "package_" + System.currentTimeMillis() + ".apk");
            try (InputStream in = getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(apk)) {
                if (in == null) throw new Exception("Could not read selected file");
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
            String pkg = info.packageName;
            Uri internalUri = new Uri.Builder().scheme("content").authority("com.phantomspace.app.apkprovider").appendPath("imports").appendPath(apk.getName()).build();
            imported.add(new ApkEntry(label, pkg, internalUri.toString()));
            saveLibrary();
            activeTab = "library";
            render();
            toast("Added " + label + " to PHANTOM SPACE.");
        } catch (Exception e) {
            new AlertDialog.Builder(this).setTitle("APK import failed")
                .setMessage(e.getMessage() == null ? "The file could not be imported." : e.getMessage())
                .setPositiveButton("OK", null).show();
        }
    }

    private void installEntry(ApkEntry entry) {
        try {
            Uri uri = Uri.parse(entry.uri);
            Intent install = new Intent(Intent.ACTION_VIEW);
            install.setDataAndType(uri, "application/vnd.android.package-archive");
            install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            install.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(install);
        } catch (Exception e) {
            toast("Android could not open the package installer.");
        }
    }

    private void launchPackage(String packageName) {
        try {
            Intent launch = getPackageManager().getLaunchIntentForPackage(packageName);
            if (launch == null) { toast("This package has no launchable activity."); return; }
            startActivity(launch);
        } catch (Exception e) { toast("Unable to launch this app."); }
    }

    private List<ApplicationInfo> getInstalledApps() {
        ArrayList<ApplicationInfo> apps = new ArrayList<>();
        try {
            for (ApplicationInfo info : getPackageManager().getInstalledApplications(PackageManager.GET_META_DATA)) {
                if (getPackageManager().getLaunchIntentForPackage(info.packageName) != null) apps.add(info);
            }
            Collections.sort(apps, (a, b) -> {
                String aa = getPackageManager().getApplicationLabel(a).toString();
                String bb = getPackageManager().getApplicationLabel(b).toString();
                return aa.compareToIgnoreCase(bb);
            });
        } catch (Exception ignored) { }
        return apps;
    }

    private void loadLibrary() {
        imported.clear();
        try {
            JSONArray array = new JSONArray(prefs.getString("items", "[]"));
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.getJSONObject(i);
                String path = o.optString("uri", "");
                if (!path.isEmpty() && new File(Uri.parse(path).getPath()).exists())
                    imported.add(new ApkEntry(o.optString("label", "Imported APK"), o.optString("package", ""), path));
            }
        } catch (Exception ignored) { }
    }

    private void saveLibrary() {
        JSONArray array = new JSONArray();
        try {
            for (ApkEntry entry : imported) {
                JSONObject o = new JSONObject();
                o.put("label", entry.label);
                o.put("package", entry.packageName == null ? "" : entry.packageName);
                o.put("uri", entry.uri);
                array.put(o);
            }
            prefs.edit().putString("items", array.toString()).apply();
        } catch (Exception ignored) { }
    }

    private void section(String title) {
        TextView t = text(title, 11, ACCENT, true);
        t.setLetterSpacing(.08f);
        t.setPadding(0, dp(7), 0, dp(10));
        root.addView(t);
    }

    private void addMetricCard(String title, String value, String detail) {
        LinearLayout c = card();
        c.addView(text(title, 10, ACCENT, true));
        c.addView(text(value, 23, WHITE, true));
        c.addView(text(detail, 12, MUTED, false));
        root.addView(c, margin(-1, -2, 0, 0, 0, 16));
    }

    private void addInfoCard(String title, String body) {
        LinearLayout c = card();
        c.addView(text(title, 14, WHITE, true));
        TextView detail = text(body, 12, MUTED, false);
        detail.setPadding(0, dp(6), 0, 0);
        c.addView(detail);
        root.addView(c, margin(-1, -2, 0, 0, 0, 10));
    }

    private void addAction(String title, String detail, boolean primary, Runnable action) {
        LinearLayout c = card();
        c.addView(text(title, 13, primary ? ACCENT : WHITE, true));
        TextView d = text(detail, 11, MUTED, false);
        d.setPadding(0, dp(5), 0, 0);
        c.addView(d);
        c.setClickable(true);
        c.setFocusable(true);
        c.setOnClickListener(v -> action.run());
        root.addView(c, margin(-1, -2, 0, 0, 0, 10));
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(15), dp(14), dp(15), dp(14));
        c.setBackgroundColor(PANEL);
        return c;
    }

    private Button button(String label, boolean primary) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(10);
        b.setAllCaps(true);
        b.setTextColor(primary ? Color.rgb(4, 15, 27) : WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(primary ? ACCENT : PANEL_2));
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

    private LinearLayout.LayoutParams margin(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }
    private void toast(String message) { Toast.makeText(this, message, Toast.LENGTH_LONG).show(); }
}
