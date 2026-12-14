package com.nirman.app;

import android.app.Application;
import android.preference.PreferenceManager;

import org.osmdroid.config.Configuration;

public class NirmanApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();

        // osmdroid setup: give it a User-Agent (OSM tile servers reject requests without one)
        // and point its tile cache at this app's own cache dir so no WRITE_EXTERNAL_STORAGE
        // permission is needed. No API key, no billing, no SHA-1 registration - unlike the
        // Google Maps SDK this project used before, this "just works" the same way the
        // Flutter sibling app's flutter_map + OpenStreetMap setup does.
        Configuration.getInstance().load(this, PreferenceManager.getDefaultSharedPreferences(this));
        Configuration.getInstance().setUserAgentValue(BuildConfig.APPLICATION_ID);
        Configuration.getInstance().setOsmdroidBasePath(getCacheDir());
        Configuration.getInstance().setOsmdroidTileCache(getCacheDir());
    }
}
