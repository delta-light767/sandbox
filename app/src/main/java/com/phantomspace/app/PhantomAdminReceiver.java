package com.phantomspace.app;

import android.app.admin.DeviceAdminReceiver;
import android.app.admin.DevicePolicyManager;
import android.content.Context;
import android.content.Intent;

public class PhantomAdminReceiver extends DeviceAdminReceiver {
    @Override
    public void onProfileProvisioningComplete(Context context, Intent intent) {
        super.onProfileProvisioningComplete(context, intent);
        DevicePolicyManager dpm =
                (DevicePolicyManager) context.getSystemService(Context.DEVICE_POLICY_SERVICE);
        if (dpm != null) {
            try {
                dpm.setProfileName(getWho(context), "PHANTOM SPACE");
                dpm.setOrganizationName(getWho(context), "PHANTOM SPACE");
            } catch (SecurityException ignored) {
                // Android OEM policy may restrict cosmetic profile naming.
            }
        }
    }
}
