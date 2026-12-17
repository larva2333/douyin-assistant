package com.yuhaojun.douyinadskipper;

import android.content.Context;
import android.content.SharedPreferences;

final class SettingsStore {
    static final String SKIP_METHOD_SWIPE_UP = "swipe_up";
    static final String SKIP_METHOD_NOT_INTERESTED = "not_interested";
    static final int DEFAULT_WATCHDOG_INTERVAL_MINUTES = 15;
    static final int[] WATCHDOG_INTERVAL_OPTIONS_MINUTES = {1, 3, 5, 10, 15, 30};

    private static final String PREFS_NAME = "action_settings";
    private static final String KEY_AUTO_NEXT_AFTER_FEEDBACK = "auto_next_after_feedback";
    private static final String KEY_SKIP_METHOD = "skip_method";
    private static final String KEY_WATCHDOG_INTERVAL_MINUTES = "watchdog_interval_minutes";

    private SettingsStore() {
    }

    static boolean isAutoNextAfterFeedback(Context context) {
        return prefs(context).getBoolean(KEY_AUTO_NEXT_AFTER_FEEDBACK, false);
    }

    static void setAutoNextAfterFeedback(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_AUTO_NEXT_AFTER_FEEDBACK, enabled).apply();
    }

    static String getSkipMethod(Context context) {
        String method = prefs(context).getString(KEY_SKIP_METHOD, SKIP_METHOD_SWIPE_UP);
        return SKIP_METHOD_NOT_INTERESTED.equals(method)
                ? SKIP_METHOD_NOT_INTERESTED
                : SKIP_METHOD_SWIPE_UP;
    }

    static void setSkipMethod(Context context, String method) {
        prefs(context).edit()
                .putString(KEY_SKIP_METHOD,
                        SKIP_METHOD_NOT_INTERESTED.equals(method)
                                ? SKIP_METHOD_NOT_INTERESTED
                                : SKIP_METHOD_SWIPE_UP)
                .apply();
    }

    static int getWatchdogIntervalMinutes(Context context) {
        int minutes = prefs(context).getInt(
                KEY_WATCHDOG_INTERVAL_MINUTES,
                DEFAULT_WATCHDOG_INTERVAL_MINUTES
        );
        return minutes >= 1 && minutes <= 60 ? minutes : DEFAULT_WATCHDOG_INTERVAL_MINUTES;
    }

    static void setWatchdogIntervalMinutes(Context context, int minutes) {
        int clamped = minutes >= 1 && minutes <= 60
                ? minutes
                : DEFAULT_WATCHDOG_INTERVAL_MINUTES;
        prefs(context).edit().putInt(KEY_WATCHDOG_INTERVAL_MINUTES, clamped).apply();
    }

    static long getWatchdogIntervalMs(Context context) {
        return getWatchdogIntervalMinutes(context) * 60_000L;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
