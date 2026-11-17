package com.yuhaojun.douyinadskipper;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.List;

public class SettingsActivity extends Activity {
    private static final String ACTION_ACCESSIBILITY_DETAILS_SETTINGS =
            "android.settings.ACCESSIBILITY_DETAILS_SETTINGS";
    private static final long STATUS_CHECK_INTERVAL_MS = 2_000L;

    private final Handler statusHandler = new Handler(Looper.getMainLooper());
    private final Runnable statusCheckRunnable = new Runnable() {
        @Override
        public void run() {
            updateStatus();
            statusHandler.postDelayed(this, STATUS_CHECK_INTERVAL_MS);
        }
    };

    private TextView statusView;
    private TextView diagnosticsView;
    private TextView rulesSummaryView;
    private Switch autoSkipSwitch;
    private Button accessibilityButton;
    private LinearLayout rulesContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(34), dp(24), dp(32));
        root.setBackgroundColor(UiKit.BACKGROUND);
        scrollView.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        Button back = UiKit.iconButton(this, "‹");
        back.setOnClickListener(v -> finish());
        header.addView(back, wrapWrap());

        LinearLayout titleBlock = new LinearLayout(this);
        titleBlock.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams titleBlockParams = weightWrap(1);
        titleBlockParams.setMargins(dp(12), 0, 0, 0);

        TextView title = UiKit.text(this, 20, UiKit.TEXT, true);
        title.setText(R.string.settings_title);
        titleBlock.addView(title, matchWrap());

        TextView subtitle = UiKit.text(this, 12, UiKit.MUTED, false);
        subtitle.setText(R.string.settings_subtitle);
        LinearLayout.LayoutParams subtitleParams = matchWrap();
        subtitleParams.setMargins(0, dp(4), 0, 0);
        titleBlock.addView(subtitle, subtitleParams);
        header.addView(titleBlock, titleBlockParams);
        root.addView(header, matchWrap());

        root.addView(createAccessibilityCard(), sectionParams());
        root.addView(createAutomationCard(), sectionParams());

        LinearLayout rulesHeader = new LinearLayout(this);
        rulesHeader.setOrientation(LinearLayout.HORIZONTAL);
        rulesHeader.setGravity(Gravity.CENTER_VERTICAL);
        TextView rulesTitle = UiKit.sectionTitle(this, R.string.rules_title);
        rulesHeader.addView(rulesTitle, weightWrap(1));

        Button addRuleButton = UiKit.primaryButton(this, R.string.add_keyword);
        addRuleButton.setOnClickListener(v -> showRuleDialog(null));
        rulesHeader.addView(addRuleButton, wrapWrap());
        root.addView(rulesHeader, sectionParams());

        rulesSummaryView = UiKit.text(this, 12, UiKit.MUTED, false);
        LinearLayout.LayoutParams rulesSummaryParams = matchWrap();
        rulesSummaryParams.setMargins(0, dp(7), 0, dp(12));
        root.addView(rulesSummaryView, rulesSummaryParams);

        rulesContainer = new LinearLayout(this);
        rulesContainer.setOrientation(LinearLayout.VERTICAL);
        root.addView(rulesContainer, matchWrap());

        root.addView(UiKit.sectionTitle(this, R.string.status_title), sectionParams());
        diagnosticsView = UiKit.text(this, 12, Color.rgb(71, 85, 105), false);
        diagnosticsView.setLineSpacing(0, 1.15f);
        diagnosticsView.setPadding(dp(14), dp(12), dp(14), dp(12));
        diagnosticsView.setBackground(
                UiKit.rounded(Color.rgb(249, 250, 251), dp(12))
        );
        LinearLayout.LayoutParams diagnosticsParams = matchWrap();
        diagnosticsParams.setMargins(0, dp(10), 0, 0);
        root.addView(diagnosticsView, diagnosticsParams);

        root.addView(UiKit.sectionTitle(this, R.string.data_title), sectionParams());
        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setGravity(Gravity.CENTER_VERTICAL);

        Button appSettingsButton = UiKit.secondaryButton(this, R.string.open_app_settings);
        appSettingsButton.setOnClickListener(v -> openAppSettings());
        LinearLayout.LayoutParams appSettingsParams = weightWrap(1);
        appSettingsParams.setMargins(0, 0, dp(5), 0);
        actionRow.addView(appSettingsButton, appSettingsParams);

        Button clearHistoryButton = UiKit.dangerButton(this, R.string.clear_history);
        clearHistoryButton.setOnClickListener(v -> confirmClearHistory());
        LinearLayout.LayoutParams clearParams = weightWrap(1);
        clearParams.setMargins(dp(5), 0, 0, 0);
        actionRow.addView(clearHistoryButton, clearParams);
        root.addView(actionRow, matchWrap());

        setContentView(scrollView);
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderSettings();
        statusHandler.removeCallbacks(statusCheckRunnable);
        statusHandler.postDelayed(statusCheckRunnable, STATUS_CHECK_INTERVAL_MS);
    }

    @Override
    protected void onPause() {
        statusHandler.removeCallbacks(statusCheckRunnable);
        super.onPause();
    }

    private LinearLayout createAccessibilityCard() {
        LinearLayout card = UiKit.card(this);

        TextView title = UiKit.text(this, 16, UiKit.TEXT, true);
        title.setText(R.string.accessibility_title);
        card.addView(title, matchWrap());

        statusView = UiKit.text(this, 13, UiKit.GREEN, true);
        statusView.setGravity(Gravity.CENTER);
        statusView.setPadding(dp(12), dp(8), dp(12), dp(8));
        LinearLayout.LayoutParams statusParams = matchWrap();
        statusParams.setMargins(0, dp(10), 0, dp(8));
        card.addView(statusView, statusParams);

        accessibilityButton = UiKit.secondaryButton(this, R.string.open_service_settings);
        accessibilityButton.setOnClickListener(v -> openAccessibilityServiceSettings());
        card.addView(accessibilityButton, matchWrap());
        return card;
    }

    private LinearLayout createAutomationCard() {
        LinearLayout card = UiKit.card(this);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout textBlock = new LinearLayout(this);
        textBlock.setOrientation(LinearLayout.VERTICAL);

        TextView title = UiKit.text(this, 16, UiKit.TEXT, true);
        title.setText(R.string.automation_title);
        textBlock.addView(title, matchWrap());

        TextView description = UiKit.text(this, 12, UiKit.MUTED, false);
        description.setText(R.string.automation_description);
        LinearLayout.LayoutParams descriptionParams = matchWrap();
        descriptionParams.setMargins(0, dp(4), dp(12), 0);
        textBlock.addView(description, descriptionParams);
        row.addView(textBlock, weightWrap(1));

        autoSkipSwitch = new Switch(this);
        autoSkipSwitch.setTextSize(12);
        autoSkipSwitch.setThumbTintList(UiKit.switchThumbColors());
        autoSkipSwitch.setTrackTintList(UiKit.switchTrackColors());
        autoSkipSwitch.setChecked(RulesStore.isAutoSkipEnabled(this));
        updateAutoSkipSwitchLabel(autoSkipSwitch.isChecked());
        autoSkipSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                {
                    RulesStore.setAutoSkipEnabled(this, isChecked);
                    updateAutoSkipSwitchLabel(isChecked);
                }
        );
        row.addView(autoSkipSwitch, wrapWrap());
        card.addView(row, matchWrap());
        return card;
    }

    private void renderSettings() {
        boolean autoSkipEnabled = RulesStore.isAutoSkipEnabled(this);
        autoSkipSwitch.setChecked(autoSkipEnabled);
        updateAutoSkipSwitchLabel(autoSkipEnabled);
        updateStatus();
        renderRules();
    }

    private void updateAutoSkipSwitchLabel(boolean enabled) {
        autoSkipSwitch.setText(
                enabled ? R.string.abbreviated_enabled : R.string.abbreviated_disabled
        );
        autoSkipSwitch.setTextColor(enabled ? UiKit.ACCENT : UiKit.MUTED);
    }

    private void updateStatus() {
        int state = Diagnostics.serviceStatus(this);
        boolean live = state == Diagnostics.SERVICE_LIVE;
        statusView.setText(
                state == Diagnostics.SERVICE_LIVE ? R.string.service_enabled
                        : state == Diagnostics.SERVICE_STALE ? R.string.service_settings_stale
                        : R.string.service_disabled
        );
        statusView.setTextColor(live ? UiKit.GREEN : UiKit.ACCENT);
        statusView.setBackground(UiKit.rounded(
                live ? UiKit.GREEN_SOFT : UiKit.ACCENT_SOFT,
                dp(10)
        ));
        accessibilityButton.setText(
                state == Diagnostics.SERVICE_LIVE ? R.string.service_enabled_short
                        : state == Diagnostics.SERVICE_STALE ? R.string.service_reopen
                        : R.string.open_service_settings
        );
        if (diagnosticsView != null) {
            diagnosticsView.setText(Diagnostics.readUserSummary(this));
        }
    }

    private void renderRules() {
        rulesContainer.removeAllViews();
        List<RulesStore.KeywordRule> rules = RulesStore.getRules(this);
        int enabledCount = 0;
        for (RulesStore.KeywordRule rule : rules) {
            if (rule.enabled) {
                enabledCount++;
            }
        }
        rulesSummaryView.setText(getString(
                R.string.rules_summary,
                rules.size(),
                enabledCount
        ));

        if (rules.isEmpty()) {
            LinearLayout empty = UiKit.card(this);
            TextView emptyText = UiKit.text(this, 13, UiKit.MUTED, false);
            emptyText.setText(R.string.no_rules);
            emptyText.setGravity(Gravity.CENTER);
            empty.addView(emptyText, matchWrap());
            rulesContainer.addView(empty, cardParams());
            return;
        }

        for (RulesStore.KeywordRule rule : rules) {
            rulesContainer.addView(createRuleView(rule), cardParams());
        }
    }

    private LinearLayout createRuleView(RulesStore.KeywordRule rule) {
        LinearLayout card = UiKit.card(this);

        TextView keywordView = UiKit.text(this, 16, UiKit.TEXT, true);
        keywordView.setText(rule.keyword);
        card.addView(keywordView, matchWrap());

        TextView detailView = UiKit.text(this, 12, UiKit.MUTED, false);
        detailView.setText(getString(
                R.string.rule_detail,
                sourceLabel(rule.source),
                buildReasonText(rule.reason)
        ));
        LinearLayout.LayoutParams detailParams = matchWrap();
        detailParams.setMargins(0, dp(5), 0, dp(10));
        card.addView(detailView, detailParams);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);

        CheckBox enabled = new CheckBox(this);
        enabled.setText(R.string.enabled);
        enabled.setTextColor(UiKit.MUTED);
        enabled.setTextSize(13);
        enabled.setButtonTintList(ColorStateList.valueOf(UiKit.ACCENT));
        enabled.setChecked(rule.enabled);
        enabled.setOnCheckedChangeListener((buttonView, isChecked) -> {
            RulesStore.setRuleEnabled(this, rule.id, isChecked);
            renderRules();
        });
        actions.addView(enabled, weightWrap(1));

        Button edit = UiKit.secondaryButton(this, R.string.edit);
        edit.setOnClickListener(v -> showRuleDialog(rule));
        LinearLayout.LayoutParams editParams = weightWrap(1);
        editParams.setMargins(dp(4), 0, dp(4), 0);
        actions.addView(edit, editParams);

        Button delete = UiKit.dangerButton(this, R.string.delete);
        delete.setOnClickListener(v -> confirmDeleteRule(rule));
        actions.addView(delete, weightWrap(1));

        card.addView(actions, matchWrap());
        return card;
    }

    private void showRuleDialog(RulesStore.KeywordRule existing) {
        boolean editing = existing != null;
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(8), dp(20), 0);

        EditText keywordInput = new EditText(this);
        keywordInput.setHint(R.string.keyword_hint);
        keywordInput.setSingleLine(false);
        if (editing) {
            keywordInput.setText(existing.keyword);
            keywordInput.setSelection(keywordInput.length());
        }
        content.addView(keywordInput, matchWrap());

        EditText reasonInput = new EditText(this);
        reasonInput.setHint(R.string.reason_hint);
        reasonInput.setSingleLine(false);
        reasonInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        if (editing) {
            reasonInput.setText(existing.reason);
        }
        LinearLayout.LayoutParams reasonParams = matchWrap();
        reasonParams.setMargins(0, dp(12), 0, 0);
        content.addView(reasonInput, reasonParams);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(editing ? R.string.edit_keyword : R.string.add_keyword)
                .setView(content)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String keyword = keywordInput.getText().toString().trim();
                    String reason = reasonInput.getText().toString().trim();
                    if (keyword.isEmpty()) {
                        keywordInput.setError(getString(R.string.keyword_required));
                        return;
                    }
                    if (reason.isEmpty()) {
                        reason = getString(R.string.manual_add_reason);
                    }
                    if (editing) {
                        RulesStore.updateRule(this, existing.id, keyword, reason, existing.enabled);
                    } else {
                        RulesStore.addOrUpdateRule(
                                this,
                                keyword,
                                reason,
                                RulesStore.SOURCE_TEXT
                        );
                    }
                    dialog.dismiss();
                    renderRules();
                }));
        dialog.show();
        dialog.getWindow().setSoftInputMode(
                android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        );
    }

    private void confirmDeleteRule(RulesStore.KeywordRule rule) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_keyword)
                .setMessage(getString(R.string.delete_keyword_message, rule.keyword))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    RulesStore.deleteRule(this, rule.id);
                    renderRules();
                })
                .show();
    }

    private void confirmClearHistory() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.clear_history)
                .setMessage(R.string.clear_history_message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.clear, (dialog, which) ->
                        RulesStore.clearHistory(this)
                )
                .show();
    }

    private void openAccessibilityServiceSettings() {
        try {
            Intent intent = new Intent(ACTION_ACCESSIBILITY_DETAILS_SETTINGS);
            intent.putExtra(
                    Intent.EXTRA_COMPONENT_NAME,
                    new ComponentName(this, DouyinAdSkipAccessibilityService.class)
            );
            startActivity(intent);
        } catch (RuntimeException exception) {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        }
    }

    private void openAppSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.parse("package:" + getPackageName()));
        startActivity(intent);
    }

    private String sourceLabel(String source) {
        if (RulesStore.SOURCE_AUTHOR.equals(source)) {
            return getString(R.string.source_author);
        }
        if (RulesStore.SOURCE_MUSIC.equals(source)) {
            return getString(R.string.source_music);
        }
        if (RulesStore.SOURCE_CONTENT_TYPE.equals(source)) {
            return getString(R.string.source_content_type);
        }
        return getString(R.string.source_text);
    }

    private String buildReasonText(String reason) {
        return TextUtils.isEmpty(reason) ? getString(R.string.reason_unknown) : reason;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return UiKit.matchWrap(this);
    }

    private LinearLayout.LayoutParams wrapWrap() {
        return UiKit.wrapWrap(this);
    }

    private LinearLayout.LayoutParams weightWrap(int weight) {
        return UiKit.weightWrap(this, weight);
    }

    private LinearLayout.LayoutParams sectionParams() {
        LinearLayout.LayoutParams params = matchWrap();
        params.setMargins(0, dp(22), 0, 0);
        return params;
    }

    private LinearLayout.LayoutParams cardParams() {
        LinearLayout.LayoutParams params = matchWrap();
        params.setMargins(0, 0, 0, dp(10));
        return params;
    }

    private int dp(int value) {
        return UiKit.dp(this, value);
    }
}
