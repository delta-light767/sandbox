package com.phantomspace.app;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.StatFs;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(10, 14, 24);
    private static final int PANEL = Color.rgb(22, 29, 43);
    private static final int ACCENT = Color.rgb(91, 190, 255);
    private static final int WHITE = Color.rgb(240, 245, 252);
    private static final int MUTED = Color.rgb(151, 164, 184);
    private LinearLayout content;
    private String latestReport = "";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        render();
    }

    private void render() {
        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setPadding(dp(18), dp(22), dp(18), dp(14));
        shell.setBackgroundColor(BG);

        TextView brand = text("PHANTOM SPACE", 12, ACCENT, true);
        brand.setLetterSpacing(.14f);
        shell.addView(brand);

        TextView tagline = text("DEVICE VIRTUALIZATION DIAGNOSTIC", 10, MUTED, true);
        tagline.setPadding(0, dp(5), 0, dp(16));
        shell.addView(tagline);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content);
        shell.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        setContentView(shell);
        runDiagnostics();

        Button refresh = button("RUN CHECK AGAIN", true);
        refresh.setOnClickListener(v -> runDiagnostics());
        shell.addView(refresh, new LinearLayout.LayoutParams(-1, dp(48)));

        Button share = button("SHARE DIAGNOSTIC REPORT", false);
        share.setOnClickListener(v -> shareReport());
        LinearLayout.LayoutParams shareParams = new LinearLayout.LayoutParams(-1, dp(46));
        shareParams.topMargin = dp(8);
        shell.addView(share, shareParams);
    }

    private void runDiagnostics() {
        content.removeAllViews();

        TextView heading = text("Virtualization capability", 25, WHITE, true);
        content.addView(heading);
        TextView intro = text("A read-only check of the Android system on this phone. No root, bootloader changes, system writes or network connection are used.", 13, MUTED, false);
        intro.setPadding(0, dp(7), 0, dp(16));
        content.addView(intro);

        PackageManager pm = getPackageManager();
        boolean feature = pm.hasSystemFeature("android.software.virtualization_framework");
        AvfResult avf = inspectAvfService();

        addPanel("DEVICE", Build.MANUFACTURER + " " + Build.MODEL
                + "\nDevice code: " + Build.DEVICE
                + "\nProduct: " + Build.PRODUCT
                + "\nAndroid: " + Build.VERSION.RELEASE
                + " (API " + Build.VERSION.SDK_INT + ")");

        addPanel("PROCESSOR ABI", join(Build.SUPPORTED_ABIS)
                + "\n64-bit process: " + (android.os.Process.is64Bit() ? "Yes" : "No"));

        addPanel("ANDROID VIRTUALIZATION FEATURE",
                feature ? "DECLARED BY SYSTEM" : "NOT DECLARED BY SYSTEM");

        addPanel("VIRTUALIZATION MANAGER SERVICE", avf.serviceStatus);
        addPanel("VM CAPABILITIES", avf.capabilities);

        ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo memory = new ActivityManager.MemoryInfo();
        if (am != null) am.getMemoryInfo(memory);
        addPanel("MEMORY",
                "Available to Android: " + formatBytes(memory.availMem)
                + "\nLow-memory state: " + (memory.lowMemory ? "Yes" : "No")
                + (Build.VERSION.SDK_INT >= 16 ? "\nTotal reported RAM: " + formatBytes(memory.totalMem) : ""));

        StatFs storage = new StatFs(getFilesDir().getAbsolutePath());
        addPanel("APP STORAGE LOCATION",
                "Available: " + formatBytes(storage.getAvailableBytes())
                + "\nTotal filesystem: " + formatBytes(storage.getTotalBytes()));

        String verdict;
        if (avf.managerAvailable && avf.nonProtected) {
            verdict = "AVF manager and non-protected VM capability are visible. This is a positive prerequisite only; it does not prove that a complete Android guest OS can boot or that a normal APK is authorized to create one.";
        } else if (avf.managerAvailable) {
            verdict = "An AVF manager was found, but the required general VM capability was not confirmed. A full Android guest is not established.";
        } else {
            verdict = "This Android installation does not expose an accessible AVF manager to this diagnostic app. A genuine local Android VM cannot be built as an ordinary app on the currently exposed system interfaces.";
        }
        addPanel("ASSESSMENT", verdict);

        latestReport = buildReport(feature, avf, memory, storage);
        TextView note = text("Important: a positive feature flag or manager check is not proof of full Android VM support. This diagnostic deliberately does not attempt to start a VM.", 11, MUTED, false);
        note.setPadding(0, dp(8), 0, dp(16));
        content.addView(note);
    }

    private AvfResult inspectAvfService() {
        AvfResult result = new AvfResult();
        try {
            Class<?> managerClass = Class.forName("android.system.virtualmachine.VirtualMachineManager");
            Method getSystemService = Context.class.getMethod("getSystemService", Class.class);
            Object manager = getSystemService.invoke(this, managerClass);
            if (manager == null) {
                result.serviceStatus = "API class exists, but manager service is unavailable to this app";
                result.capabilities = "Not available";
                return result;
            }

            result.managerAvailable = true;
            result.serviceStatus = "Manager returned by Android";
            Method getCapabilities = managerClass.getMethod("getCapabilities");
            int capabilities = ((Number) getCapabilities.invoke(manager)).intValue();

            int protectedFlag = readCapabilityFlag(managerClass, "CAPABILITY_PROTECTED_VM");
            int normalFlag = readCapabilityFlag(managerClass, "CAPABILITY_NON_PROTECTED_VM");
            result.protectedVm = protectedFlag != 0 && (capabilities & protectedFlag) != 0;
            result.nonProtected = normalFlag != 0 && (capabilities & normalFlag) != 0;
            result.capabilities = "Raw value: " + capabilities
                    + " (0x" + Integer.toHexString(capabilities).toUpperCase(Locale.ROOT) + ")"
                    + "\nProtected VM: " + yesNo(result.protectedVm)
                    + "\nNon-protected VM: " + yesNo(result.nonProtected);
        } catch (ClassNotFoundException e) {
            result.serviceStatus = "AVF Java manager API class is not present";
            result.capabilities = "Not available";
        } catch (SecurityException e) {
            result.serviceStatus = "Access blocked by Android permissions";
            result.capabilities = "Not readable by this app";
        } catch (Exception e) {
            result.serviceStatus = "Could not access manager: " + e.getClass().getSimpleName();
            result.capabilities = "Not confirmed";
        }
        return result;
    }

    private int readCapabilityFlag(Class<?> type, String name) {
        try {
            Field field = type.getField(name);
            return field.getInt(null);
        } catch (Exception ignored) {
            return 0;
        }
    }

    private String buildReport(boolean feature, AvfResult avf,
                               ActivityManager.MemoryInfo memory, StatFs storage) {
        return "PHANTOM SPACE — DEVICE DIAGNOSTIC\n"
                + "Manufacturer: " + Build.MANUFACTURER + "\n"
                + "Model: " + Build.MODEL + "\n"
                + "Device: " + Build.DEVICE + "\n"
                + "Product: " + Build.PRODUCT + "\n"
                + "Android: " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\n"
                + "ABIs: " + join(Build.SUPPORTED_ABIS) + "\n"
                + "64-bit process: " + android.os.Process.is64Bit() + "\n"
                + "AVF feature declared: " + feature + "\n"
                + "AVF manager: " + avf.serviceStatus + "\n"
                + "AVF capabilities: " + avf.capabilities.replace("\n", "; ") + "\n"
                + "Available RAM: " + formatBytes(memory.availMem) + "\n"
                + "Total RAM: " + formatBytes(memory.totalMem) + "\n"
                + "Available app filesystem: " + formatBytes(storage.getAvailableBytes()) + "\n"
                + "No VM was started. No system settings were changed.\n";
    }

    private void shareReport() {
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_SUBJECT, "PHANTOM SPACE device diagnostic");
        intent.putExtra(Intent.EXTRA_TEXT, latestReport);
        startActivity(Intent.createChooser(intent, "Share diagnostic report"));
    }

    private void addPanel(String title, String value) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14), dp(12), dp(14), dp(12));
        panel.setBackgroundColor(PANEL);

        TextView label = text(title, 10, ACCENT, true);
        label.setLetterSpacing(.08f);
        panel.addView(label);

        TextView detail = text(value, 13, WHITE, false);
        detail.setPadding(0, dp(6), 0, 0);
        panel.addView(detail);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(9);
        content.addView(panel, params);
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.START);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private Button button(String label, boolean primary) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(WHITE);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(primary ? Color.rgb(31, 105, 160) : PANEL));
        return b;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private static String formatBytes(long bytes) {
        if (bytes < 1024L) return bytes + " B";
        double value = bytes;
        String[] units = {"B", "KB", "MB", "GB", "TB"};
        int index = 0;
        while (value >= 1024 && index < units.length - 1) {
            value /= 1024;
            index++;
        }
        return String.format(Locale.US, "%.2f %s", value, units[index]);
    }

    private static String join(String[] values) {
        if (values == null || values.length == 0) return "Unknown";
        StringBuilder result = new StringBuilder();
        for (String value : values) {
            if (result.length() > 0) result.append(", ");
            result.append(value);
        }
        return result.toString();
    }

    private static String yesNo(boolean value) {
        return value ? "Yes" : "No";
    }

    private static class AvfResult {
        String serviceStatus = "Not checked";
        String capabilities = "Not checked";
        boolean managerAvailable;
        boolean protectedVm;
        boolean nonProtected;
    }
}
