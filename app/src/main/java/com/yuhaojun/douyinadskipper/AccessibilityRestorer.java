package com.yuhaojun.douyinadskipper;

import android.Manifest;
import android.content.ContentResolver;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * 通过系统安全设置权限（由 ADB 或 Shizuku 预先授予 {@code WRITE_SECURE_SETTINGS}）
 * 在无障碍服务被系统关闭或假死时自动重新开启或触发重连。
 */
final class AccessibilityRestorer {
    private static final String LOG_TAG = "DouyinA11yRestorer";

    private AccessibilityRestorer() {
    }

    static boolean hasPermission(Context context) {
        return context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS)
                == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * 尝试开启或重连本应用的无障碍服务。
     *
     * @param forceRebind 当系统开关仍为开启但服务进程已失效时，先移出再写回以触发系统重新绑定。
     * @return true 表示写入成功（系统将在数十至数百毫秒内异步完成绑定）。
     */
    static boolean tryRestore(Context context, boolean forceRebind) {
        Context appContext = context.getApplicationContext();
        if (!hasPermission(appContext)) {
            return false;
        }

        ComponentName self = new ComponentName(appContext, DouyinAdSkipAccessibilityService.class);
        ContentResolver resolver = appContext.getContentResolver();
        try {
            String raw = Settings.Secure.getString(
                    resolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            );
            List<String> others = new ArrayList<>();
            boolean alreadyPresent = false;
            if (!TextUtils.isEmpty(raw)) {
                TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(':');
                splitter.setString(raw);
                while (splitter.hasNext()) {
                    String item = splitter.next().trim();
                    if (item.isEmpty()) {
                        continue;
                    }
                    ComponentName parsed = ComponentName.unflattenFromString(item);
                    if (self.equals(parsed)) {
                        alreadyPresent = true;
                    } else {
                        others.add(item);
                    }
                }
            }

            if (alreadyPresent && forceRebind) {
                Settings.Secure.putString(
                        resolver,
                        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                        TextUtils.join(":", others)
                );
            }

            others.add(self.flattenToString());
            boolean updated = Settings.Secure.putString(
                    resolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                    TextUtils.join(":", others)
            );
            boolean enabled = Settings.Secure.putInt(
                    resolver,
                    Settings.Secure.ACCESSIBILITY_ENABLED,
                    1
            );
            Log.i(LOG_TAG, "restore accessibility: forceRebind=" + forceRebind
                    + ", updated=" + updated + ", enabled=" + enabled);
            return updated && enabled;
        } catch (RuntimeException exception) {
            Diagnostics.error(appContext, exception);
            Log.e(LOG_TAG, "restore accessibility failed", exception);
            return false;
        }
    }
}
