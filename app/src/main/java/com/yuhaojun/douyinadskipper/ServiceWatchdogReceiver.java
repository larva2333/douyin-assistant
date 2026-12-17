package com.yuhaojun.douyinadskipper;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * 巡检闹钟与开机广播的落点。放在独立进程之外也没用，直接跑在应用进程里，
 * 由系统唤醒进程执行。
 */
public final class ServiceWatchdogReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) {
            return;
        }
        String action = intent.getAction();
        PendingResult pendingResult = goAsync();
        try {
            if (ServiceWatchdog.ACTION_CHECK.equals(action)) {
                ServiceWatchdog.schedule(context);
                ServiceWatchdog.check(context, pendingResult::finish);
            } else if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                    || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
                ServiceWatchdog.schedule(context);
                ServiceWatchdog.check(context, pendingResult::finish);
            } else {
                pendingResult.finish();
            }
        } catch (Throwable throwable) {
            Diagnostics.error(context, throwable);
            pendingResult.finish();
        }
    }
}
