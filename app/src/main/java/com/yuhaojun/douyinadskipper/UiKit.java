package com.yuhaojun.douyinadskipper;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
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

    static TextView fieldLabel(Context context, int textRes) {
        TextView view = text(context, 12, MUTED, true);
        view.setText(textRes);
        return view;
    }

    static EditText formInput(Context context, int hintRes) {
        EditText input = new EditText(context);
        input.setHint(hintRes);
        input.setTextSize(14);
        input.setTextColor(TEXT);
        input.setHintTextColor(MUTED);
        input.setSingleLine(true);
        input.setPadding(dp(context, 14), dp(context, 12), dp(context, 14), dp(context, 12));
        GradientDrawable background = rounded(SURFACE, dp(context, 12));
        background.setStroke(dp(context, 1), BORDER);
        input.setBackground(background);
        return input;
    }

    static TextView chip(Context context, String label, boolean selected) {
        TextView chip = new TextView(context);
        chip.setText(label);
        chip.setTextSize(12);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(dp(context, 10), dp(context, 8), dp(context, 10), dp(context, 8));
        applyChipStyle(context, chip, selected);
        return chip;
    }

    static void applyChipStyle(Context context, TextView chip, boolean selected) {
        GradientDrawable background = rounded(
                selected ? ACCENT_SOFT : Color.rgb(243, 244, 246),
                dp(context, 10)
        );
        background.setStroke(dp(context, 1), selected ? ACCENT : BORDER);
        chip.setBackground(background);
        chip.setTextColor(selected ? ACCENT : MUTED);
        chip.setTypeface(
                Typeface.create("sans-serif", selected ? Typeface.BOLD : Typeface.NORMAL)
        );
    }

    /** 弹窗白色圆角底板：window 背景透明后，靠它撑出可见的卡片。 */
    static void dialogSurface(Activity activity, LinearLayout content) {
        content.setBackground(rounded(SURFACE, dp(activity, 20)));
        content.setClipToOutline(true);
    }

    interface ConfirmCallback {
        void onConfirm();
    }

    interface ChoiceCallback {
        void onChoice(int index);
    }

    /** 单选列表弹窗：图标 + 标题 + 若干选项 + 取消。 */
    static void showChoiceDialog(
            Activity activity,
            String glyph,
            int titleRes,
            String[] labels,
            int checkedIndex,
            final ChoiceCallback callback
    ) {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(activity, 20), dp(activity, 20), dp(activity, 20), dp(activity, 12));
        dialogSurface(activity, content);
        content.addView(dialogHeader(activity, glyph, titleRes, false));

        final AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(content)
                .create();
        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            TextView option = text(activity, 14, i == checkedIndex ? ACCENT : TEXT, true);
            option.setText(labels[i]);
            option.setPadding(dp(activity, 14), dp(activity, 13), dp(activity, 14), dp(activity, 13));
            option.setBackground(ripple(activity,
                    i == checkedIndex ? ACCENT_SOFT : Color.rgb(249, 250, 251),
                    Color.rgb(236, 239, 243), dp(activity, 12)));
            LinearLayout.LayoutParams optionParams = matchWrap(activity);
            optionParams.setMargins(0, dp(activity, i == 0 ? 16 : 8), 0, 0);
            content.addView(option, optionParams);
            option.setOnClickListener(v -> {
                dialog.dismiss();
                callback.onChoice(index);
            });
        }

        Button cancel = compactSecondaryButton(activity, android.R.string.cancel);
        LinearLayout.LayoutParams cancelParams = matchWrap(activity);
        cancelParams.setMargins(0, dp(activity, 16), 0, 0);
        content.addView(cancel, cancelParams);
        cancel.setOnClickListener(v -> dialog.dismiss());

        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
    }

    interface InputCallback {
        void onInput(String value);
    }

    /** 输入弹窗：图标 + 标题 + 输入框 + 取消/确认，校验非空。 */
    static void showInputDialog(
            Activity activity,
            String glyph,
            int titleRes,
            int hintRes,
            int confirmLabelRes,
            final InputCallback callback
    ) {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(activity, 20), dp(activity, 20), dp(activity, 20), dp(activity, 8));
        dialogSurface(activity, content);
        content.addView(dialogHeader(activity, glyph, titleRes, false));

        final EditText input = formInput(activity, hintRes);
        input.setSingleLine(true);
        LinearLayout.LayoutParams inputParams = matchWrap(activity);
        inputParams.setMargins(0, dp(activity, 18), 0, 0);
        content.addView(input, inputParams);

        final AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(content)
                .create();
        LinearLayout actions = dialogActions(activity, confirmLabelRes, false);
        LinearLayout.LayoutParams actionParams = matchWrap(activity);
        actionParams.setMargins(0, dp(activity, 20), 0, 0);
        content.addView(actions, actionParams);

        Button cancelButton = (Button) actions.getChildAt(0);
        cancelButton.setOnClickListener(v -> dialog.dismiss());
        Button confirmButton = (Button) actions.getChildAt(actions.getChildCount() - 1);
        confirmButton.setOnClickListener(v -> {
            String value = input.getText().toString().trim();
            if (value.isEmpty()) {
                input.setError(activity.getString(R.string.keyword_required));
                return;
            }
            dialog.dismiss();
            callback.onInput(value);
        });
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setSoftInputMode(
                    android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            );
        }
    }

    /** 圆形图标块，用于弹窗标题左侧。 */
    static TextView dialogIcon(Activity activity, String glyph, boolean danger) {
        TextView icon = text(activity, 18, Color.WHITE, true);
        icon.setText(glyph);
        icon.setGravity(Gravity.CENTER);
        icon.setWidth(dp(activity, 38));
        icon.setHeight(dp(activity, 38));
        icon.setBackground(rounded(danger ? ACCENT : ACCENT, dp(activity, 19)));
        return icon;
    }

    /** 弹窗标题行：圆形图标 + 文字标题。 */
    static LinearLayout dialogHeader(Activity activity, String glyph, int titleRes, boolean danger) {
        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(dialogIcon(activity, glyph, danger), wrapWrap(activity));
        TextView titleView = text(activity, 17, TEXT, true);
        titleView.setText(titleRes);
        LinearLayout.LayoutParams titleParams = matchWrap(activity);
        titleParams.setMargins(dp(activity, 12), 0, 0, 0);
        header.addView(titleView, titleParams);
        return header;
    }

    /** 底部按钮行：取消 + 确认。confirmLabelRes 为确认文字。 */
    static LinearLayout dialogActions(
            Activity activity,
            int confirmLabelRes,
            boolean danger
    ) {
        LinearLayout actions = new LinearLayout(activity);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.END);

        Button cancel = compactSecondaryButton(activity, android.R.string.cancel);
        LinearLayout.LayoutParams cancelParams = wrapWrap(activity);
        cancelParams.setMargins(0, 0, dp(activity, 8), 0);
        actions.addView(cancel, cancelParams);

        Button confirm = danger
                ? dangerButton(activity, confirmLabelRes)
                : compactPrimaryButton(activity, confirmLabelRes);
        actions.addView(confirm, wrapWrap(activity));
        return actions;
    }

    /** 统一的美化确认弹窗：图标 + 标题 + 消息 + 取消/确认。 */
    static void showConfirmDialog(
            Activity activity,
            String glyph,
            int titleRes,
            String message,
            int confirmLabelRes,
            boolean danger,
            final ConfirmCallback callback
    ) {
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(activity, 20), dp(activity, 20), dp(activity, 20), dp(activity, 8));
        dialogSurface(activity, content);
        content.addView(dialogHeader(activity, glyph, titleRes, danger));

        if (message != null && !message.isEmpty()) {
            TextView messageView = text(activity, 13, MUTED, false);
            messageView.setText(message);
            messageView.setLineSpacing(0, 1.25f);
            LinearLayout.LayoutParams messageParams = matchWrap(activity);
            messageParams.setMargins(0, dp(activity, 12), 0, 0);
            content.addView(messageView, messageParams);
        }

        final AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(content)
                .create();
        LinearLayout actions = dialogActions(activity, confirmLabelRes, danger);
        LinearLayout.LayoutParams actionParams = matchWrap(activity);
        actionParams.setMargins(0, dp(activity, 22), 0, 0);
        content.addView(actions, actionParams);

        Button cancelButton = (Button) actions.getChildAt(0);
        cancelButton.setOnClickListener(v -> dialog.dismiss());
        Button confirmButton = (Button) actions.getChildAt(actions.getChildCount() - 1);
        confirmButton.setOnClickListener(v -> {
            dialog.dismiss();
            callback.onConfirm();
        });
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
    }

    interface KeywordDialogCallback {
        void onSaved();
    }

    /** 统一的关键词新增/编辑弹窗：范围 + 匹配方式 + 关键词 + 原因。 */
    static void showKeywordDialog(
            Activity activity,
            RulesStore.KeywordRule existing,
            final KeywordDialogCallback callback
    ) {
        boolean editing = existing != null;
        LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(activity, 20), dp(activity, 20), dp(activity, 20), dp(activity, 12));
        dialogSurface(activity, content);

        LinearLayout header = dialogHeader(activity, editing ? "✎" : "+",
                editing ? R.string.edit_keyword : R.string.add_keyword, false);
        LinearLayout.LayoutParams headerParams = matchWrap(activity);
        headerParams.setMargins(0, 0, 0, dp(activity, 18));
        content.addView(header, headerParams);

        content.addView(fieldLabel(activity, R.string.field_keyword));
        final EditText keywordInput = formInput(activity, R.string.keyword_hint);
        if (editing) {
            keywordInput.setText(existing.keyword);
            keywordInput.setSelection(keywordInput.length());
        }
        LinearLayout.LayoutParams keywordParams = matchWrap(activity);
        keywordParams.setMargins(0, dp(activity, 6), 0, dp(activity, 16));
        content.addView(keywordInput, keywordParams);

        content.addView(fieldLabel(activity, R.string.field_scope));
        final String[] scopeKeys = {
                RulesStore.SOURCE_AUTHOR,
                RulesStore.SOURCE_TEXT,
                RulesStore.SOURCE_MUSIC,
                RulesStore.SOURCE_CONTENT_TYPE
        };
        int[] scopeLabels = {
                R.string.scope_author,
                R.string.scope_content,
                R.string.scope_music,
                R.string.scope_content_type
        };
        final String scopeDefault = editing ? existing.source : RulesStore.SOURCE_TEXT;
        final boolean[] scopeSelected = new boolean[scopeKeys.length];
        for (int i = 0; i < scopeKeys.length; i++) {
            scopeSelected[i] = RulesStore.hasSource(scopeDefault, scopeKeys[i]);
        }
        LinearLayout scopeRow = new LinearLayout(activity);
        scopeRow.setOrientation(LinearLayout.HORIZONTAL);
        final TextView[] scopeChips = new TextView[scopeKeys.length];
        for (int i = 0; i < scopeKeys.length; i++) {
            final int index = i;
            TextView option = chip(activity, activity.getString(scopeLabels[i]),
                    scopeSelected[i]);
            scopeChips[i] = option;
            option.setOnClickListener(v -> {
                scopeSelected[index] = !scopeSelected[index];
                applyChipStyle(activity, scopeChips[index], scopeSelected[index]);
            });
            LinearLayout.LayoutParams params = weightWrap(activity, 1);
            if (i > 0) {
                params.setMargins(dp(activity, 6), 0, 0, 0);
            }
            scopeRow.addView(option, params);
        }
        LinearLayout.LayoutParams scopeParams = matchWrap(activity);
        scopeParams.setMargins(0, dp(activity, 6), 0, dp(activity, 16));
        content.addView(scopeRow, scopeParams);

        content.addView(fieldLabel(activity, R.string.field_mode));
        final String[] modeKeys = {RulesStore.MATCH_CONTAINS, RulesStore.MATCH_EXACT};
        int[] modeLabels = {R.string.mode_contains, R.string.mode_exact};
        final String[] selectedMode = {
                editing ? RulesStore.validMatchMode(existing.matchMode)
                        : RulesStore.MATCH_CONTAINS
        };
        LinearLayout modeRow = new LinearLayout(activity);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        final TextView[] modeChips = new TextView[modeKeys.length];
        for (int i = 0; i < modeKeys.length; i++) {
            final String key = modeKeys[i];
            TextView option = chip(activity, activity.getString(modeLabels[i]),
                    key.equals(selectedMode[0]));
            modeChips[i] = option;
            option.setOnClickListener(v -> {
                selectedMode[0] = key;
                for (int j = 0; j < modeChips.length; j++) {
                    applyChipStyle(activity, modeChips[j], modeKeys[j].equals(selectedMode[0]));
                }
            });
            LinearLayout.LayoutParams params = weightWrap(activity, 1);
            if (i > 0) {
                params.setMargins(dp(activity, 6), 0, 0, 0);
            }
            modeRow.addView(option, params);
        }
        LinearLayout.LayoutParams modeParams = matchWrap(activity);
        modeParams.setMargins(0, dp(activity, 6), 0, dp(activity, 16));
        content.addView(modeRow, modeParams);

        content.addView(fieldLabel(activity, R.string.field_reason));
        EditText reasonInput = formInput(activity, R.string.reason_hint);
        if (editing) {
            reasonInput.setText(existing.reason);
        }
        content.addView(reasonInput, matchWrap(activity));

        final AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(content)
                .create();
        LinearLayout actions = dialogActions(activity, android.R.string.ok, false);
        LinearLayout.LayoutParams actionParams = matchWrap(activity);
        actionParams.setMargins(0, dp(activity, 20), 0, 0);
        content.addView(actions, actionParams);

        Button cancelButton = (Button) actions.getChildAt(0);
        cancelButton.setOnClickListener(v -> dialog.dismiss());
        Button confirmButton = (Button) actions.getChildAt(actions.getChildCount() - 1);
        confirmButton.setOnClickListener(v -> {
            String keyword = keywordInput.getText().toString().trim();
            String reason = reasonInput.getText().toString().trim();
            if (keyword.isEmpty()) {
                keywordInput.setError(activity.getString(R.string.keyword_required));
                return;
            }
            if (reason.isEmpty()) {
                reason = activity.getString(R.string.manual_add_reason);
            }
            StringBuilder chosenScopes = new StringBuilder();
            for (int i = 0; i < scopeKeys.length; i++) {
                if (!scopeSelected[i]) {
                    continue;
                }
                if (chosenScopes.length() > 0) {
                    chosenScopes.append(RulesStore.SOURCE_SEPARATOR);
                }
                chosenScopes.append(scopeKeys[i]);
            }
            if (chosenScopes.length() == 0) {
                keywordInput.setError(activity.getString(R.string.scope_required));
                return;
            }
            String sources = chosenScopes.toString();
            if (editing) {
                RulesStore.updateRule(
                        activity, existing.id, keyword, reason,
                        sources, selectedMode[0], existing.enabled
                );
            } else {
                RulesStore.addOrUpdateRule(
                        activity, keyword, reason, sources, selectedMode[0]
                );
            }
            dialog.dismiss();
            callback.onSaved();
        });
        dialog.show();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setSoftInputMode(
                    android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            );
        }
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
