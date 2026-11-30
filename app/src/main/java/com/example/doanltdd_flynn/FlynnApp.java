package com.example.trangcanhan;

import android.app.Application;
import androidx.appcompat.app.AppCompatDelegate;

public class FlynnApp extends Application {
    @Override public void onCreate() {
        super.onCreate();
        boolean dark = AppPrefs.get(this).getBoolean(AppPrefs.DARK, false);
        AppCompatDelegate.setDefaultNightMode(dark ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_NO);
    }
}
