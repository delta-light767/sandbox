package com.phantomspace.app;

import android.app.Application;
import android.content.Context;
import android.util.Log;

import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.app.configuration.ClientConfiguration;

public class PhantomApplication extends Application {
    private static final String TAG = "PhantomSpaceRuntime";

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        try {
            BlackBoxCore.get().closeCodeInit();
            BlackBoxCore.get().onBeforeMainApplicationAttach(this, base);
            BlackBoxCore.get().doAttachBaseContext(base, new ClientConfiguration() {
                @Override
                public String getHostPackageName() {
                    return base.getPackageName();
                }

                @Override
                public boolean isEnableDaemonService() {
                    return false;
                }

                @Override
                public boolean isEnableLauncherActivity() {
                    return true;
                }
            });
            BlackBoxCore.get().onAfterMainApplicationAttach(this, base);
        } catch (Throwable error) {
            Log.e(TAG, "Virtual runtime attach failed", error);
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            BlackBoxCore.get().doCreate();
            Log.i(TAG, "Embedded virtual runtime initialized");
        } catch (Throwable error) {
            Log.e(TAG, "Virtual runtime initialization failed", error);
        }
    }
}
