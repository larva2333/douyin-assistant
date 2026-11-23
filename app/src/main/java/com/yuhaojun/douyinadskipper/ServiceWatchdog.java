package com.yuhaojun.douyinadskipper;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/**
 * 辅助功能存活巡检。
 *
 * <p>无障碍服务自己一旦失效就没法通知任何人，所以必须有一个不依赖它的定时器：
 * AlarmManager 每隔一段时间拉起进程检查一次开关状态和心跳。
 *
 * <p>只在用户确实开过一次辅助功能之后才提醒，避免刚装完就弹失效通知。
 */
final class ServiceWatchdog {
    private static final String LOG_TAG = "DouyinServiceWatchdog";
    static final String ACTION_CHECK = "com.yuhaojun.douyinadskipper.action.CHECK_SERVICE";

    private static final int REQUEST_CODE = 4001;
    private static final long CHECK_INTERVAL_MS = 15 * 60_000L;

    private ServiceWatchdog() {
    }

    /** 排下一次巡检。重复调用只是覆盖同一个 alarm，不会叠加。 */
    static void schedule(Context context) {
        AlarmManager alarmManager = context.getSystemService(AlarmManager.class);
        if (alarmManager == null) {
            return;
        }
        long triggerAt = System.currentTimeMillis() + CHECK_INTERVAL_MS;
        try {
            alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent(context, PendingIntent.FLAG_UPDATE_CURRENT)
            );
        } catch (RuntimeException exception) {
            Diagnostics.error(context, exception);
        }
    }

    static void cancel(Context context) {
        AlarmManager alarmManager = context.getSystemService(AlarmManager.class);
        if (alarmManager == null) {
            return;
        }
        PendingIntent pendingIntent = pendingIntent(context, PendingIntent.FLAG_NO_CREATE);
        if (pendingIntent == null) {
            return;
        }
        try {
            alarmManager.cancel(pendingIntent);
        } catch (RuntimeException ignored) {
            // 忽略
        }
    }

    /** 跑一次检查：活着就撤提醒，不活着就挂常驻通知。 */
    static void check(Context context) {
        Context appContext = context.getApplicationContext();
        if (!Diagnostics.hasEverEnabled(appContext)) {
            Log.i(LOG_TAG, "service has never been enabled, skip");
            return;
        }

        int state = Diagnostics.serviceStatus(appContext, Diagnostics.WATCHDOG_ALIVE_TIMEOUT_MS);
        if (state == Diagnostics.SERVICE_LIVE) {
            ServiceGuardNotifier.clear(appContext);
            return;
        }

        Log.i(LOG_TAG, "service down, state=" + state);
        ServiceGuardNotifier.notifyDown(
                appContext,
                state == Diagnostics.SERVICE_OFF
                        ? ServiceGuardNotifier.REASON_DISABLED
                        : ServiceGuardNotifier.REASON_STOPPED
        );
    }

    private static PendingIntent pendingIntent(Context context, int extraFlags) {
        Intent intent = new Intent(context, ServiceWatchdogReceiver.class).setAction(ACTION_CHECK);
        return PendingIntent.getBroadcast(
                context,
                REQUEST_CODE,
                intent,
                extraFlags | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
