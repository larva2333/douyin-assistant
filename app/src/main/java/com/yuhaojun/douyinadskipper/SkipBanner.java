package com.yuhaojun.douyinadskipper;

import android.accessibilityservice.AccessibilityService;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.Interpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 跳过提示的自绘横幅。
 *
 * 系统横幅在 MIUI 上受通知策略限制，前台是全屏视频时非白名单应用一律不弹，
 * 所以用无障碍浮层自己画一张，样式照着系统通知做：左侧圆形图标、中间标题和正文、右侧时间。
 *
 * 进出场靠移动窗口坐标实现，不用透明度：View 的 translationY 超出窗口范围会被裁掉，
 * 只有改 LayoutParams.y 才能让卡片真的从屏幕顶部滑进滑出。
 */
final class SkipBanner {
    private static final long VISIBLE_MS = 3_500L;
    private static final long MERGE_WINDOW_MS = 8_000L;
    private static final long ENTER_MS = 280L;
    private static final long EXIT_MS = 200L;

    private final AccessibilityService service;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable hideRunnable = this::hide;

    private WindowManager windowManager;
    private WindowManager.LayoutParams layoutParams;
    private LinearLayout bannerView;
    private TextView titleView;
    private TextView subtitleView;
    private ValueAnimator slideAnimator;
    private int slideToken;
    private int targetY;
    private boolean showing;
    private int mergedCount;
    private long windowStart;

    SkipBanner(AccessibilityService service) {
        this.service = service;
    }

    void show(String keyword, String author, String caption) {
        if (service == null) {
            return;
        }
        long now = android.os.SystemClock.elapsedRealtime();
        if (now - windowStart > MERGE_WINDOW_MS) {
            windowStart = now;
            mergedCount = 0;
        }
        mergedCount++;

        // 先挂窗口再设文字：首次调用时这些 TextView 还没创建
        attachIfNeeded();
        if (bannerView == null || titleView == null || subtitleView == null) {
            return;
        }

        String keywordText = keyword == null ? "" : keyword.trim();
        // 标题直接放命中的关键词，一眼看清是被哪个词干掉的
        titleView.setText(keywordText.isEmpty() ? "已跳过一条" : keywordText);
        String detail = describe(author, caption);
        if (mergedCount > 1) {
            detail = "已跳过 " + mergedCount + " 条" + (detail.isEmpty() ? "" : " · " + detail);
        }
        subtitleView.setText(detail.isEmpty() ? "命中关键词，已自动跳过" : detail);

        if (!showing) {
            showing = true;
            slideTo(targetY, ENTER_MS, new DecelerateInterpolator(), null);
        }

        handler.removeCallbacks(hideRunnable);
        handler.postDelayed(hideRunnable, VISIBLE_MS);
    }

    void hide() {
        handler.removeCallbacks(hideRunnable);
        if (!showing || bannerView == null || layoutParams == null) {
            detach();
            return;
        }
        showing = false;
        int to = hiddenY();
        if (layoutParams.y <= to) {
            detach();
            return;
        }
        slideTo(to, EXIT_MS, new AccelerateInterpolator(), this::detach);
    }

