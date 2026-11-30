package com.phantomspace.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final String SECURE_FOLDER_PACKAGE = "com.samsung.knox.securefolder";
    private static final int PICK_APK = 41;
    private int bg = Color.rgb(8, 13, 25);
    private int panel = Color.rgb(19, 29, 48);
    private int accent = Color.rgb(66, 177, 255);
    private int primary = Color.rgb(239, 245, 255);
    private int muted = Color.rgb(154, 171, 194);

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        getWindow().getDecorView().setSystemUiVisibility(0);
        buildDashboard();
    }

    private void buildDashboard() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(bg);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(28), dp(22), dp(30));
        scroll.addView(root);

        TextView eyebrow = text("PRIVATE ENVIRONMENT MANAGER", 11, accent, true);
        eyebrow.setLetterSpacing(0.12f);
        root.addView(eyebrow);

        TextView title = text("PHANTOM\nSPACE", 35, primary, true);
        title.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        title.setPadding(0, dp(8), 0, dp(2));
        root.addView(title);

        TextView subtitle = text("Your private apps. Your own space.", 14, muted, false);
        root.addView(subtitle);

        View gap = new View(this);
        root.addView(gap, new LinearLayout.LayoutParams(1, dp(26)));

        LinearLayout status = card();
        TextView statusTitle = text("SAMSUNG SECURE FOLDER", 12, accent, true);
        status.addView(statusTitle);
        boolean available = isSecureFolderLaunchable();
        TextView statusValue = text(
            available ? "Detected on this device" : "Not detected from this app",
            19, primary, true);
        statusValue.setPadding(0, dp(9), 0, dp(5));
        status.addView(statusValue);
        status.addView(text(
            available
                ? "Open Samsung's protected environment below. PHANTOM SPACE does not replace or bypass its security."
                : "Secure Folder may be unavailable, disabled, or not yet configured on this firmware. Check Samsung settings.",
            13, muted, false));
        root.addView(status, params(0, -2, 0, 0, 0, 16));

        addAction(root, "OPEN SECURE FOLDER", "Launch Samsung's native protected space", true, this::openSecureFolder);
        addAction(root, "SET UP SECURE FOLDER", "Find the feature in Samsung settings", false, this::openSecuritySettings);
        addAction(root, "APK INSTALLATION GUIDE", "Learn how to add an APK safely to the private space", false, this::showApkGuide);
        addAction(root, "CHOOSE APK FILE", "Select an APK and view the supported next steps", false, this::pickApk);

        TextView note = text("IMPORTANT", 11, accent, true);
        note.setPadding(0, dp(22), 0, dp(7));
        root.addView(note);
        root.addView(text(
            "Android does not provide ordinary apps with permission to silently install apps inside Samsung Secure Folder. Install apps using the Play Store opened inside Secure Folder, or Samsung's own Add apps / My Files flow.",
            12, muted, false));

        TextView footer = text("PHANTOM SPACE  •  VERSION 1.0.0", 10, muted, true);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(28), 0, 0);
        root.addView(footer);

        setContentView(scroll);
    }

    private void addAction(LinearLayout root, String label, String description, boolean highlighted, Runnable action) {
        LinearLayout item = card();
        item.setOrientation(LinearLayout.VERTICAL);
        TextView heading = text(label, 14, highlighted ? accent : primary, true);
        item.addView(heading);
        TextView detail = text(description, 12, muted, false);
        detail.setPadding(0, dp(5), 0, 0);
        item.addView(detail);
        item.setClickable(true);
        item.setFocusable(true);
        item.setOnClickListener(v -> action.run());
        root.addView(item, params(0, -2, 0, 0, 0, 10));
    }

    private void openSecureFolder() {
        try {
            Intent launch = getPackageManager().getLaunchIntentForPackage(SECURE_FOLDER_PACKAGE);
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(launch);
                return;
            }
        } catch (Exception ignored) { }
        new AlertDialog.Builder(this)
            .setTitle("Secure Folder was not detected")
            .setMessage("Open Settings → Security and privacy → More security settings → Secure Folder. If it is missing, your A15 firmware or regional variant may not expose the feature.")
            .setPositiveButton("Open security settings", (d, w) -> openSecuritySettings())
            .setNegativeButton("Close", null)
            .show();
    }

    private void openSecuritySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_SECURITY_SETTINGS));
        } catch (Exception e) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    private void showApkGuide() {
        new AlertDialog.Builder(this)
            .setTitle("Install an APK in Secure Folder")
            .setMessage("1. Open Secure Folder and unlock it.\n\n2. Open the Play Store inside Secure Folder to install apps there independently.\n\n3. For an APK file, use Secure Folder → Add files to copy the APK into the protected space.\n\n4. Open My Files inside Secure Folder and tap the APK if Samsung's installation flow allows it.\n\nOnly use APKs from sources you trust. Some apps may refuse to run in a protected or modified environment.")
            .setPositiveButton("Got it", null)
            .show();
    }

    private void pickApk() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/vnd.android.package-archive");
        try {
            startActivityForResult(intent, PICK_APK);
        } catch (Exception e) {
            Toast.makeText(this, "No file picker is available.", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK_APK || result != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        String name = uri.getLastPathSegment();
        new AlertDialog.Builder(this)
            .setTitle("APK selected")
            .setMessage("Selected file: " + (name == null ? "APK file" : name) +
                "\n\nPHANTOM SPACE cannot install this directly into Samsung Secure Folder. Open Secure Folder → Add files to place it inside, then use My Files there to continue.")
            .setPositiveButton("Open Secure Folder", (d, w) -> openSecureFolder())
            .setNegativeButton("Close", null)
            .show();
    }

    private boolean isSecureFolderLaunchable() {
        try {
            return getPackageManager().getLaunchIntentForPackage(SECURE_FOLDER_PACKAGE) != null;
        } catch (Exception e) {
            return false;
        }
    }

    private LinearLayout card() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(17), dp(16), dp(17), dp(16));
        box.setBackgroundColor(panel);
        return box;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private LinearLayout.LayoutParams params(int width, int height, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
            width == 0 ? -1 : width, height);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
