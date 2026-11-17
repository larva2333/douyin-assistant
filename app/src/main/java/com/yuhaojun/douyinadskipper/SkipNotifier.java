package com.yuhaojun.douyinadskipper;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.os.Build;
import android.os.SystemClock;

/**
 * 命中关键词并成功跳过时，弹出一条通知作为进入抖音助手的入口。
 * 短时间内连续跳过会合并成同一条通知，避免刷屏和反复提示。
 */
final class SkipNotifier {
    static final String CHANNEL_ID = "douyin_skip_events";
    private static final int NOTIFICATION_ID = 2048;
    private static final long MERGE_WINDOW_MS = 8_000L;
    private static final int MAX_TEXT_LENGTH = 60;

    private static final Object LOCK = new Object();
    private static long windowStart;
    private static int mergedCount;

    private SkipNotifier() {
    }

    static void notifySkip(Context context, String keyword, String author, String caption) {
        if (context == null) {
            return;
        }
        NotificationManager manager = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        ensureChannel(context, manager);

        String keywordText = trim(keyword);
        String detail = describe(author, caption);
        int total;
        synchronized (LOCK) {
            long now = SystemClock.elapsedRealtime();
            if (now - windowStart > MERGE_WINDOW_MS) {
                windowStart = now;
                mergedCount = 0;
            }
            mergedCount++;
            total = mergedCount;
        }

        String title = total > 1
                ? "已跳过 " + total + " 条 · " + keywordText
                : "已跳过 · " + keywordText;
        String text = detail.isEmpty()
                ? "点击打开抖音助手"
                : detail;

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_SINGLE_TOP
                | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        openIntent.putExtra(MainActivity.EXTRA_OPEN_HISTORY, true);
        PendingIntent contentIntent = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(context, CHANNEL_ID)
                : new Notification.Builder(context);
        builder.setSmallIcon(android.R.drawable.ic_menu_manage)
                .setContentTitle(title)
                .setContentText(text)
                .setSubText("抖音助手")
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(true)
                .setCategory(Notification.CATEGORY_STATUS)
                .setVisibility(Notification.VISIBILITY_PUBLIC);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN) {
            builder.setStyle(new Notification.BigTextStyle().bigText(text));
        }

        try {
            manager.notify(NOTIFICATION_ID, builder.build());
        } catch (RuntimeException ignored) {
            // 通知失败不应影响跳过流程
        }
    }

    /**
     * 用户在助手内重新开启或清空记录时，顺手清掉遗留的跳过通知。
     */
    static void clear(Context context) {
        if (context == null) {
            return;
        }
        NotificationManager manager = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.cancel(NOTIFICATION_ID);
        }
        synchronized (LOCK) {
            windowStart = 0;
            mergedCount = 0;
        }
    }

    private static void ensureChannel(Context context, NotificationManager manager) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                "跳过提醒",
                NotificationManager.IMPORTANCE_DEFAULT
        );
        channel.setDescription("命中关键词自动跳过时提示，可点击进入抖音助手");
        channel.setShowBadge(true);
        channel.enableVibration(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            channel.setAllowBubbles(false);
        }
        AudioAttributes attributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .build();
        channel.setSound(null, attributes);
        manager.createNotificationChannel(channel);
    }

    private static String describe(String author, String caption) {
        String authorText = trim(author);
        String captionText = trim(caption);
        StringBuilder builder = new StringBuilder();
        if (!authorText.isEmpty()) {
            builder.append('@').append(authorText);
        }
        if (!captionText.isEmpty()) {
            if (builder.length() > 0) {
                builder.append(" · ");
            }
            builder.append(captionText);
        }
        String text = builder.toString();
        if (text.length() > MAX_TEXT_LENGTH) {
            text = text.substring(0, MAX_TEXT_LENGTH) + "…";
        }
        return text;
    }

    private static String trim(String value) {
        if (value == null) {
            return "";
        }
        return value.trim().replaceAll("\\s+", " ");
    }
}
