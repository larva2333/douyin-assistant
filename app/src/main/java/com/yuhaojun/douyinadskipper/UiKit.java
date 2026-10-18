package com.yuhaojun.douyinadskipper;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

final class UiKit {
    static final int BACKGROUND = Color.rgb(246, 247, 249);
    static final int SURFACE = Color.WHITE;
    static final int TEXT = Color.rgb(17, 24, 39);
    static final int MUTED = Color.rgb(107, 114, 128);
    static final int BORDER = Color.rgb(229, 231, 235);
    static final int ACCENT = Color.rgb(254, 44, 85);
    static final int ACCENT_SOFT = Color.rgb(255, 240, 243);
    static final int GREEN = Color.rgb(22, 163, 74);
    static final int GREEN_SOFT = Color.rgb(234, 251, 240);

    private UiKit() {
    }

    static int dp(Context context, int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static TextView text(Context context, int sizeSp, int color, boolean medium) {
        TextView view = new TextView(context);
        view.setTextSize(sizeSp);
        view.setTextColor(color);
        view.setIncludeFontPadding(false);
        view.setTypeface(
                Typeface.create("sans-serif", Typeface.NORMAL),
                medium ? Typeface.BOLD : Typeface.NORMAL
        );
        return view;
    }

    static TextView sectionTitle(Context context, int textRes) {
        TextView view = text(context, 18, TEXT, true);
        view.setText(textRes);
        return view;
    }

    static Button primaryButton(Context context, int textRes) {
        return button(context, textRes, ACCENT, Color.WHITE, Color.argb(40, 255, 255, 255));
    }

    static Button secondaryButton(Context context, int textRes) {
        Button button = button(context, textRes, SURFACE, TEXT, Color.rgb(236, 239, 243));
        GradientDrawable background = rounded(SURFACE, dp(context, 22));
        background.setStroke(dp(context, 1), BORDER);
        button.setBackground(
                new RippleDrawable(
                        ColorStateList.valueOf(Color.rgb(236, 239, 243)),
                        background,
                        null
                )
        );
        return button;
    }

    static Button compactSecondaryButton(Context context, int textRes) {
        Button button = secondaryButton(context, textRes);
        button.setTextSize(12);
        button.setMinHeight(dp(context, 36));
        button.setMinimumHeight(dp(context, 36));
        button.setPadding(dp(context, 14), dp(context, 6), dp(context, 14), dp(context, 6));
        GradientDrawable background = rounded(SURFACE, dp(context, 12));
        background.setStroke(dp(context, 1), BORDER);
        button.setBackground(
                new RippleDrawable(
                        ColorStateList.valueOf(Color.rgb(236, 239, 243)),
                        background,
                        null
                )
        );
        return button;
    }

    static Button compactPrimaryButton(Context context, int textRes) {
        Button button = primaryButton(context, textRes);
        button.setTextSize(12);
        button.setMinHeight(dp(context, 34));
        button.setMinimumHeight(dp(context, 34));
        button.setPadding(dp(context, 12), dp(context, 5), dp(context, 12), dp(context, 5));
        button.setBackground(
                ripple(context, ACCENT, Color.argb(40, 255, 255, 255), dp(context, 12))
        );
        return button;
    }

    static Button dangerButton(Context context, int textRes) {
        return button(context, textRes, ACCENT_SOFT, ACCENT, Color.rgb(255, 222, 228));
    }

    static Button iconButton(Context context, String text) {
        Button button = new Button(context);
        button.setText(text);
        button.setTextSize(18);
        button.setTextColor(TEXT);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setMinWidth(dp(context, 38));
        button.setMinHeight(dp(context, 38));
        button.setPadding(0, 0, 0, dp(context, 2));
        button.setWidth(dp(context, 38));
        button.setHeight(dp(context, 38));
        button.setBackground(ripple(context, SURFACE, Color.rgb(236, 239, 243), dp(context, 19)));
        button.setStateListAnimator(null);
        return button;
    }

    static LinearLayout card(Context context) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(context, 16), dp(context, 15), dp(context, 16), dp(context, 15));
        card.setBackground(rounded(SURFACE, dp(context, 16)));
        card.setClipToOutline(true);
        return card;
    }

    static ColorStateList switchThumbColors() {
        return new ColorStateList(
                new int[][]{
                        {android.R.attr.state_checked},
                        {}
                },
                new int[]{
                        ACCENT,
                        Color.rgb(156, 163, 175)
                }
        );
    }

    static ColorStateList switchTrackColors() {
        return new ColorStateList(
                new int[][]{
                        {android.R.attr.state_checked},
                        {}
                },
                new int[]{
                        Color.rgb(255, 210, 220),
                        Color.rgb(229, 231, 235)
                }
        );
    }

    static LinearLayout.LayoutParams matchWrap(Context context) {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
    }

    static LinearLayout.LayoutParams wrapWrap(Context context) {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
    }

    static LinearLayout.LayoutParams weightWrap(Context context, int weight) {
        return new LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                weight
        );
    }

    static GradientDrawable rounded(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    static Drawable ripple(Context context, int fill, int pressed, int radius) {
        GradientDrawable background = rounded(fill, radius);
        return new RippleDrawable(ColorStateList.valueOf(pressed), background, null);
    }

    private static Button button(
            Context context,
            int textRes,
            int fill,
            int textColor,
            int pressed
    ) {
        Button button = new Button(context);
        button.setText(textRes);
        button.setTextSize(13);
        button.setTextColor(textColor);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(dp(context, 42));
        button.setMinimumHeight(dp(context, 42));
        button.setPadding(dp(context, 18), dp(context, 8), dp(context, 18), dp(context, 8));
        button.setBackground(ripple(context, fill, pressed, dp(context, 21)));
        button.setStateListAnimator(null);
        return button;
    }
}
