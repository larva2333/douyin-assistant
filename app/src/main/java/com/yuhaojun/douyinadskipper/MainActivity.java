package com.yuhaojun.douyinadskipper;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.SpannableStringBuilder;
import android.text.InputType;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;
import android.text.style.LeadingMarginSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    static final String EXTRA_OPEN_HISTORY = "extra_open_history";
    private static final String ACTION_ACCESSIBILITY_DETAILS_SETTINGS =
            "android.settings.ACCESSIBILITY_DETAILS_SETTINGS";
    private static final int TAB_HISTORY = 0;
    private static final int TAB_RULES = 1;
    private static final int REQUEST_POST_NOTIFICATIONS = 41;
    private static final long STATUS_CHECK_INTERVAL_MS = 2_000L;

    private final Handler statusHandler = new Handler(Looper.getMainLooper());
    private final Runnable statusCheckRunnable = new Runnable() {
        @Override
        public void run() {
            updateStatus();
            statusHandler.postDelayed(this, STATUS_CHECK_INTERVAL_MS);
        }
    };

    private ScrollView scrollView;
    private Button historyTabButton;
    private Button rulesTabButton;
    private FrameLayout tabBar;
    private View tabIndicator;
    private LinearLayout historyContent;
    private LinearLayout rulesContent;
    private LinearLayout historyContainer;
    private LinearLayout rulesContainer;
    private LinearLayout contentTypeContainer;
    private TextView historySummaryView;
    private TextView rulesSummaryView;
    private TextView statusView;
    private TextView diagnosticsView;
    private TextView statusBriefView;
    private View statusDetailsView;
    private ChevronView statusArrowView;
    private boolean statusExpanded = false;
    private Button clearHistoryButton;
    private Button accessibilityButton;
    private Button skipMethodButton;
    private Button watchdogIntervalButton;
    private Switch autoSkipSwitch;
    private int selectedTab = TAB_HISTORY;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(38), dp(24), dp(32));
        root.setBackgroundColor(UiKit.BACKGROUND);
        scrollView.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = UiKit.text(this, 20, UiKit.TEXT, true);
        title.setText(R.string.app_name);
        titleRow.addView(title, wrapWrap());

        TextView version = UiKit.text(this, 10, UiKit.ACCENT, true);
        version.setText(installedVersionLabel());
        version.setGravity(Gravity.CENTER);
        version.setPadding(dp(8), dp(4), dp(8), dp(4));
        version.setBackground(UiKit.rounded(UiKit.ACCENT_SOFT, dp(10)));
        LinearLayout.LayoutParams versionParams = wrapWrap();
        versionParams.setMargins(dp(8), dp(1), 0, 0);
        titleRow.addView(version, versionParams);
        root.addView(titleRow, matchWrap());

        TextView subtitle = UiKit.text(this, 12, UiKit.MUTED, false);
        subtitle.setText(R.string.home_subtitle);
        LinearLayout.LayoutParams subtitleParams = matchWrap();
        subtitleParams.setMargins(0, dp(5), 0, 0);
        root.addView(subtitle, subtitleParams);

        LinearLayout headerControls = createHeaderControls();
        LinearLayout.LayoutParams headerControlsParams = matchWrap();
        headerControlsParams.setMargins(0, dp(16), 0, 0);
        root.addView(headerControls, headerControlsParams);

        tabBar = new FrameLayout(this);
        tabBar.setBackground(UiKit.rounded(UiKit.SURFACE, dp(16)));
        LinearLayout.LayoutParams tabBarParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(46)
        );
        tabBarParams.setMargins(0, dp(14), 0, 0);

        tabIndicator = new View(this);
        tabIndicator.setBackground(UiKit.rounded(UiKit.ACCENT_SOFT, dp(12)));
        FrameLayout.LayoutParams indicatorParams = new FrameLayout.LayoutParams(
                0,
                dp(38)
        );
        indicatorParams.setMargins(dp(4), dp(4), dp(4), dp(4));
        indicatorParams.gravity = Gravity.TOP | Gravity.START;
        tabBar.addView(tabIndicator, indicatorParams);

        LinearLayout tabButtons = new LinearLayout(this);
        tabButtons.setOrientation(LinearLayout.HORIZONTAL);
        tabButtons.setPadding(dp(4), dp(4), dp(4), dp(4));

        historyTabButton = createTabButton(getString(R.string.tab_history));
        historyTabButton.setOnClickListener(view -> switchTab(TAB_HISTORY));
        tabButtons.addView(historyTabButton, weightWrap(1));

        rulesTabButton = createTabButton(getString(R.string.tab_rules));
        rulesTabButton.setOnClickListener(view -> switchTab(TAB_RULES));
        tabButtons.addView(rulesTabButton, weightWrap(1));
        tabBar.addView(tabButtons, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        tabBar.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) ->
                updateTabIndicator(false)
        );
        root.addView(tabBar, tabBarParams);

        LinearLayout tabContent = new LinearLayout(this);
        tabContent.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams contentParams = matchWrap();
        contentParams.setMargins(0, dp(18), 0, 0);
        root.addView(tabContent, contentParams);

        historyContent = createHistoryContent();
        rulesContent = createRulesContent();
        tabContent.addView(historyContent, matchWrap());
        tabContent.addView(rulesContent, matchWrap());

        setContentView(scrollView);
        switchTab(TAB_HISTORY, false);
        requestNotificationPermissionIfNeeded();
    }

    /**
     * 失效提醒靠通知栏常驻条目，Android 13+ 没有这个权限就什么都发不出来。
     * 一进应用就申请，别等到服务已经挂了才想起来要权限。
     */
    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return;
        }
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                == PackageManager.PERMISSION_GRANTED) {
            return;
        }
        requestPermissions(
                new String[]{Manifest.permission.POST_NOTIFICATIONS},
                REQUEST_POST_NOTIFICATIONS
        );
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent != null && intent.getBooleanExtra(EXTRA_OPEN_HISTORY, false)) {
            switchTab(TAB_HISTORY);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        renderAll();
        // 打开应用时确认巡检还挂着；服务已经活着就把失效提醒撤掉
        ServiceWatchdog.schedule(this);
        int state = Diagnostics.serviceStatus(this);
        if (state == Diagnostics.SERVICE_LIVE) {
            ServiceGuardNotifier.clear(this);
        } else if (RulesStore.isAutoSkipEnabled(this)
                && Diagnostics.hasEverEnabled(this)
                && AccessibilityRestorer.tryRestore(this, state == Diagnostics.SERVICE_STALE)) {
            statusHandler.postDelayed(this::updateStatus, 450L);
        }
        statusHandler.removeCallbacks(statusCheckRunnable);
        statusHandler.postDelayed(statusCheckRunnable, STATUS_CHECK_INTERVAL_MS);
    }

    @Override
    protected void onPause() {
        statusHandler.removeCallbacks(statusCheckRunnable);
        super.onPause();
    }

    private LinearLayout createHistoryContent() {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(UiKit.sectionTitle(this, R.string.history_title), weightWrap(1));

        clearHistoryButton = UiKit.dangerButton(this, R.string.clear);
        clearHistoryButton.setOnClickListener(view -> confirmClearHistory());
        header.addView(clearHistoryButton, wrapWrap());
        content.addView(header, matchWrap());

        historySummaryView = UiKit.text(this, 12, UiKit.MUTED, false);
        LinearLayout.LayoutParams summaryParams = matchWrap();
        summaryParams.setMargins(0, dp(7), 0, dp(14));
        content.addView(historySummaryView, summaryParams);

        historyContainer = new LinearLayout(this);
        historyContainer.setOrientation(LinearLayout.VERTICAL);
        content.addView(historyContainer, matchWrap());
        return content;
    }

    private LinearLayout createRulesContent() {
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);

        LinearLayout rulesHeader = new LinearLayout(this);
        rulesHeader.setOrientation(LinearLayout.HORIZONTAL);
        rulesHeader.setGravity(Gravity.CENTER_VERTICAL);
        rulesHeader.addView(UiKit.sectionTitle(this, R.string.rules_title), weightWrap(1));

        Button addRuleButton = UiKit.compactPrimaryButton(this, R.string.add_keyword);
        addRuleButton.setOnClickListener(view -> showRuleDialog(null));
        rulesHeader.addView(addRuleButton, wrapWrap());
        content.addView(rulesHeader, matchWrap());

        rulesSummaryView = UiKit.text(this, 12, UiKit.MUTED, false);
        LinearLayout.LayoutParams summaryParams = matchWrap();
        summaryParams.setMargins(0, dp(7), 0, dp(12));
        content.addView(rulesSummaryView, summaryParams);

        rulesContainer = new LinearLayout(this);
        rulesContainer.setOrientation(LinearLayout.VERTICAL);
        content.addView(rulesContainer, matchWrap());

        LinearLayout footerActions = new LinearLayout(this);
        footerActions.setOrientation(LinearLayout.HORIZONTAL);
        footerActions.setGravity(Gravity.CENTER_VERTICAL);

        Button refreshButton = UiKit.compactSecondaryButton(this, R.string.refresh);
        refreshButton.setOnClickListener(view -> renderAll());
        LinearLayout.LayoutParams refreshParams = weightWrap(1);
        refreshParams.setMargins(0, 0, dp(5), 0);
        footerActions.addView(refreshButton, refreshParams);

        Button appSettingsButton = UiKit.compactSecondaryButton(this, R.string.open_app_settings);
        appSettingsButton.setOnClickListener(view -> openAppSettings());
        LinearLayout.LayoutParams appSettingsParams = weightWrap(1);
        appSettingsParams.setMargins(dp(5), 0, 0, 0);
        footerActions.addView(appSettingsButton, appSettingsParams);

        LinearLayout.LayoutParams footerParams = matchWrap();
        footerParams.setMargins(0, dp(14), 0, 0);
        content.addView(footerActions, footerParams);
        return content;
    }

    private LinearLayout createStatusSection() {
        LinearLayout section = new LinearLayout(this);
        section.setOrientation(LinearLayout.VERTICAL);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout textBlock = new LinearLayout(this);
        textBlock.setOrientation(LinearLayout.VERTICAL);

        TextView title = UiKit.text(this, 14, UiKit.TEXT, true);
        title.setText(R.string.status_title);
        textBlock.addView(title, matchWrap());

        statusBriefView = UiKit.text(this, 12, UiKit.MUTED, false);
        LinearLayout.LayoutParams briefParams = matchWrap();
        briefParams.setMargins(0, dp(4), dp(12), 0);
        textBlock.addView(statusBriefView, briefParams);
        header.addView(textBlock, weightWrap(1));

        statusArrowView = new ChevronView(this);
        LinearLayout.LayoutParams arrowParams = wrapWrap();
        arrowParams.width = dp(30);
        arrowParams.height = dp(30);
        header.addView(statusArrowView, arrowParams);
        section.addView(header, matchWrap());

        diagnosticsView = UiKit.text(this, 12, Color.rgb(71, 85, 105), false);
        diagnosticsView.setTypeface(Typeface.DEFAULT, Typeface.NORMAL);
        diagnosticsView.setLineSpacing(0, 1.15f);
        diagnosticsView.setPadding(0, dp(2), 0, 0);
        LinearLayout.LayoutParams diagnosticsParams = matchWrap();
        diagnosticsParams.setMargins(0, dp(12), 0, 0);
        section.addView(diagnosticsView, diagnosticsParams);
        statusDetailsView = diagnosticsView;

        header.setOnClickListener(view -> setStatusExpanded(!statusExpanded));
        setStatusExpanded(statusExpanded);
        return section;
    }

    private void setStatusExpanded(boolean expanded) {
        statusExpanded = expanded;
        statusDetailsView.setVisibility(expanded ? View.VISIBLE : View.GONE);
        statusArrowView.setExpanded(expanded);
    }

    private LinearLayout createHeaderControls() {
        LinearLayout card = UiKit.card(this);

        card.addView(createStatusSection(), matchWrap());
        addHeaderDivider(card);

        LinearLayout accessibilityRow = new LinearLayout(this);
        accessibilityRow.setOrientation(LinearLayout.HORIZONTAL);
        accessibilityRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout accessibilityText = new LinearLayout(this);
        accessibilityText.setOrientation(LinearLayout.VERTICAL);

        TextView accessibilityTitle = UiKit.text(this, 14, UiKit.TEXT, true);
        accessibilityTitle.setText(R.string.accessibility_title);
        accessibilityText.addView(accessibilityTitle, matchWrap());

        statusView = UiKit.text(this, 12, UiKit.GREEN, true);
        LinearLayout.LayoutParams statusParams = matchWrap();
        statusParams.setMargins(0, dp(3), 0, 0);
        accessibilityText.addView(statusView, statusParams);
        accessibilityRow.addView(accessibilityText, weightWrap(1));

        accessibilityButton = UiKit.compactSecondaryButton(this, R.string.view_service_settings);
        accessibilityButton.setOnClickListener(view -> handleAccessibilityButtonClick());
        LinearLayout.LayoutParams accessibilityButtonParams = wrapWrap();
        accessibilityButtonParams.setMargins(dp(12), 0, 0, 0);
        accessibilityRow.addView(accessibilityButton, accessibilityButtonParams);
        card.addView(accessibilityRow, matchWrap());

        View divider = new View(this);
        divider.setBackgroundColor(UiKit.BORDER);
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(1)
        );
        dividerParams.setMargins(0, dp(12), 0, dp(12));
        card.addView(divider, dividerParams);

        LinearLayout automationRow = new LinearLayout(this);
        automationRow.setOrientation(LinearLayout.HORIZONTAL);
        automationRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout textBlock = new LinearLayout(this);
        textBlock.setOrientation(LinearLayout.VERTICAL);

        TextView title = UiKit.text(this, 14, UiKit.TEXT, true);
        title.setText(R.string.automation_title);
        textBlock.addView(title, matchWrap());

        TextView description = UiKit.text(this, 12, UiKit.MUTED, false);
        description.setText(R.string.automation_description);
        LinearLayout.LayoutParams descriptionParams = matchWrap();
        descriptionParams.setMargins(0, dp(4), dp(12), 0);
        textBlock.addView(description, descriptionParams);
        automationRow.addView(textBlock, weightWrap(1));

        autoSkipSwitch = new Switch(this);
        autoSkipSwitch.setTextSize(12);
        autoSkipSwitch.setThumbTintList(UiKit.switchThumbColors());
        autoSkipSwitch.setTrackTintList(UiKit.switchTrackColors());
        autoSkipSwitch.setChecked(RulesStore.isAutoSkipEnabled(this));
        updateAutoSkipSwitchLabel(autoSkipSwitch.isChecked());
        autoSkipSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            RulesStore.setAutoSkipEnabled(this, isChecked);
            updateAutoSkipSwitchLabel(isChecked);
        });
        automationRow.addView(autoSkipSwitch, wrapWrap());

        card.addView(automationRow, matchWrap());
        addHeaderDivider(card);

        skipMethodButton = UiKit.compactSecondaryButton(this, R.string.skip_method_swipe_up);
        skipMethodButton.setOnClickListener(view -> showSkipMethodDialog());
        card.addView(
                createActionSettingRow(
                        R.string.skip_method_title,
                        R.string.skip_method_description,
                        skipMethodButton
                ),
                matchWrap()
        );
        addHeaderDivider(card);

        watchdogIntervalButton = UiKit.compactSecondaryButton(this, R.string.watchdog_interval_title);
        watchdogIntervalButton.setOnClickListener(view -> showWatchdogIntervalDialog());
        card.addView(
                createActionSettingRow(
                        R.string.watchdog_interval_title,
                        R.string.watchdog_interval_description,
                        watchdogIntervalButton
                ),
                matchWrap()
        );
        addHeaderDivider(card);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView contentTypeTitle = UiKit.text(this, 14, UiKit.TEXT, true);
        contentTypeTitle.setText(R.string.content_type_title);
        header.addView(contentTypeTitle, weightWrap(1));

        Button addTypeButton = UiKit.compactSecondaryButton(this, R.string.add_content_type);
        addTypeButton.setOnClickListener(view -> showContentTypeDialog());
        header.addView(addTypeButton, wrapWrap());
        card.addView(header, matchWrap());

        TextView contentTypeDescription = UiKit.text(this, 12, UiKit.MUTED, false);
        contentTypeDescription.setText(R.string.content_type_description);
        LinearLayout.LayoutParams contentTypeDescriptionParams = matchWrap();
        contentTypeDescriptionParams.setMargins(0, dp(4), 0, dp(8));
        card.addView(contentTypeDescription, contentTypeDescriptionParams);

        contentTypeContainer = new LinearLayout(this);
        contentTypeContainer.setOrientation(LinearLayout.VERTICAL);
        contentTypeContainer.setGravity(Gravity.CENTER_VERTICAL);
        card.addView(contentTypeContainer, matchWrap());
        return card;
    }

    private LinearLayout createActionSettingRow(int titleRes, int descriptionRes, Button button) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout textBlock = new LinearLayout(this);
        textBlock.setOrientation(LinearLayout.VERTICAL);

        TextView title = UiKit.text(this, 14, UiKit.TEXT, true);
        title.setText(titleRes);
        textBlock.addView(title, matchWrap());

        TextView description = UiKit.text(this, 12, UiKit.MUTED, false);
        description.setText(descriptionRes);
        LinearLayout.LayoutParams descriptionParams = matchWrap();
        descriptionParams.setMargins(0, dp(4), dp(12), 0);
        textBlock.addView(description, descriptionParams);
        row.addView(textBlock, weightWrap(1));
        row.addView(button, wrapWrap());
        return row;
    }

    private void addHeaderDivider(LinearLayout card) {
        View divider = new View(this);
        divider.setBackgroundColor(UiKit.BORDER);
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(1)
        );
        dividerParams.setMargins(0, dp(12), 0, dp(12));
        card.addView(divider, dividerParams);
    }

    private Button createTabButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextSize(13);
        button.setAllCaps(false);
        button.setGravity(Gravity.CENTER);
        button.setMinHeight(dp(38));
        button.setMinimumHeight(dp(38));
        button.setPadding(dp(10), dp(6), dp(10), dp(6));
        button.setStateListAnimator(null);
        return button;
    }

    private void switchTab(int tab) {
        switchTab(tab, true);
    }

    private void switchTab(int tab, boolean animate) {
        boolean changed = selectedTab != tab;
        selectedTab = tab;
        historyContent.setVisibility(tab == TAB_HISTORY ? View.VISIBLE : View.GONE);
        rulesContent.setVisibility(tab == TAB_RULES ? View.VISIBLE : View.GONE);
        styleTab(historyTabButton, tab == TAB_HISTORY);
        styleTab(rulesTabButton, tab == TAB_RULES);
        updateTabIndicator(animate && changed);
        renderAll();
    }

    private void styleTab(Button button, boolean selected) {
        button.setTextColor(selected ? UiKit.ACCENT : UiKit.MUTED);
        button.setTypeface(Typeface.create(
                "sans-serif",
                selected ? Typeface.BOLD : Typeface.NORMAL
        ));
        button.setBackgroundColor(Color.TRANSPARENT);
    }

    private void updateTabIndicator(boolean animate) {
        if (tabBar.getWidth() == 0) {
            tabBar.post(() -> updateTabIndicator(animate));
            return;
        }
        int availableWidth = tabBar.getWidth() - dp(8);
        int itemWidth = availableWidth / 2;
        float targetX = dp(4) + (selectedTab == TAB_HISTORY ? 0 : itemWidth);

        ViewGroup.LayoutParams layoutParams = tabIndicator.getLayoutParams();
        if (layoutParams.width != itemWidth) {
            layoutParams.width = itemWidth;
            tabIndicator.setLayoutParams(layoutParams);
        }

        tabIndicator.animate().cancel();
        if (animate) {
            tabIndicator.animate()
                    .translationX(targetX)
                    .setDuration(220L)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        } else {
            tabIndicator.setTranslationX(targetX);
        }
    }

    private void renderAll() {
        boolean autoSkipEnabled = RulesStore.isAutoSkipEnabled(this);
        autoSkipSwitch.setChecked(autoSkipEnabled);
        updateAutoSkipSwitchLabel(autoSkipEnabled);
        updateStatus();
        renderHistory();
        renderRules();
    }

    private void updateStatus() {
        updateSkipMethodButton();
        updateWatchdogIntervalButton();
        int state = Diagnostics.serviceStatus(this);
        boolean live = state == Diagnostics.SERVICE_LIVE;
        statusView.setText(
                state == Diagnostics.SERVICE_LIVE ? R.string.service_on_short
                        : state == Diagnostics.SERVICE_STALE ? R.string.service_on_stale
                        : R.string.service_off_short
        );
        statusView.setTextColor(live ? UiKit.GREEN : UiKit.ACCENT);
        accessibilityButton.setText(
                state == Diagnostics.SERVICE_LIVE ? R.string.view_service_settings
                        : state == Diagnostics.SERVICE_STALE ? R.string.service_reopen
                        : R.string.enable_service_settings
        );
        statusBriefView.setText(Diagnostics.readBriefSummary(this));
        statusBriefView.setTextColor(live ? UiKit.GREEN : UiKit.MUTED);
        diagnosticsView.setText(boldLabels(Diagnostics.readUserSummary(this)));
    }

    /** 把详情每行冒号前的 label 加粗，值换行后悬挂缩进对齐到 label 之后。 */
    private SpannableStringBuilder boldLabels(String summary) {
        SpannableStringBuilder builder = new SpannableStringBuilder(summary);
        String[] lines = summary.split("\n", -1);
        int charWidth = Math.round(diagnosticsView.getTextSize());
        int start = 0;
        for (String line : lines) {
            int lineEnd = start + line.length();
            int colon = line.indexOf("：");
            if (colon < 0) {
                colon = line.indexOf(":");
            }
            if (colon >= 0) {
                int labelEnd = start + colon + 1;
                builder.setSpan(
                        new StyleSpan(Typeface.BOLD),
                        start,
                        labelEnd,
                        SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE
                );
                builder.setSpan(
                        new ForegroundColorSpan(UiKit.TEXT),
                        start,
                        labelEnd,
                        SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE
                );
                // 首行不缩进，换行后缩进到值起始位置
                int indent = (colon + 1) * charWidth;
                builder.setSpan(
                        new LeadingMarginSpan.Standard(0, indent),
                        start,
                        lineEnd,
                        SpannableStringBuilder.SPAN_EXCLUSIVE_EXCLUSIVE
                );
            }
            start += line.length() + 1;
        }
        return builder;
    }

    private void updateSkipMethodButton() {
        if (skipMethodButton == null) {
            return;
        }
        skipMethodButton.setText(
                SettingsStore.SKIP_METHOD_NOT_INTERESTED.equals(
                        SettingsStore.getSkipMethod(this)
                ) ? R.string.skip_method_not_interested
                        : R.string.skip_method_swipe_up
        );
    }

    private void showSkipMethodDialog() {
        final String[] values = {
                SettingsStore.SKIP_METHOD_SWIPE_UP,
                SettingsStore.SKIP_METHOD_NOT_INTERESTED
        };
        String[] labels = {
                getString(R.string.skip_method_swipe_up),
                getString(R.string.skip_method_not_interested)
        };
        int checked = SettingsStore.SKIP_METHOD_NOT_INTERESTED.equals(
                SettingsStore.getSkipMethod(this)
        ) ? 1 : 0;
        UiKit.showChoiceDialog(this, "↕", R.string.skip_method_title, labels, checked,
                which -> {
                    SettingsStore.setSkipMethod(this, values[which]);
                    updateSkipMethodButton();
                });
    }

    private void updateWatchdogIntervalButton() {
        if (watchdogIntervalButton == null) {
            return;
        }
        watchdogIntervalButton.setText(getString(
                R.string.watchdog_interval_minutes,
                SettingsStore.getWatchdogIntervalMinutes(this)
        ));
    }

    private void showWatchdogIntervalDialog() {
        final int[] options = SettingsStore.WATCHDOG_INTERVAL_OPTIONS_MINUTES;
        int current = SettingsStore.getWatchdogIntervalMinutes(this);
        String[] labels = new String[options.length];
        int checked = 0;
        for (int i = 0; i < options.length; i++) {
            labels[i] = getString(R.string.watchdog_interval_minutes, options[i]);
            if (options[i] == current) {
                checked = i;
            }
        }
        UiKit.showChoiceDialog(this, "⏱", R.string.watchdog_interval_title, labels, checked,
                which -> {
                    SettingsStore.setWatchdogIntervalMinutes(this, options[which]);
                    ServiceWatchdog.schedule(this);
                    updateWatchdogIntervalButton();
                });
    }

    private void updateAutoSkipSwitchLabel(boolean enabled) {
        autoSkipSwitch.setText(
                enabled ? R.string.abbreviated_enabled : R.string.abbreviated_disabled
        );
        autoSkipSwitch.setTextColor(enabled ? UiKit.ACCENT : UiKit.MUTED);
    }

    private void renderHistory() {
        historyContainer.removeAllViews();
        List<RulesStore.SkipRecord> history = RulesStore.getHistory(this);
        historySummaryView.setText(getString(R.string.history_summary, history.size()));
        clearHistoryButton.setEnabled(!history.isEmpty());
        clearHistoryButton.setAlpha(history.isEmpty() ? 0.45f : 1f);

        if (history.isEmpty()) {
            historyContainer.addView(createEmptyState(), cardParams());
            return;
        }

        int count = Math.min(history.size(), 50);
        for (int i = 0; i < count; i++) {
            historyContainer.addView(createHistoryCard(history.get(i)), cardParams());
        }
    }

    private void renderRules() {
        renderContentTypes();
        rulesContainer.removeAllViews();
        List<RulesStore.KeywordRule> rules = getKeywordRules();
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

    private List<RulesStore.KeywordRule> getKeywordRules() {
        ArrayList<RulesStore.KeywordRule> rules = new ArrayList<>();
        for (RulesStore.KeywordRule rule : RulesStore.getRules(this)) {
            if (!RulesStore.hasSource(rule.source, RulesStore.SOURCE_CONTENT_TYPE)) {
                rules.add(rule);
            }
        }
        return rules;
    }

    private void renderContentTypes() {
        if (contentTypeContainer == null) {
            return;
        }
        contentTypeContainer.removeAllViews();

        String[] presets = {"直播", "图文", "文章"};
        LinearLayout presetRow = new LinearLayout(this);
        presetRow.setOrientation(LinearLayout.HORIZONTAL);
        presetRow.setGravity(Gravity.CENTER_VERTICAL);
        for (String type : presets) {
            CheckBox checkBox = createContentTypeCheckBox(type);
            checkBox.setChecked(isContentTypeEnabled(type));
            checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
                setContentTypeEnabled(type, isChecked);
                renderRules();
            });
            presetRow.addView(checkBox, weightWrap(1));
        }
        contentTypeContainer.addView(presetRow, matchWrap());

        List<RulesStore.KeywordRule> customTypes = getCustomContentTypes();
        if (customTypes.isEmpty()) {
            return;
        }

        View divider = new View(this);
        divider.setBackgroundColor(UiKit.BORDER);
        LinearLayout.LayoutParams dividerParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(1)
        );
        dividerParams.setMargins(0, dp(10), 0, dp(8));
        contentTypeContainer.addView(divider, dividerParams);

        TextView customTitle = UiKit.text(this, 11, UiKit.MUTED, true);
        customTitle.setText(R.string.custom_content_types_title);
        contentTypeContainer.addView(customTitle, matchWrap());

        for (RulesStore.KeywordRule rule : customTypes) {
            contentTypeContainer.addView(
                    createCustomContentTypeRow(rule),
                    contentTypeRowParams()
            );
        }
    }

    private CheckBox createContentTypeCheckBox(String type) {
        CheckBox checkBox = new CheckBox(this);
        checkBox.setText(type);
        checkBox.setTextSize(13);
        checkBox.setTextColor(UiKit.TEXT);
        checkBox.setButtonTintList(ColorStateList.valueOf(UiKit.ACCENT));
        checkBox.setGravity(Gravity.CENTER_VERTICAL);
        return checkBox;
    }

    private LinearLayout createCustomContentTypeRow(RulesStore.KeywordRule rule) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        CheckBox checkBox = createContentTypeCheckBox(rule.keyword);
        checkBox.setChecked(rule.enabled);
        checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            RulesStore.setRuleEnabled(this, rule.id, isChecked);
            renderRules();
        });
        row.addView(checkBox, weightWrap(1));

        TextView remove = UiKit.text(this, 12, UiKit.ACCENT, true);
        remove.setText(R.string.remove_content_type);
        remove.setGravity(Gravity.CENTER);
        remove.setPadding(dp(10), dp(6), 0, dp(6));
        remove.setOnClickListener(view -> confirmDeleteContentType(rule));
        row.addView(remove, wrapWrap());
        return row;
    }

    private List<RulesStore.KeywordRule> getCustomContentTypes() {
        ArrayList<RulesStore.KeywordRule> customTypes = new ArrayList<>();
        for (RulesStore.KeywordRule rule : RulesStore.getRules(this)) {
            if (!RulesStore.hasSource(rule.source, RulesStore.SOURCE_CONTENT_TYPE)
                    || isPresetContentType(rule.keyword)) {
                continue;
            }
            customTypes.add(rule);
        }
        return customTypes;
    }

    private boolean isPresetContentType(String type) {
        String normalized = normalizeRuleText(type);
        return normalized.equals(normalizeRuleText("直播"))
                || normalized.equals(normalizeRuleText("图文"))
                || normalized.equals(normalizeRuleText("文章"));
    }

    private boolean isContentTypeEnabled(String type) {
        String expected = normalizeRuleText(type);
        for (RulesStore.KeywordRule rule : RulesStore.getRules(this)) {
            if (RulesStore.hasSource(rule.source, RulesStore.SOURCE_CONTENT_TYPE)
                    && normalizeRuleText(rule.keyword).equals(expected)) {
                return rule.enabled;
            }
        }
        return false;
    }

    private void setContentTypeEnabled(String type, boolean enabled) {
        String expected = normalizeRuleText(type);
        for (RulesStore.KeywordRule rule : RulesStore.getRules(this)) {
            if (RulesStore.hasSource(rule.source, RulesStore.SOURCE_CONTENT_TYPE)
                    && normalizeRuleText(rule.keyword).equals(expected)) {
                RulesStore.setRuleEnabled(this, rule.id, enabled);
                return;
            }
        }
        if (enabled) {
            RulesStore.addOrUpdateRule(
                    this,
                    type,
                    getString(R.string.content_type_manual_reason),
                    RulesStore.SOURCE_CONTENT_TYPE,
                    RulesStore.MATCH_EXACT
            );
        }
    }

    private void showContentTypeDialog() {
        UiKit.showInputDialog(this, "+", R.string.content_type_title,
                R.string.content_type_hint, android.R.string.ok, type -> {
                    RulesStore.addOrUpdateRule(
                            this,
                            type,
                            getString(R.string.content_type_manual_reason),
                            RulesStore.SOURCE_CONTENT_TYPE,
                            RulesStore.MATCH_EXACT
                    );
                    renderRules();
                });
    }

    private void confirmDeleteContentType(RulesStore.KeywordRule rule) {
        UiKit.showConfirmDialog(this, "!", R.string.remove_content_type,
                getString(R.string.remove_content_type_message, rule.keyword),
                R.string.delete, true, () -> {
                    RulesStore.deleteRule(this, rule.id);
                    renderRules();
                });
    }

    private LinearLayout createRuleView(RulesStore.KeywordRule rule) {
        LinearLayout card = UiKit.card(this);

        TextView keywordView = UiKit.text(this, 16, UiKit.TEXT, true);
        keywordView.setText(rule.keyword);
        card.addView(keywordView, matchWrap());

        TextView detailView = UiKit.text(this, 12, UiKit.MUTED, false);
        detailView.setText(getString(
                R.string.rule_detail,
                sourceLabel(rule.source) + " · " + modeLabel(rule.matchMode),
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
        edit.setOnClickListener(view -> showRuleDialog(rule));
        LinearLayout.LayoutParams editParams = weightWrap(1);
        editParams.setMargins(dp(4), 0, dp(4), 0);
        actions.addView(edit, editParams);

        Button delete = UiKit.dangerButton(this, R.string.delete);
        delete.setOnClickListener(view -> confirmDeleteRule(rule));
        actions.addView(delete, weightWrap(1));

        card.addView(actions, matchWrap());
        return card;
    }

    private void showRuleDialog(RulesStore.KeywordRule existing) {
        UiKit.showKeywordDialog(this, existing, this::renderRules);
    }

    private void confirmDeleteRule(RulesStore.KeywordRule rule) {
        UiKit.showConfirmDialog(this, "!", R.string.delete_keyword,
                getString(R.string.delete_keyword_message, rule.keyword),
                R.string.delete, true, () -> {
                    RulesStore.deleteRule(this, rule.id);
                    renderRules();
                });
    }

    private LinearLayout createEmptyState() {
        LinearLayout card = UiKit.card(this);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(20), dp(34), dp(20), dp(34));

        TextView icon = UiKit.text(this, 22, UiKit.ACCENT, true);
        icon.setText("⌁");
        icon.setGravity(Gravity.CENTER);
        card.addView(icon, matchWrap());

        TextView title = UiKit.text(this, 16, UiKit.TEXT, true);
        title.setText(R.string.history_empty_title);
        title.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams titleParams = matchWrap();
        titleParams.setMargins(0, dp(8), 0, 0);
        card.addView(title, titleParams);

        TextView description = UiKit.text(this, 13, UiKit.MUTED, false);
        description.setText(R.string.history_empty_description);
        description.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams descriptionParams = matchWrap();
        descriptionParams.setMargins(0, dp(6), 0, 0);
        card.addView(description, descriptionParams);
        return card;
    }

    private LinearLayout createHistoryCard(RulesStore.SkipRecord record) {
        LinearLayout card = UiKit.card(this);

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView headline = UiKit.text(this, 16, UiKit.TEXT, true);
        headline.setText(getString(
                R.string.history_hit_keyword,
                safeDisplay(record.keyword)
        ));
        titleRow.addView(headline, weightWrap(1));

        TextView time = UiKit.text(this, 12, UiKit.MUTED, false);
        time.setText(formatTime(record.time));
        titleRow.addView(time, wrapWrap());
        card.addView(titleRow, matchWrap());

        TextView author = UiKit.text(this, 13, UiKit.TEXT, true);
        author.setText(safeDisplay(record.author));
        LinearLayout.LayoutParams authorParams = matchWrap();
        authorParams.setMargins(0, dp(10), 0, 0);
        card.addView(author, authorParams);

        TextView caption = UiKit.text(this, 13, UiKit.MUTED, false);
        caption.setText(safeDisplay(record.title));
        caption.setLineSpacing(0, 1.18f);
        LinearLayout.LayoutParams captionParams = matchWrap();
        captionParams.setMargins(0, dp(5), 0, 0);
        card.addView(caption, captionParams);
        return card;
    }

    private void confirmClearHistory() {
        if (RulesStore.getHistory(this).isEmpty()) {
            return;
        }
        UiKit.showConfirmDialog(this, "!", R.string.clear_history,
                getString(R.string.clear_history_message),
                R.string.clear, true, () -> {
                    RulesStore.clearHistory(this);
                    renderHistory();
                });
    }

    private void handleAccessibilityButtonClick() {
        int state = Diagnostics.serviceStatus(this);
        if (state != Diagnostics.SERVICE_LIVE
                && AccessibilityRestorer.hasPermission(this)
                && AccessibilityRestorer.tryRestore(this, state == Diagnostics.SERVICE_STALE)) {
            Toast.makeText(this, "已自动开启辅助功能", Toast.LENGTH_SHORT).show();
            statusHandler.postDelayed(this::updateStatus, 450L);
            return;
        }
        openAccessibilityServiceSettings();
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
        StringBuilder label = new StringBuilder();
        if (RulesStore.hasSource(source, RulesStore.SOURCE_AUTHOR)) {
            label.append(getString(R.string.scope_author));
        }
        if (RulesStore.hasSource(source, RulesStore.SOURCE_TEXT)) {
            if (label.length() > 0) {
                label.append("、");
            }
            label.append(getString(R.string.scope_content));
        }
        if (RulesStore.hasSource(source, RulesStore.SOURCE_MUSIC)) {
            if (label.length() > 0) {
                label.append("、");
            }
            label.append(getString(R.string.scope_music));
        }
        if (RulesStore.hasSource(source, RulesStore.SOURCE_CONTENT_TYPE)) {
            if (label.length() > 0) {
                label.append("、");
            }
            label.append(getString(R.string.scope_content_type));
        }
        return label.length() == 0 ? getString(R.string.scope_content) : label.toString();
    }

    private String normalizeRuleText(String value) {
        return value == null
                ? ""
                : value.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
    }

    private String modeLabel(String matchMode) {
        return RulesStore.MATCH_EXACT.equals(matchMode)
                ? getString(R.string.mode_exact)
                : getString(R.string.mode_contains);
    }

    private String buildReasonText(String reason) {
        return TextUtils.isEmpty(reason) ? getString(R.string.reason_unknown) : reason;
    }

    private String installedVersionLabel() {
        try {
            String versionName = getPackageManager()
                    .getPackageInfo(getPackageName(), 0)
                    .versionName;
            return TextUtils.isEmpty(versionName) ? "v" : "v" + versionName;
        } catch (Exception ignored) {
            return "v";
        }
    }

    private String safeDisplay(String value) {
        return TextUtils.isEmpty(value) ? getString(R.string.value_unknown) : value;
    }

    private String formatTime(long time) {
        if (time <= 0) {
            return getString(R.string.value_unknown);
        }
        return new SimpleDateFormat("MM-dd HH:mm", Locale.CHINA)
                .format(new Date(time));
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

    private LinearLayout.LayoutParams contentTypeRowParams() {
        LinearLayout.LayoutParams params = matchWrap();
        params.setMargins(0, dp(2), 0, 0);
        return params;
    }

    private int dp(int value) {
        return UiKit.dp(this, value);
    }
}
