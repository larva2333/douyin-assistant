package com.yuhaojun.douyinadskipper;

import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.TextUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class Diagnostics {
    private static final String PREFS_NAME = "diagnostics";
    private static final String KEY_SERVICE_STATE = "service_state";
    private static final String KEY_LAST_TIME = "last_time";
    private static final String KEY_LAST_EVENT_PACKAGE = "last_event_package";
    private static final String KEY_LAST_TARGET_PACKAGE = "last_target_package";
    private static final String KEY_LAST_ROOT_PACKAGE = "last_root_package";
    private static final String KEY_LAST_SCAN = "last_scan";
    private static final String KEY_LAST_ACTION = "last_action";
    private static final String KEY_LAST_CLICK = "last_click";
    private static final String KEY_LAST_ERROR = "last_error";
    private static final String KEY_SERVICE_HEARTBEAT = "service_heartbeat";
    private static final String KEY_LAST_SERVICE_CHECK = "last_service_check";
    private static final String KEY_LAST_SERVICE_CHECK_HEALTHY = "last_service_check_healthy";
    private static final String KEY_EVER_ENABLED = "service_ever_enabled";

    static final long SERVICE_ALIVE_TIMEOUT_MS = 12_000L;
    /** 后台巡检用宽松阈值：息屏时进程可能被冻结，心跳会停几分钟，不能当成失效。 */
    static final long WATCHDOG_ALIVE_TIMEOUT_MS = 10 * 60_000L;
    static final int SERVICE_OFF = 0;
    static final int SERVICE_LIVE = 1;
    static final int SERVICE_STALE = 2;

    private Diagnostics() {
    }

    static void serviceState(Context context, String state) {
        prefs(context).edit()
                .putString(KEY_SERVICE_STATE, state)
                .putString(KEY_LAST_TIME, now())
                .apply();
    }

    static void heartbeat(Context context) {
        prefs(context).edit()
                .putLong(KEY_SERVICE_HEARTBEAT, SystemClock.elapsedRealtime())
                .apply();
    }

    static void serviceStopped(Context context) {
        prefs(context).edit()
                .remove(KEY_SERVICE_HEARTBEAT)
                .apply();
        serviceState(context, "已停止");
    }

    static int serviceStatus(Context context) {
        return serviceStatus(context, SERVICE_ALIVE_TIMEOUT_MS);
    }

    static int serviceStatus(Context context, long aliveTimeoutMs) {
        boolean switchOn = isServiceSwitchOn(context);
        boolean alive = isServiceAlive(context, aliveTimeoutMs);
        boolean healthy = switchOn && alive;
        prefs(context).edit()
                .putLong(KEY_LAST_SERVICE_CHECK, System.currentTimeMillis())
                .putBoolean(KEY_LAST_SERVICE_CHECK_HEALTHY, healthy)
                .apply();
        if (!switchOn) {
            return SERVICE_OFF;
        }
        return alive ? SERVICE_LIVE : SERVICE_STALE;
    }

    /** 记录用户确实开过一次，避免刚装完就挂失效提醒。 */
    static void markEverEnabled(Context context) {
        prefs(context).edit().putBoolean(KEY_EVER_ENABLED, true).apply();
    }

    static boolean hasEverEnabled(Context context) {
        return prefs(context).getBoolean(KEY_EVER_ENABLED, false);
    }

    static boolean isServiceSwitchOn(Context context) {
        String enabledServices = Settings.Secure.getString(
                context.getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        );
        if (TextUtils.isEmpty(enabledServices)) {
            return false;
        }

        ComponentName serviceName = new ComponentName(
                context,
                DouyinAdSkipAccessibilityService.class
        );
        TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(':');
        splitter.setString(enabledServices);
        while (splitter.hasNext()) {
            if (serviceName.equals(ComponentName.unflattenFromString(splitter.next()))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isServiceAlive(Context context, long timeoutMs) {
        long last = prefs(context).getLong(KEY_SERVICE_HEARTBEAT, -1L);
        if (last <= 0L) {
            return false;
        }
        long now = SystemClock.elapsedRealtime();
        return now >= last && now - last <= timeoutMs;
    }

    static void event(Context context, CharSequence packageName) {
        prefs(context).edit()
                .putString(KEY_LAST_EVENT_PACKAGE, packageName == null ? "未知" : packageName.toString())
                .putString(KEY_LAST_TIME, now())
                .apply();
    }

    static void targetEvent(Context context, CharSequence packageName) {
        prefs(context).edit()
                .putString(KEY_LAST_TARGET_PACKAGE, packageName == null ? "未知" : packageName.toString())
                .putString(KEY_LAST_TIME, now())
                .apply();
    }

    static void rootPackage(Context context, CharSequence packageName) {
        prefs(context).edit()
                .putString(KEY_LAST_ROOT_PACKAGE, packageName == null ? "未知" : packageName.toString())
                .putString(KEY_LAST_TIME, now())
                .apply();
    }

    static void scan(Context context, String summary) {
        prefs(context).edit()
                .putString(KEY_LAST_SCAN, summary)
                .putString(KEY_LAST_TIME, now())
                .apply();
    }

    static void action(Context context, String action) {
        prefs(context).edit()
                .putString(KEY_LAST_ACTION, action)
                .putString(KEY_LAST_TIME, now())
                .apply();
    }

    static void click(Context context, String labels) {
        prefs(context).edit()
                .putString(KEY_LAST_CLICK, labels)
                .putString(KEY_LAST_TIME, now())
                .apply();
    }

    static void error(Context context, Throwable throwable) {
        String message = throwable.getClass().getSimpleName();
        if (throwable.getMessage() != null) {
            message += ": " + throwable.getMessage();
        }
        prefs(context).edit()
                .putString(KEY_LAST_ERROR, message)
                .putString(KEY_LAST_TIME, now())
                .apply();
    }

    static String readSummary(Context context) {
        SharedPreferences prefs = prefs(context);
        return "服务: " + prefs.getString(KEY_SERVICE_STATE, "未连接") + "\n"
                + "时间: " + prefs.getString(KEY_LAST_TIME, "暂无") + "\n"
                + "辅助功能核对: " + serviceCheckLabel(context) + "\n"
                + "最近事件包名: " + prefs.getString(KEY_LAST_EVENT_PACKAGE, "暂无") + "\n"
                + "最近抖音包名: " + prefs.getString(KEY_LAST_TARGET_PACKAGE, "暂无") + "\n"
                + "最近窗口包名: " + prefs.getString(KEY_LAST_ROOT_PACKAGE, "暂无") + "\n"
                + "扫描: " + prefs.getString(KEY_LAST_SCAN, "暂无") + "\n"
                + "动作: " + prefs.getString(KEY_LAST_ACTION, "暂无") + "\n"
                + "最近点击: " + prefs.getString(KEY_LAST_CLICK, "暂无") + "\n"
                + "错误: " + prefs.getString(KEY_LAST_ERROR, "暂无");
    }

    /** 卡片上常显的简要信息：是否正常 + 最近跳过条数。 */
    static String readBriefSummary(Context context) {
        boolean normal = serviceStatus(context) == SERVICE_LIVE;
        int skipped = RulesStore.getHistory(context).size();
        return (normal ? "正常" : "异常") + " · 最近跳过 " + skipped + " 条";
    }

    static String readUserSummary(Context context) {
        SharedPreferences prefs = prefs(context);
        String error = prefs.getString(KEY_LAST_ERROR, "暂无");
        String summary = "服务状态：" + prefs.getString(KEY_SERVICE_STATE, "未连接") + "\n"
                + "辅助核对：" + serviceCheckLabel(context) + "\n"
                + "自动恢复：" + (AccessibilityRestorer.hasPermission(context)
                        ? "已授权（可免确认自启）" : "未授权") + "\n"
                + "最近检查：" + prefs.getString(KEY_LAST_SCAN, "暂无") + "\n"
                + "最近动作：" + prefs.getString(KEY_LAST_ACTION, "暂无");
        if (error != null && !"暂无".equals(error) && !error.trim().isEmpty()) {
            summary += "\n异常信息：" + error;
        }
        return summary;
    }

    private static String serviceCheckLabel(Context context) {
        SharedPreferences prefs = prefs(context);
        long time = prefs.getLong(KEY_LAST_SERVICE_CHECK, 0L);
        if (time <= 0L) {
            return "暂无";
        }
        String stamp = new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date(time));
        return stamp + " · " + (prefs.getBoolean(KEY_LAST_SERVICE_CHECK_HEALTHY, false)
                ? "正常" : "未运行");
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    private static String now() {
        return new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date());
    }
}
