package com.yuhaojun.douyinadskipper;

import android.content.Context;
import android.content.SharedPreferences;

final class SettingsStore {
    private static final String PREFS_NAME = "action_settings";
    private static final String KEY_AUTO_NEXT_AFTER_FEEDBACK = "auto_next_after_feedback";

    private SettingsStore() {
    }

    static boolean isAutoNextAfterFeedback(Context context) {
        return prefs(context).getBoolean(KEY_AUTO_NEXT_AFTER_FEEDBACK, false);
    }

    static void setAutoNextAfterFeedback(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_AUTO_NEXT_AFTER_FEEDBACK, enabled).apply();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
