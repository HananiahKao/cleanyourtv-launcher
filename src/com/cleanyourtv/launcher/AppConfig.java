package com.cleanyourtv.launcher;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

// Which apps appear in the grid, and in what order, chosen via AppPickerActivity
// and persisted here. Falls back to DEFAULT_PACKAGES on first run.
final class AppConfig {

    private static final String PREFS_NAME = "cleanyourtv_launcher";
    private static final String KEY_SELECTED = "selected_packages";
    private static final String SEPARATOR = "|";

    static final String[] DEFAULT_PACKAGES = {
            "com.google.android.youtube.tv",
            "com.android.tv.settings",
            "com.termux"
    };

    private AppConfig() {}

    static List<String> loadSelected(Context context) {
        String raw = prefs(context).getString(KEY_SELECTED, null);
        if (raw == null || raw.isEmpty()) {
            List<String> defaults = new ArrayList<>();
            Collections.addAll(defaults, DEFAULT_PACKAGES);
            return defaults;
        }
        List<String> packages = new ArrayList<>(Arrays.asList(raw.split("\\" + SEPARATOR)));
        packages.removeIf(String::isEmpty);
        return packages;
    }

    private static void saveSelected(Context context, List<String> packages) {
        prefs(context).edit().putString(KEY_SELECTED, String.join(SEPARATOR, packages)).apply();
    }

    // Returns the new selection state for the package after toggling.
    static boolean toggle(Context context, String packageName) {
        List<String> selected = loadSelected(context);
        boolean nowSelected;
        if (selected.contains(packageName)) {
            selected.remove(packageName);
            nowSelected = false;
        } else {
            selected.add(packageName);
            nowSelected = true;
        }
        saveSelected(context, selected);
        return nowSelected;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
