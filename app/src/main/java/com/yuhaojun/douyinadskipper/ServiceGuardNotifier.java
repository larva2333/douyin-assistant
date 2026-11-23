package com.yuhaojun.douyinadskipper;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;

/**
 * 辅助功能（无障碍服务）失效时的常驻提醒。
 *
 * <p>只要求通知栏可见，不追求 heads-up：MIUI/HyperOS 对非白名单应用在全屏视频场景
 * 一律抑制横幅，之前那套横幅路线已经证明走不通。常驻通知只在服务真的失效时出现，
 * 服务恢复后立即撤掉。
 */
final class ServiceGuardNotifier {
    static final String CHANNEL_ID = "douyin_service_guard";
    private static final int NOTIFICATION_ID = 4096;
    /** 系统没有导出这个常量的 Java 符号，只能写字符串，和小米设置页对应。 */
    private static final String ACTION_ACCESSIBILITY_DETAILS_SETTINGS =
            "android.settings.ACCESSIBILITY_DETAILS_SETTINGS";

    /** 开关被关掉。 */
    static final int REASON_DISABLED = 0;
    /** 开关还在，但进程没在跑。 */
    static final int REASON_STOPPED = 1;

    private ServiceGuardNotifier() {
    }

    static void notifyDown(Context context, int reason) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) {
            return;
        }
        ensureChannel(manager);

        String text = reason == REASON_DISABLED
                ? "辅助功能被关闭，关键词跳过已停止"
                : "辅助功能被系统停止，关键词跳过已中断";

        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(context, CHANNEL_ID)
                : new Notification.Builder(context);
        builder.setSmallIcon(android.R.drawable.stat_notify_error)
                .setContentTitle("抖音助手已失效")
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text + "，点按打开应用"))
                .setContentIntent(openApp(context))
                .addAction(0, "去开启辅助功能", openAccessibilitySettings(context))
                .setOngoing(true)
                .setAutoCancel(false)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setCategory(Notification.CATEGORY_ERROR)
                .setVisibility(Notification.VISIBILITY_PUBLIC);
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            builder.setPriority(Notification.PRIORITY_LOW);
        }

        try {
            manager.notify(NOTIFICATION_ID, builder.build());
        } catch (RuntimeException ignored) {
            // 通知失败不能影响其它流程（比如服务正在解绑）
        }
    }

    /** 服务恢复后撤掉提醒。 */
    static void clear(Context context) {
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager == null) {
            return;
        }
        try {
            manager.cancel(NOTIFICATION_ID);
        } catch (RuntimeException ignored) {
            // 忽略
        }
    }

    private static void ensureChannel(NotificationManager manager) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "辅助功能失效提醒",
                NotificationManager.IMPORTANCE_LOW
        );
        channel.setDescription("辅助功能被关闭或停止运行时常驻提示，恢复后自动消失");
        channel.setShowBadge(false);
        channel.enableVibration(false);
        channel.setSound(null, null);
        channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        manager.createNotificationChannel(channel);
    }

    private static PendingIntent openAccessibilitySettings(Context context) {
        Intent intent = new Intent(ACTION_ACCESSIBILITY_DETAILS_SETTINGS)
                .putExtra(
                        Intent.EXTRA_COMPONENT_NAME,
                        new ComponentName(context, DouyinAdSkipAccessibilityService.class)
                )
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        // Android 12+ 且 targetSdk 31+ 时，android.settings.* 的隐式 intent 解析不到
        // 系统设置页，必须显式指定包名；定制 ROM 上没有这个页面就退回公开的列表 action。
        intent.setPackage("com.android.settings");
        if (intent.resolveActivity(context.getPackageManager()) == null) {
            intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        return PendingIntent.getActivity(
                context,
                1,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }

    private static PendingIntent openApp(Context context) {
        Intent intent = new Intent(context, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(
                context,
                2,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
    }
}
