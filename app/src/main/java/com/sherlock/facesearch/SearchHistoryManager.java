package com.sherlock.facesearch;

import android.content.Context;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Stores recent face search records locally on the device.
 */
public final class SearchHistoryManager {

    private static final String PREF_NAME = "sherlock_history";
    private static final String KEY_ENTRIES = "entries";
    private static final int MAX_ITEMS = 8;

    private SearchHistoryManager() {}

    public static void addEntry(Context context, String engineName, int faceCount) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String existing = prefs.getString(KEY_ENTRIES, "");
        String timestamp = new SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(new Date());
        String newEntry = timestamp + " — " + engineName + " (" + faceCount + " yüz)";

        List<String> list = new ArrayList<>();
        list.add(newEntry);
        if (!existing.isEmpty()) {
            for (String line : existing.split("\n")) {
                if (!line.trim().isEmpty() && list.size() < MAX_ITEMS) {
                    list.add(line);
                }
            }
        }
        prefs.edit().putString(KEY_ENTRIES, String.join("\n", list)).apply();
    }

    public static String getFormattedHistory(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getString(KEY_ENTRIES, "");
    }
}
