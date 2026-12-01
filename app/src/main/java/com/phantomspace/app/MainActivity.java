package com.phantomspace.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.UserManager;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(9, 13, 23);
    private static final int PANEL = Color.rgb(21, 29, 43);
    private static final int ACCENT = Color.rgb(91, 190, 255);
    private static final int WHITE = Color.rgb(239, 245, 252);
    private static final int MUTED = Color.rgb(157, 170, 190);
    private static final int REQUEST_PROFILE = 4102;

    private DevicePolicyManager dpm;
    private LinearLayout content;
    private TextView status;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        dpm = (DevicePolicyManager) getSystemService(DEVICE_POLICY_SERVICE);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        render();
    }

    @Override protected void onResume() {
        super.onResume();
        if (content != null) refreshStatus();
    }

    private void render() {
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(20), dp(24), dp(20), dp(16));
        shell.setBackgroundColor(BG);

        TextView brand = text("PHANTOM SPACE", 13, ACCENT, true);
        brand.setLetterSpacing(.16f);
        shell.addView(brand);

        TextView subtitle = text("PRIVATE WORK PROFILE", 10, MUTED, true);
        subtitle.setPadding(0, dp(6), 0, dp(18));
        shell.addView(subtitle);

        ScrollView scroll = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content);
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(shell);

        TextView heading = text("Your separate space.", 27, WHITE, true);
        content.addView(heading);
        TextView intro = text("Create an Android-managed work profile to keep supported apps and their data separate from your personal profile. Android controls the profile and its app installation process.", 14, MUTED, false);
        intro.setPadding(0, dp(9), 0, dp(18));
        content.addView(intro);

        status = text("", 14, WHITE, false);
        addPanel("PROFILE STATUS", status);

        Button setup = button("CREATE PRIVATE WORK PROFILE", true);
        setup.setOnClickListener(v -> beginProvisioning());
        addButton(content, setup);

        Button settings = button("OPEN ANDROID PROFILE SETTINGS", false);
        settings.setOnClickListener(v -> openProfileSettings());
        addButton(content, settings);

        Button play = button("OPEN PLAY STORE IN THIS PROFILE", false);
        play.setOnClickListener(v -> openWorkPlayStore());
        addButton(content, play);

        addPanel("HOW TO OPEN YOUR PRIVATE APPS",
                text("After setup, Android adds a Work section to the app launcher. Open apps from that Work section. PHANTOM SPACE must also be opened from Work to launch the Play Store belonging to that profile.", 13, MUTED, false));

        addPanel("IMPORTANT",
                text("This is a real Android work profile, not a second Android operating system. App windows are managed by Android and may appear alongside personal apps. Managed Google Play availability depends on valid Android Enterprise provisioning; this app does not create an enterprise account or bypass Google's enrollment requirements.", 12, MUTED, false));

        refreshStatus();
    }

    private void refreshStatus() {
        boolean managedFeature = getPackageManager().hasSystemFeature(PackageManager.FEATURE_MANAGED_USERS);
        boolean profileOwner = dpm != null && dpm.isProfileOwnerApp(getPackageName());
        boolean thisIsManagedProfile = false;
        try {
            UserManager um = (UserManager) getSystemService(USER_SERVICE);
            thisIsManagedProfile = um != null && um.isManagedProfile();
        } catch (Exception ignored) { }

        if (profileOwner || thisIsManagedProfile) {
            status.setText("ACTIVE — PHANTOM SPACE is running inside the managed profile.");
        } else if (!managedFeature) {
            status.setText("UNAVAILABLE — this Android build does not report managed-profile support.");
        } else {
            status.setText("NOT SET UP — create the Android work profile to begin.");
        }
    }

    private void beginProvisioning() {
        if (dpm == null) {
            toast("Android Device Policy service is unavailable.");
            return;
        }
        if (dpm.isProfileOwnerApp(getPackageName())) {
            toast("PHANTOM SPACE is already running inside the private profile.");
            return;
        }
        if (!getPackageManager().hasSystemFeature(PackageManager.FEATURE_MANAGED_USERS)) {
            toast("This device does not report Android managed-profile support.");
            return;
        }
        if (!dpm.isProvisioningAllowed(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE)) {
            showProvisioningDiagnostics();
            return;
        }

        ComponentName admin = new ComponentName(this, PhantomAdminReceiver.class);
        Intent provisioning = new Intent(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE);
        provisioning.putExtra(DevicePolicyManager.EXTRA_PROVISIONING_DEVICE_ADMIN_COMPONENT_NAME,
                admin.flattenToString());

        if (provisioning.resolveActivity(getPackageManager()) == null) {
            toast("Android has no managed-profile setup activity available.");
            return;
        }
        try {
            startActivityForResult(provisioning, REQUEST_PROFILE);
        } catch (Exception e) {
            toast("Could not start Android profile setup: " + e.getClass().getSimpleName());
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_PROFILE) {
            if (resultCode == RESULT_OK) {
                toast("Android provisioning returned successfully. Open PHANTOM SPACE from the Work section of your launcher.");
            } else {
                toast("Profile setup was cancelled or could not complete. No profile was created by this app.");
            }
            refreshStatus();
        }
    }


    private void showProvisioningDiagnostics() {
        UserManager um = (UserManager) getSystemService(USER_SERVICE);
        boolean allowed = dpm != null && dpm.isProvisioningAllowed(DevicePolicyManager.ACTION_PROVISION_MANAGED_PROFILE);
        boolean managedFeature = getPackageManager().hasSystemFeature(PackageManager.FEATURE_MANAGED_USERS);
        boolean noAddManaged = false;
        boolean noAddUser = false;
        boolean noAddPrivate = false;
        boolean managedProfile = false;
        if (um != null) {
            noAddManaged = um.hasUserRestriction(UserManager.DISALLOW_ADD_MANAGED_PROFILE);
            noAddUser = um.hasUserRestriction(UserManager.DISALLOW_ADD_USER);
            managedProfile = um.isManagedProfile();
            if (android.os.Build.VERSION.SDK_INT >= 35) {
                noAddPrivate = um.hasUserRestriction(UserManager.DISALLOW_ADD_PRIVATE_PROFILE);
            }
        }
        ComponentName admin = new ComponentName(this, PhantomAdminReceiver.class);
        boolean adminActive = dpm != null && dpm.isAdminActive(admin);
        String report = "Provisioning allowed: " + allowed
                + "\nManaged-user feature: " + managedFeature
                + "\nThis app is active device admin: " + adminActive
                + "\nAlready a managed profile: " + managedProfile
                + "\nRestriction no_add_managed_profile: " + noAddManaged
                + "\nRestriction no_add_user: " + noAddUser
                + "\nRestriction no_add_private_profile: " + noAddPrivate
                + "\n\nThese checks show restrictions visible to this app. Samsung or system provisioning policy may impose additional limits.";
        new AlertDialog.Builder(this).setTitle("Work profile diagnostics")
                .setMessage(report).setPositiveButton("OK", null).show();
    }

    private void openProfileSettings() {
        try {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        } catch (Exception e) {
            toast("Android Settings could not be opened.");
        }
    }

    private void openWorkPlayStore() {
        if (dpm == null || !dpm.isProfileOwnerApp(getPackageName())) {
            toast("Open PHANTOM SPACE from the Work section first. This prevents opening your personal Play Store by mistake.");
            return;
        }
        Intent launch = getPackageManager().getLaunchIntentForPackage("com.android.vending");
        if (launch == null) {
            toast("Play Store is not installed or enabled in this work profile. Managed Play requires supported enterprise provisioning.");
            return;
        }
        try {
            startActivity(launch);
        } catch (Exception e) {
            toast("The work-profile Play Store could not be opened.");
        }
    }

    private void addPanel(String title, TextView body) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(15), dp(13), dp(15), dp(13));
        panel.setBackgroundColor(PANEL);
        TextView label = text(title, 10, ACCENT, true);
        label.setLetterSpacing(.08f);
        panel.addView(label);
        body.setPadding(0, dp(7), 0, 0);
        panel.addView(body);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.bottomMargin = dp(11);
        content.addView(panel, p);
    }

    private void addPanel(String title, TextView body, boolean unused) {
        addPanel(title, body);
    }

    private void addButton(LinearLayout parent, Button button) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(50));
        p.bottomMargin = dp(9);
        parent.addView(button, p);
    }

    private Button button(String label, boolean primary) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(WHITE);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                primary ? Color.rgb(28, 105, 163) : PANEL));
        return b;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.START);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