    private void slideTo(int toY, long duration, Interpolator interpolator, Runnable endAction) {
        if (layoutParams == null || windowManager == null) {
            return;
        }
        // 先占号再取消旧动画：旧动画的 onAnimationEnd 里 token 已过期，不会误触 endAction
        slideToken++;
        final int token = slideToken;
        if (slideAnimator != null) {
            slideAnimator.cancel();
            slideAnimator = null;
        }

        final int fromY = layoutParams.y;
        if (fromY == toY) {
            if (endAction != null) {
                endAction.run();
            }
            return;
        }

        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(duration);
        animator.setInterpolator(interpolator);
        animator.addUpdateListener(animation -> {
            if (layoutParams == null || windowManager == null || bannerView == null) {
                return;
            }
            float fraction = (float) animation.getAnimatedValue();
            layoutParams.y = fromY + Math.round((toY - fromY) * fraction);
            try {
                windowManager.updateViewLayout(bannerView, layoutParams);
            } catch (RuntimeException ignored) {
                // 视图已被移除
            }
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (token != slideToken) {
                    return;
                }
                slideAnimator = null;
                if (endAction != null) {
                    endAction.run();
                }
            }
        });
        slideAnimator = animator;
        animator.start();
    }

    private void attachIfNeeded() {
        if (bannerView != null) {
            return;
        }
        windowManager = (WindowManager) service.getSystemService(AccessibilityService.WINDOW_SERVICE);
        if (windowManager == null) {
            return;
        }

        bannerView = new LinearLayout(service);
        bannerView.setOrientation(LinearLayout.HORIZONTAL);
        bannerView.setGravity(Gravity.CENTER_VERTICAL);
        bannerView.setPadding(
                UiKit.dp(service, 14),
                UiKit.dp(service, 11),
                UiKit.dp(service, 14),
                UiKit.dp(service, 11)
        );
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(UiKit.dp(service, 22));
        background.setStroke(UiKit.dp(service, 1), Color.rgb(232, 232, 234));
        bannerView.setBackground(background);

        int iconSize = UiKit.dp(service, 28);
        ImageView iconView = new ImageView(service);
        Drawable circular = circularIcon(iconSize);
        if (circular != null) {
            iconView.setImageDrawable(circular);
        } else {
            iconView.setImageResource(R.drawable.ic_launcher);
        }
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(iconSize, iconSize);
        iconParams.rightMargin = UiKit.dp(service, 12);
        bannerView.addView(iconView, iconParams);

        LinearLayout textColumn = new LinearLayout(service);
        textColumn.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams columnParams = new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
        );
        bannerView.addView(textColumn, columnParams);

        titleView = new TextView(service);
        titleView.setTextSize(14);
        titleView.setTextColor(UiKit.TEXT);
        titleView.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        titleView.setIncludeFontPadding(false);
        titleView.setSingleLine(true);
        titleView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        textColumn.addView(titleView);

        subtitleView = new TextView(service);
        subtitleView.setTextSize(12);
        subtitleView.setTextColor(Color.rgb(128, 128, 132));
        subtitleView.setIncludeFontPadding(false);
        subtitleView.setSingleLine(true);
        subtitleView.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        subtitleParams.topMargin = UiKit.dp(service, 3);
        textColumn.addView(subtitleView, subtitleParams);

        TextView timeView = new TextView(service);
        timeView.setText("现在");
        timeView.setTextSize(11);
        timeView.setTextColor(Color.rgb(160, 160, 164));
        timeView.setIncludeFontPadding(false);
        LinearLayout.LayoutParams timeParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        timeParams.leftMargin = UiKit.dp(service, 10);
        bannerView.addView(timeView, timeParams);

        bannerView.setOnClickListener(view -> {
            hide();
            openAssistant();
        });

        int screenWidth = service.getResources().getDisplayMetrics().widthPixels;
        layoutParams = new WindowManager.LayoutParams(
                screenWidth - UiKit.dp(service, 24),
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        // 没有它，窗口 y 会被系统夹到状态栏下方，滑入就变成「在状态栏下面突然冒出来」
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
        );
        // 明确宽度 + 居中：MATCH_PARENT 配 horizontalMargin 会被算成整屏宽，卡片就偏到右边去了
        layoutParams.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        targetY = statusBarHeight() + UiKit.dp(service, 8);

        // 量一遍高度，才知道「滑出屏幕」要滑多远
        bannerView.measure(
                View.MeasureSpec.makeMeasureSpec(layoutParams.width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        );
        layoutParams.y = hiddenY();

        try {
            windowManager.addView(bannerView, layoutParams);
        } catch (RuntimeException exception) {
            Diagnostics.error(service, exception);
            bannerView = null;
            layoutParams = null;
        }
    }

    /** 卡片完全滑到屏幕上方、一点都看不见时的窗口 y。 */
    private int hiddenY() {
        int height = bannerView == null ? 0 : bannerView.getMeasuredHeight();
        if (height <= 0) {
            height = UiKit.dp(service, 72);
        }
        // 必须整张卡片都在 y<0 区域，否则起点会露出小半截，看起来就是「突然出现」
        return -height - UiKit.dp(service, 8);
    }

    private void detach() {
        slideToken++;
        if (slideAnimator != null) {
            slideAnimator.cancel();
            slideAnimator = null;
        }
        showing = false;
        if (bannerView == null || windowManager == null) {
            bannerView = null;
            layoutParams = null;
            return;
        }
        try {
            windowManager.removeView(bannerView);
        } catch (RuntimeException ignored) {
            // 视图已移除
        }
        bannerView = null;
        layoutParams = null;
    }

    /** 应用图标裁成圆形，和系统通知的左图标一致。 */
    private Drawable circularIcon(int sizePx) {
        try {
            Drawable source = service.getDrawable(R.drawable.ic_launcher);
            if (source == null) {
                return null;
            }
            Bitmap square = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
            source.setBounds(0, 0, sizePx, sizePx);
            source.draw(new Canvas(square));

            Bitmap circle = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(circle);
            Path clip = new Path();
            float radius = sizePx / 2f;
            clip.addCircle(radius, radius, radius, Path.Direction.CW);
            canvas.clipPath(clip);
            canvas.drawBitmap(
                    square,
                    0f,
                    0f,
                    new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG)
            );
            return new android.graphics.drawable.BitmapDrawable(service.getResources(), circle);
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private void openAssistant() {
        Intent intent = new Intent(service, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_SINGLE_TOP
                | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        intent.putExtra(MainActivity.EXTRA_OPEN_HISTORY, true);
        try {
            service.startActivity(intent);
        } catch (RuntimeException ignored) {
            // 启动失败时不影响其他入口
        }
    }

    private int statusBarHeight() {
        int id = service.getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? service.getResources().getDimensionPixelSize(id) : UiKit.dp(service, 24);
    }

    private String describe(String author, String caption) {
        String authorText = author == null ? "" : author.trim();
        String captionText = caption == null ? "" : caption.trim().replaceAll("\\s+", " ");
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
        return text.length() > 48 ? text.substring(0, 48) + "…" : text;
    }
}
