package com.yuhaojun.douyinadskipper;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.annotation.SuppressLint;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DouyinAdSkipAccessibilityService extends AccessibilityService {
    private static final String LOG_TAG = "DouyinKeywordSkip";
    private static final String TEST_BANNER_ACTION = "com.yuhaojun.douyinadskipper.TEST_BANNER";
    private static final String MONITOR_CHANNEL_ID = "douyin_keyword_monitor";
    private static final int MONITOR_NOTIFICATION_ID = 1024;
    private static final int LEGACY_SKIP_NOTIFICATION_ID = 2048;
    private static final String[] LEGACY_SKIP_CHANNEL_IDS = {
            "douyin_skip_events",
            "douyin_skip_events_v2",
            "douyin_skip_events_v3"
    };
    private static final int MAX_NODES_TO_SCAN = 1800;
    private static final int MAX_CLICK_NODES = 80;
    private static final long ANALYSIS_DELAY_MS = 100L;
    private static final long PERIODIC_SCAN_MS = 500L;
    private static final long HEARTBEAT_INTERVAL_MS = 3_000L;
    private static final long AUTO_ACTION_COOLDOWN_MS = 450L;
    private static final long AUTO_ACTION_SETTLE_MS = 300L;
    private static final long LONG_PRESS_DURATION_MS = 800L;
    private static final long MENU_SETTLE_MS = 240L;
    private static final int NOT_INTERESTED_RETRY_LIMIT = 2;
    private static final long NOT_INTERESTED_RETRY_DELAY_MS = 130L;
    private static final long REASON_SHEET_CHECK_DELAY_MS = 450L;
    private static final long NOT_INTERESTED_SETTLE_MS = 1_800L;
    private static final long PENDING_FEEDBACK_TIMEOUT_MS = 45_000L;
    private static final long REASON_SHEET_TIMEOUT_MS = 30_000L;

    private static final String DOUYIN_CAPTION_VIEW_ID = "com.ss.android.ugc.aweme:id/desc";
    private static final String DOUYIN_AUTHOR_VIEW_ID = "com.ss.android.ugc.aweme:id/title";
    private static final String DOUYIN_MEDIA_TYPE_VIEW_ID = "com.ss.android.ugc.aweme:id/0ef";
    private static final String[] REASON_ANCHOR_TEXTS = {
            "为什么不喜欢该内容？",
            "为什么不喜欢该内容",
            "反馈内容问题"
    };
    private static final String[] FEEDBACK_MENU_ANCHOR_TEXTS = {
            "不感兴趣",
            "举报",
            "清屏播放",
            "添加至稍后再看",
            "看播助手",
            "弹幕设置",
            "推荐直播"
    };

    private static final Set<String> DOUYIN_PACKAGES = new HashSet<>(Arrays.asList(
            "com.ss.android.ugc.aweme",
            "com.ss.android.ugc.aweme.lite"
    ));

    private static final Set<String> UI_LABELS = new HashSet<>(Arrays.asList(
            "直播", "精选", "团购", "商城", "关注", "推荐", "搜索",
            "首页", "朋友", "消息", "我", "全屏观看", "拍同款",
            "点击进入直播间", "点击进入直播间按钮", "进入直播间",
            "添加至稍后再看", "清屏播放", "电脑/Pad打开", "倍速",
            "看播助手", "投屏", "弹幕设置", "转发到日常", "推荐直播",
            "为什么不喜欢该内容？", "我不想看", "反馈内容问题",
            "作者", "音乐", "题材", "内容类型", "举报", "不感兴趣", "取消", "关闭"
    ));

    private static final Set<String> KNOWN_ISSUE_REASONS = new HashSet<>(Arrays.asList(
            "观点偏激", "制造对立", "负能量", "不良价值观",
            "不实信息", "低俗内容", "引人不适", "内容质量差",
            "画面不适", "疑似广告", "重复内容", "不喜欢此类内容",
            "内容太相似", "减少此类内容", "不想看此内容"
    ));

    private static final Set<String> FEEDBACK_MENU_LABELS = new HashSet<>(Arrays.asList(
            "不感兴趣", "举报", "清屏播放", "添加至稍后再看",
            "看播助手", "投屏", "弹幕设置", "推荐直播"
    ));
    // 评论面板会盖在视频之上，此时 desc/title 等播放页节点仍在树里，
    // 必须靠这些锚点把“正在看评论”排除掉，否则会在评论页误触发上滑。
    private static final String[] COMMENT_SHEET_ANCHOR_TEXTS = {
            "全部评论", "说点什么", "留下你的精彩评论吧", "发表评论", "写评论"
    };
    private static final Set<String> COMMENT_SHEET_LABELS = new HashSet<>(Arrays.asList(
            "全部评论", "说点什么", "留下你的精彩评论吧", "发表评论", "写评论"
    ));

    private static final Pattern HASHTAG_PATTERN = Pattern.compile("#([^#\\s，。！？,.!?|｜]+)");

    private final Handler handler = new Handler(Looper.getMainLooper());
    private SkipBanner skipBanner;
    private final BroadcastReceiver testBannerReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            Log.i(LOG_TAG, "test banner broadcast received");
            Diagnostics.action(DouyinAdSkipAccessibilityService.this, "收到横幅测试广播");
            showSkipBanner("测试关键词", "预览作者", "这条是跳过横幅的样式预览");
        }
    };
    private final Runnable analysisRunnable = this::analyzeCurrentWindow;
    private final Runnable periodicScanRunnable = new Runnable() {
        @Override
        public void run() {
            scheduleAnalysis();
            long now = SystemClock.uptimeMillis();
            if (now - lastHeartbeatTime >= HEARTBEAT_INTERVAL_MS) {
                Diagnostics.heartbeat(DouyinAdSkipAccessibilityService.this);
                lastHeartbeatTime = now;
            }
            handler.postDelayed(this, PERIODIC_SCAN_MS);
        }
    };

    private boolean analysisScheduled;
    private boolean autoActionInProgress;
    private long lastAutoActionTime;
    private long lastHeartbeatTime;
    private static long pendingFeedbackTime;
    private static long reasonSheetSeenAt;

    private static FeedSnapshot lastFeedSnapshot;
    private static FeedSnapshot pendingFeedback;
    private static boolean lastPlaybackPageKnown;
    private static String reasonSheetAuthor = "";
    private static String reasonSheetMusic = "";
    private String lastAutoSkippedFingerprint = "";
    private static final LinkedHashSet<String> pendingReasonChoices = new LinkedHashSet<>();

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        try {
            if (event == null || event.getPackageName() == null) {
                return;
            }
            if (!isTargetPackage(event.getPackageName())) {
                return;
            }

            Diagnostics.event(this, event.getPackageName());
            Diagnostics.targetEvent(this, event.getPackageName());

            if (event.getEventType() == AccessibilityEvent.TYPE_VIEW_CLICKED) {
                String clickedLabels = collectClickLabels(event);
                Diagnostics.click(this, clickedLabels);
                handleReasonClick(clickedLabels);
            }
            scheduleAnalysis();
        } catch (Throwable throwable) {
            Diagnostics.error(this, throwable);
        }
    }

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        Log.i(LOG_TAG, "service connected");
        Diagnostics.serviceState(this, "已连接");
        Diagnostics.heartbeat(this);
        Diagnostics.markEverEnabled(this);
        lastHeartbeatTime = SystemClock.uptimeMillis();
        Diagnostics.action(this, "后台关键词自动跳过已启动，无悬浮按钮");
        clearLegacyMonitoringNotification();
        ServiceGuardNotifier.clear(this);
        ServiceWatchdog.schedule(this);
        skipBanner = new SkipBanner(this);
        registerTestBannerReceiver();
        scheduleAnalysis();
        handler.removeCallbacks(periodicScanRunnable);
        handler.postDelayed(periodicScanRunnable, PERIODIC_SCAN_MS);
    }

    @Override
    public boolean onUnbind(Intent intent) {
        handler.removeCallbacks(periodicScanRunnable);
        Diagnostics.serviceStopped(this);
        notifyServiceDown();
        return super.onUnbind(intent);
    }

    @Override
    public void onInterrupt() {
        Diagnostics.serviceState(this, "被系统中断");
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(periodicScanRunnable);
        handler.removeCallbacks(analysisRunnable);
        if (skipBanner != null) {
            skipBanner.hide();
            skipBanner = null;
        }
        unregisterTestBannerReceiver();
        stopForeground(STOP_FOREGROUND_REMOVE);
        Diagnostics.serviceStopped(this);
        notifyServiceDown();
        super.onDestroy();
    }

    /**
     * 服务主动结束时立刻提醒，不用等 15 分钟一次的巡检。
     * 进程被系统直接杀掉时走不到这里，由 {@link ServiceWatchdog} 兜底。
     */
    private void notifyServiceDown() {
        try {
            ServiceGuardNotifier.notifyDown(
                    this,
                    Diagnostics.isServiceSwitchOn(this)
                            ? ServiceGuardNotifier.REASON_STOPPED
                            : ServiceGuardNotifier.REASON_DISABLED
            );
        } catch (RuntimeException exception) {
            Diagnostics.error(this, exception);
        }
    }

    private void showSkipBanner(String keyword, String author, String caption) {
        if (skipBanner == null) {
            return;
        }
        try {
            skipBanner.show(keyword, author, caption);
        } catch (Throwable throwable) {
            // 横幅失败不能影响跳过流程，但要把原因记下来
            Diagnostics.error(this, throwable);
            Log.e(LOG_TAG, "show skip banner failed", throwable);
        }
    }

    /**
     * 调试包专用：用 adb 发广播就能预览横幅样式，正式包不注册。
     */
    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private void registerTestBannerReceiver() {
        if ((getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) == 0) {
            return;
        }
        IntentFilter filter = new IntentFilter(TEST_BANNER_ACTION);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(testBannerReceiver, filter, Context.RECEIVER_EXPORTED);
            } else {
                registerReceiver(testBannerReceiver, filter);
            }
        } catch (RuntimeException exception) {
            Diagnostics.error(this, exception);
        }
    }

    private void unregisterTestBannerReceiver() {
        try {
            unregisterReceiver(testBannerReceiver);
        } catch (RuntimeException ignored) {
            // 未注册
        }
    }

    /**
     * 旧版本靠前台服务通知保活，新版本不再常驻通知。
     * 服务启动时顺手清掉老版本遗留的那条通知和空渠道。
     */
    private void clearLegacyMonitoringNotification() {
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager == null) {
            return;
        }
        manager.cancel(MONITOR_NOTIFICATION_ID);
        // 跳过提示已改为自绘横幅，清掉旧版本遗留的通知与渠道
        manager.cancel(LEGACY_SKIP_NOTIFICATION_ID);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.deleteNotificationChannel(MONITOR_CHANNEL_ID);
            for (String channelId : LEGACY_SKIP_CHANNEL_IDS) {
                manager.deleteNotificationChannel(channelId);
            }
        }
    }

    private void scheduleAnalysis() {
        handler.removeCallbacks(analysisRunnable);
        analysisScheduled = true;
        handler.postDelayed(analysisRunnable, ANALYSIS_DELAY_MS);
    }

    private void analyzeCurrentWindow() {
        analysisScheduled = false;
        try {
            ScanResult current = scanCurrentTargetWindows();
            if (current == null) {
                return;
            }

            if (current.isReasonSheet()) {
                boolean wasReasonSheetActive = isReasonInteractionActive();
                reasonSheetSeenAt = SystemClock.uptimeMillis();
                if (!wasReasonSheetActive) {
                    pendingReasonChoices.clear();
                }
                reasonSheetAuthor = findFollowingLabel(new ArrayList<>(current.labels), "作者");
                reasonSheetMusic = findFollowingLabel(new ArrayList<>(current.labels), "音乐");
                Diagnostics.scan(this, "检测到原因页，等待选择具体原因");
                return;
            }

            if (current.isFeedbackMenu()) {
                if (pendingFeedback == null || isPendingExpired()) {
                    if (lastFeedSnapshot != null && lastFeedSnapshot.isValid()) {
                        pendingFeedback = lastFeedSnapshot.copy();
                        pendingFeedbackTime = SystemClock.uptimeMillis();
                        Diagnostics.scan(this, "检测到不感兴趣菜单，已暂存当前视频");
                    }
                }
                return;
            }

            // 只把“当前活跃窗口确实是视频播放页”当作可跳过的场景。
            // 评论面板、搜索页、个人主页等即使残留了文案节点，也不能触发上滑。
            if (!current.isPlaybackPage()) {
                if (lastPlaybackPageKnown) {
                    Diagnostics.scan(this, "已离开视频播放页，自动跳过暂停");
                    lastPlaybackPageKnown = false;
                }
                return;
            }
            if (!lastPlaybackPageKnown) {
                Diagnostics.scan(this, "已进入视频播放页，自动跳过可用");
                lastPlaybackPageKnown = true;
            }

            if (!current.snapshot.isValid()) {
                return;
            }

            lastFeedSnapshot = current.snapshot.copy();
            if (pendingFeedback != null && isPendingExpired()) {
                clearPendingFeedback();
            }
            if (reasonSheetSeenAt > 0) {
                if (!pendingReasonChoices.isEmpty()) {
                    // Douyin does not always emit a click event for the submit button.
                    // Once the reason sheet disappears, the selected choices are final.
                    commitReasonChoices();
                } else {
                    clearPendingFeedback();
                }
            }
            maybeAutoSkip(current.snapshot);
        } catch (Throwable throwable) {
            Diagnostics.error(this, throwable);
        }
    }

    private void maybeAutoSkip(FeedSnapshot snapshot) {
        if (!snapshot.fingerprint.isEmpty()
                && !snapshot.fingerprint.equals(lastAutoSkippedFingerprint)) {
            lastAutoSkippedFingerprint = "";
        }
        if (!RulesStore.isAutoSkipEnabled(this)
                || autoActionInProgress
                || snapshot == null
                || !snapshot.isValid()
                || snapshot.fingerprint.equals(lastAutoSkippedFingerprint)) {
            return;
        }

        long now = SystemClock.uptimeMillis();
        if (now - lastAutoActionTime < AUTO_ACTION_COOLDOWN_MS) {
            return;
        }

        RulesStore.KeywordRule match = findBestMatch(snapshot);
        if (match == null) {
            Diagnostics.scan(this, snapshot.summary() + "，未命中关键词");
            return;
        }

        boolean notInterested = SettingsStore.SKIP_METHOD_NOT_INTERESTED.equals(
                SettingsStore.getSkipMethod(this)
        );
        final FeedSnapshot matchedSnapshot = snapshot.copy();
        boolean sent = notInterested
                ? dispatchNotInterested(match, matchedSnapshot)
                : dispatchSwipeUp();
        lastAutoActionTime = now;
        lastAutoSkippedFingerprint = snapshot.fingerprint;
        String methodLabel = notInterested ? "点击不感兴趣" : "上滑";
        String action = sent
                ? "自动跳过：命中“" + match.keyword + "”（" + methodLabel + "）"
                : "命中“" + match.keyword + "”，但" + methodLabel + "发送失败";
        Diagnostics.action(this, action);
        if (sent) {
            if (!notInterested) {
                RulesStore.addHistory(
                        this,
                        match.keyword,
                        match.reason,
                        snapshot.author,
                        snapshot.caption
                );
                showSkipBanner(match.keyword, snapshot.author, snapshot.caption);
            }
            autoActionInProgress = true;
            long settle = notInterested ? NOT_INTERESTED_SETTLE_MS : AUTO_ACTION_SETTLE_MS;
            handler.postDelayed(() -> autoActionInProgress = false, settle);
        }
    }

    private RulesStore.KeywordRule findBestMatch(FeedSnapshot snapshot) {
        RulesStore.KeywordRule best = null;
        int bestLength = -1;
        for (RulesStore.KeywordRule rule : RulesStore.getRules(this)) {
            if (!rule.enabled || rule.keyword == null || rule.keyword.trim().isEmpty()) {
                continue;
            }
            String keyword = normalize(rule.keyword);
            boolean exact = RulesStore.MATCH_EXACT.equals(rule.matchMode);
            // 多选范围：任一命中即算命中
            boolean matched = false;
            if (RulesStore.hasSource(rule.source, RulesStore.SOURCE_AUTHOR)) {
                matched |= matchesValue(normalize(snapshot.author), keyword, exact);
            }
            if (!matched && RulesStore.hasSource(rule.source, RulesStore.SOURCE_MUSIC)) {
                matched |= matchesValue(normalize(snapshot.music), keyword, exact);
            }
            if (!matched && RulesStore.hasSource(rule.source, RulesStore.SOURCE_CONTENT_TYPE)) {
                // 题材是枚举值，始终按完全匹配，匹配方式对它无意义
                matched |= normalize(snapshot.mediaType).equals(keyword);
            }
            if (!matched && RulesStore.hasSource(rule.source, RulesStore.SOURCE_TEXT)) {
                matched = matchesValue(normalize(snapshot.caption), keyword, exact)
                        || matchesTag(snapshot.tags, keyword, exact);
            }
            if (matched && keyword.length() > bestLength) {
                best = rule;
                bestLength = keyword.length();
            }
        }
        return best;
    }

    private boolean matchesValue(String target, String keyword, boolean exact) {
        return exact ? target.equals(keyword) : target.contains(keyword);
    }

    /** tags 是空格分隔的多个 #话题；完全匹配时逐个话题比对，避免整串不等就漏判。 */
    private boolean matchesTag(String tags, String keyword, boolean exact) {
        if (tags == null || tags.isEmpty()) {
            return false;
        }
        if (!exact) {
            return normalize(tags).contains(keyword);
        }
        for (String tag : tags.split("\\s+")) {
            if (!tag.isEmpty() && normalize(tag).equals(keyword)) {
                return true;
            }
        }
        return false;
    }

    private void handleReasonClick(String clickedLabels) {
        if (!isReasonInteractionActive() || pendingFeedback == null) {
            return;
        }

        List<String> labels = splitLabels(clickedLabels);
        if (labels.isEmpty()) {
            return;
        }
        String normalized = normalize(clickedLabels);
        if (normalized.contains("取消") || normalized.contains("关闭")) {
            clearPendingFeedback();
            Diagnostics.action(this, "原因选择已取消");
            return;
        }

        if (normalized.contains("提交")) {
            commitReasonChoices();
            return;
        }

        if (containsLabel(labels, "作者")) {
            String author = firstNonEmpty(pendingFeedback.author, reasonSheetAuthor);
            toggleReasonChoice("AUTHOR\u0001" + safe(author));
            return;
        }

        if (containsLabel(labels, "音乐")) {
            String music = firstNonEmpty(pendingFeedback.music, reasonSheetMusic);
            toggleReasonChoice("MUSIC\u0001" + safe(music));
            return;
        }

        if (containsLabel(labels, "话题")) {
            String topic = findFollowingLabel(labels, "话题");
            if (!topic.isEmpty()) {
                toggleReasonChoice("TOPIC\u0001" + topic);
            }
            return;
        }

        if (containsLabel(labels, "题材")
                || containsLabel(labels, "内容类型")) {
            String contentType = findFollowingContentType(labels);
            if (!contentType.isEmpty()) {
                toggleReasonChoice("CONTENT_TYPE\u0001" + contentType);
            }
            return;
        }

        String issueReason = findIssueReason(labels);
        if (!issueReason.isEmpty()) {
            toggleReasonChoice("ISSUE\u0001" + issueReason);
        }
    }

    private void toggleReasonChoice(String encodedChoice) {
        String[] parts = encodedChoice.split("\u0001", 2);
        if (parts.length != 2 || parts[1].trim().isEmpty()) {
            return;
        }
        if (!pendingReasonChoices.remove(encodedChoice)) {
            pendingReasonChoices.add(encodedChoice);
        }
        Diagnostics.action(this, "已选择原因：" + parts[1]
                + "，点击“提交”后保存");
    }

    private void commitReasonChoices() {
        if (pendingReasonChoices.isEmpty()) {
            Diagnostics.action(this, "点击了提交，但没有截获到已选原因");
            clearPendingFeedback();
            return;
        }

        int learned = 0;
        ArrayList<String> learnedDescriptions = new ArrayList<>();
        for (String encodedChoice : pendingReasonChoices) {
            String[] parts = encodedChoice.split("\u0001", 2);
            if (parts.length != 2) {
                continue;
            }
            String type = parts[0];
            String value = parts[1].trim();
            String keyword = "";
            String reason = "";
            String source = RulesStore.SOURCE_TEXT;
            String label = value;

            if ("AUTHOR".equals(type)) {
                keyword = firstNonEmpty(value, pendingFeedback == null ? "" : pendingFeedback.author);
                reason = "手动反馈：选择“作者”不感兴趣";
                source = RulesStore.SOURCE_AUTHOR;
            } else if ("MUSIC".equals(type)) {
                keyword = firstNonEmpty(value, pendingFeedback == null ? "" : pendingFeedback.music);
                reason = "手动反馈：选择“音乐”不感兴趣";
                source = RulesStore.SOURCE_MUSIC;
            } else if ("TOPIC".equals(type)) {
                keyword = value;
                reason = "手动反馈：选择“话题”不感兴趣";
            } else if ("CONTENT_TYPE".equals(type)) {
                keyword = value;
                reason = "手动反馈：选择“题材”不感兴趣";
                source = RulesStore.SOURCE_CONTENT_TYPE;
            } else if ("ISSUE".equals(type)) {
                keyword = deriveIssueKeyword(pendingFeedback);
                reason = "手动反馈：" + value;
                label = value;
            }

            if (!keyword.isEmpty()) {
                RulesStore.addOrUpdateRule(this, keyword, reason, source, RulesStore.MATCH_CONTAINS);
                learned++;
                learnedDescriptions.add(keyword + "（" + label + "）");
            }
        }
        Diagnostics.action(this, learned == 0
                ? "提交时没有可保存的关键词"
                : "已学习 " + learned + " 个关键词：" + String.join("、", learnedDescriptions));
        clearPendingFeedback();
    }

    private String deriveIssueKeyword(FeedSnapshot snapshot) {
        if (snapshot == null) {
            return "";
        }
        Matcher matcher = HASHTAG_PATTERN.matcher(snapshot.caption);
        if (matcher.find()) {
            return "#" + matcher.group(1).trim();
        }

        String caption = snapshot.caption == null ? "" : snapshot.caption.trim();
        caption = caption.replaceAll("[>＞]+$", "").trim();
        String[] parts = caption.split("[，。！？,.!?|｜\\n]");
        String best = "";
        for (String part : parts) {
            String candidate = part.trim();
            if (candidate.length() > best.length()) {
                best = candidate;
            }
        }
        if (best.length() > 35) {
            best = best.substring(0, 35).trim();
        }
        if (!best.isEmpty()) {
            return best;
        }
        return snapshot.author;
    }

    private ScanResult scanRoot(AccessibilityNodeInfo root) {
        ScanResult result = new ScanResult();
        if (root == null) {
            return result;
        }

        DisplayMetrics metrics = getResources().getDisplayMetrics();
        NodeCollector collector = new NodeCollector(result, metrics, MAX_NODES_TO_SCAN);
        collector.visitKnownNode(root, DOUYIN_CAPTION_VIEW_ID);
        collector.visitKnownNode(root, DOUYIN_AUTHOR_VIEW_ID);
        collector.visitKnownNode(root, DOUYIN_MEDIA_TYPE_VIEW_ID);
        collector.visitKnownText(root, "音乐，");
        for (String text : REASON_ANCHOR_TEXTS) {
            collector.visitKnownText(root, text);
        }
        for (String text : FEEDBACK_MENU_ANCHOR_TEXTS) {
            collector.visitKnownText(root, text);
        }
        for (String text : COMMENT_SHEET_ANCHOR_TEXTS) {
            collector.visitKnownText(root, text);
        }
        collector.visitKnownText(root, "评论");
        if (!result.isReasonSheet()
                && !result.isFeedbackMenu()
                && result.caption.isEmpty()
                && result.music.isEmpty()) {
            collector.visit(root, 0);
        }
        collector.finish(metrics);
        result.finish(metrics);
        return result;
    }

    private ScanResult scanCurrentTargetWindows() {
        // 只分析当前活跃窗口。后台/残留的抖音窗口不能再被用来判断视频状态，
        // 否则用户已经切到评论、搜索或别的 App 时仍可能触发上滑。
        ScanResult bestFeed = null;
        boolean sawActiveTargetWindow = false;
        List<android.view.accessibility.AccessibilityWindowInfo> windows = getWindows();
        if (windows != null) {
            for (android.view.accessibility.AccessibilityWindowInfo window : windows) {
                if (!window.isActive()) {
                    continue;
                }
                AccessibilityNodeInfo root = window.getRoot();
                if (root == null || !isTargetPackage(root.getPackageName())) {
                    continue;
                }
                sawActiveTargetWindow = true;
                ScanResult candidate = scanRoot(root);
                if (candidate.isReasonSheet() || candidate.isFeedbackMenu()) {
                    return candidate;
                }
                if (candidate.isPlaybackPage()
                        && candidate.snapshot.isValid()
                        && (bestFeed == null
                        || candidate.relevanceScore > bestFeed.relevanceScore)) {
                    bestFeed = candidate;
                }
            }
        }
        if (bestFeed != null) {
            return bestFeed;
        }
        if (sawActiveTargetWindow) {
            // 抖音在当前界面，但找不到“活跃的播放页”——大概率是评论/搜索/主页。
            return null;
        }

        // 某些机型 getWindows() 拿不到活跃窗口，退回当前活跃窗口，但仍要求播放页判定。
        AccessibilityNodeInfo activeRoot = getRootInActiveWindow();
        if (activeRoot != null && isTargetPackage(activeRoot.getPackageName())) {
            ScanResult candidate = scanRoot(activeRoot);
            if (candidate.isReasonSheet() || candidate.isFeedbackMenu()) {
                return candidate;
            }
            if (candidate.isPlaybackPage() && candidate.snapshot.isValid()) {
                return candidate;
            }
        }
        return null;
    }

    private String collectNodeLabels(AccessibilityNodeInfo node, int limit) {
        LinkedHashSet<String> labels = new LinkedHashSet<>();
        collectNodeLabels(node, labels, limit, 0);
        return String.join(" | ", labels);
    }

    private String collectClickLabels(AccessibilityEvent event) {
        LinkedHashSet<String> labels = new LinkedHashSet<>();
        for (CharSequence text : event.getText()) {
            if (text != null && !text.toString().trim().isEmpty()) {
                labels.add(text.toString().trim());
            }
        }
        CharSequence description = event.getContentDescription();
        if (description != null && !description.toString().trim().isEmpty()) {
            labels.add(description.toString().trim());
        }
        if (labels.isEmpty()) {
            return collectNodeLabels(event.getSource(), MAX_CLICK_NODES);
        }
        return String.join(" | ", labels);
    }

    private void collectNodeLabels(
            AccessibilityNodeInfo node,
            Set<String> labels,
            int limit,
            int depth
    ) {
        if (node == null || labels.size() >= limit || depth > 12) {
            return;
        }
        addNodeLabels(node, labels);
        int childCount = node.getChildCount();
        for (int i = 0; i < childCount && labels.size() < limit; i++) {
            collectNodeLabels(node.getChild(i), labels, limit, depth + 1);
        }
    }

    private void addNodeLabels(AccessibilityNodeInfo node, Set<String> labels) {
        CharSequence text = node.getText();
        if (text != null && text.length() > 0) {
            labels.add(text.toString().trim());
        }
        CharSequence description = node.getContentDescription();
        if (description != null && description.length() > 0) {
            labels.add(description.toString().trim());
        }
    }

    private List<String> splitLabels(String raw) {
        ArrayList<String> labels = new ArrayList<>();
        if (raw == null || raw.trim().isEmpty()) {
            return labels;
        }
        for (String value : raw.split("\\s*\\|\\s*")) {
            String trimmed = value.trim();
            if (!trimmed.isEmpty()) {
                labels.add(trimmed);
            }
        }
        return labels;
    }

    private boolean containsLabel(List<String> labels, String expected) {
        for (String label : labels) {
            if (normalize(label).equals(normalize(expected))) {
                return true;
            }
        }
        return false;
    }

    private String findIssueReason(List<String> labels) {
        for (String label : labels) {
            String compact = normalize(label);
            for (String reason : KNOWN_ISSUE_REASONS) {
                if (compact.equals(normalize(reason))) {
                    return reason;
                }
            }
        }
        for (String label : labels) {
            String compact = normalize(label);
            if (compact.length() >= 2
                    && compact.length() <= 12
                    && !UI_LABELS.contains(compact)
                    && !compact.startsWith("@")
                    && !compact.matches("[0-9]+")) {
                return label.trim();
            }
        }
        return "";
    }

    private String findFollowingLabel(List<String> labels, String anchor) {
        String normalizedAnchor = normalize(anchor);
        for (int i = 0; i < labels.size(); i++) {
            if (!normalize(labels.get(i)).equals(normalizedAnchor)) {
                continue;
            }
            for (int j = i + 1; j < labels.size(); j++) {
                String candidate = labels.get(j).trim();
                if (!candidate.isEmpty() && !UI_LABELS.contains(normalize(candidate))) {
                    return candidate;
                }
            }
        }
        return "";
    }

    private String findFollowingContentType(List<String> labels) {
        for (int i = 0; i < labels.size(); i++) {
            String normalizedLabel = normalize(labels.get(i));
            if (!normalizedLabel.equals("题材")
                    && !normalizedLabel.equals("内容类型")) {
                continue;
            }
            for (int j = i + 1; j < labels.size(); j++) {
                String candidate = labels.get(j).trim();
                String compact = normalize(candidate);
                if (!compact.isEmpty()
                        && !compact.equals("我不想看")
                        && !compact.equals("反馈内容问题")
                        && !compact.equals("取消")) {
                    return candidate;
                }
            }
        }
        return "";
    }

    private boolean isReasonInteractionActive() {
        return reasonSheetSeenAt > 0
                && SystemClock.uptimeMillis() - reasonSheetSeenAt < REASON_SHEET_TIMEOUT_MS;
    }

    private boolean isPendingExpired() {
        return pendingFeedbackTime > 0
                && SystemClock.uptimeMillis() - pendingFeedbackTime > PENDING_FEEDBACK_TIMEOUT_MS;
    }

    private void clearPendingFeedback() {
        pendingFeedback = null;
        pendingFeedbackTime = 0;
        reasonSheetSeenAt = 0;
        reasonSheetAuthor = "";
        reasonSheetMusic = "";
        pendingReasonChoices.clear();
    }

    private boolean dispatchSwipeUp() {
        DisplayMetrics metrics = getResources().getDisplayMetrics();
        float x = metrics.widthPixels * 0.5f;
        Path path = new Path();
        path.moveTo(x, metrics.heightPixels * 0.82f);
        path.lineTo(x, metrics.heightPixels * 0.18f);
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path, 0L, 120L))
                .build();
        return dispatchGesture(gesture, null, null);
    }

    private boolean dispatchNotInterested(
            RulesStore.KeywordRule rule,
            FeedSnapshot snapshot
    ) {
        if (!dispatchLongPress()) {
            return false;
        }
        handler.postDelayed(
                () -> clickNotInterestedWithRetry(rule, snapshot, 0),
                LONG_PRESS_DURATION_MS + MENU_SETTLE_MS
        );
        return true;
    }

    private void clickNotInterestedWithRetry(
            RulesStore.KeywordRule rule,
            FeedSnapshot snapshot,
            int attempt
    ) {
        try {
            if (!clickNotInterested()) {
                if (attempt < NOT_INTERESTED_RETRY_LIMIT) {
                    handler.postDelayed(
                            () -> clickNotInterestedWithRetry(rule, snapshot, attempt + 1),
                            NOT_INTERESTED_RETRY_DELAY_MS
                    );
                } else {
                    Diagnostics.action(
                            DouyinAdSkipAccessibilityService.this,
                            "长按后没找到“不感兴趣”选项，本次未反馈"
                    );
                }
                return;
            }
            RulesStore.addHistory(
                    DouyinAdSkipAccessibilityService.this,
                    rule.keyword,
                    rule.reason,
                    snapshot.author,
                    snapshot.caption
            );
            showSkipBanner(rule.keyword, snapshot.author, snapshot.caption);
            closeReasonSheetIfShown();
        } catch (Throwable throwable) {
            Diagnostics.error(DouyinAdSkipAccessibilityService.this, throwable);
        }
    }

    private boolean dispatchLongPress() {
        DisplayMetrics metrics = getResources().getDisplayMetrics();
        float x = metrics.widthPixels * 0.5f;
        float y = metrics.heightPixels * 0.5f;
        Path path = new Path();
        path.moveTo(x, y);
        path.lineTo(x, y);
        GestureDescription gesture = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(
                        path, 0L, LONG_PRESS_DURATION_MS
                ))
                .build();
        return dispatchGesture(gesture, null, null);
    }

    private boolean clickNotInterested() {
        List<android.view.accessibility.AccessibilityWindowInfo> windows = getWindows();
        if (windows != null) {
            for (android.view.accessibility.AccessibilityWindowInfo window : windows) {
                AccessibilityNodeInfo root = window.getRoot();
                if (root == null || !isTargetPackage(root.getPackageName())) {
                    continue;
                }
                if (clickNotInterestedInTree(root, 0)) {
                    return true;
                }
            }
        }
        AccessibilityNodeInfo activeRoot = getRootInActiveWindow();
        if (activeRoot != null && isTargetPackage(activeRoot.getPackageName())) {
            return clickNotInterestedInTree(activeRoot, 0);
        }
        return false;
    }

    private boolean clickNotInterestedInTree(AccessibilityNodeInfo node, int depth) {
        if (node == null || depth > 40) {
            return false;
        }
        if (matchesNotInterested(node.getText())
                || matchesNotInterested(node.getContentDescription())) {
            AccessibilityNodeInfo target = node;
            for (int level = 0; level < 5 && target != null; level++) {
                if (target.isClickable()
                        && target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                    Diagnostics.action(this, "已点击“不感兴趣”");
                    return true;
                }
                target = target.getParent();
            }
        }
        int childCount = node.getChildCount();
        for (int i = 0; i < childCount; i++) {
            if (clickNotInterestedInTree(node.getChild(i), depth + 1)) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesNotInterested(CharSequence value) {
        return value != null && normalize(value.toString()).equals("不感兴趣");
    }

    private void closeReasonSheetIfShown() {
        handler.postDelayed(() -> {
            try {
                ScanResult current = scanCurrentTargetWindows();
                if (current != null && current.isReasonSheet()) {
                    performGlobalAction(GLOBAL_ACTION_BACK);
                    Diagnostics.action(
                            DouyinAdSkipAccessibilityService.this,
                            "已关闭“不感兴趣”原因页"
                    );
                }
            } catch (Throwable throwable) {
                Diagnostics.error(DouyinAdSkipAccessibilityService.this, throwable);
            }
        }, REASON_SHEET_CHECK_DELAY_MS);
    }

    private boolean isTargetPackage(CharSequence packageName) {
        return packageName != null
                && DOUYIN_PACKAGES.contains(packageName.toString().toLowerCase(Locale.ROOT));
    }

    private String firstNonEmpty(String first, String second) {
        return first != null && !first.trim().isEmpty() ? first.trim() : second;
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private String normalize(String value) {
        return value == null
                ? ""
                : value.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
    }

    private final class NodeCollector {
        private static final String LIVE_ENTRY_TEXT = "点击进入直播间";
        private static final String LIVE_ENTRY_DESC = "点击进入直播间按钮";
        private final ScanResult result;
        private final DisplayMetrics metrics;
        private final int maxNodes;
        private int visited;
        private String caption;
        private String fallbackLiveAuthor = "";
        private int captionScore = Integer.MIN_VALUE;

        NodeCollector(ScanResult result, DisplayMetrics metrics, int maxNodes) {
            this.result = result;
            this.metrics = metrics;
            this.maxNodes = maxNodes;
        }

        void visitKnownNode(AccessibilityNodeInfo root, String viewId) {
            List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByViewId(viewId);
            if (nodes == null) {
                return;
            }
            for (AccessibilityNodeInfo node : nodes) {
                visit(node, 0);
            }
        }

        void visitKnownText(AccessibilityNodeInfo root, String text) {
            List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByText(text);
            if (nodes == null) {
                return;
            }
            for (AccessibilityNodeInfo node : nodes) {
                visit(node, 0);
            }
        }

        void visit(AccessibilityNodeInfo node, int depth) {
            if (node == null || visited >= maxNodes || depth > 64) {
                return;
            }
            visited++;

            CharSequence textValue = node.getText();
            CharSequence descriptionValue = node.getContentDescription();
            String text = textValue == null ? "" : textValue.toString().trim();
            String description = descriptionValue == null
                    ? ""
                    : descriptionValue.toString().trim();
            Rect bounds = new Rect();
            node.getBoundsInScreen(bounds);
            boolean visibleOnScreen = isVisibleOnScreen(node, bounds, metrics);

            if (visibleOnScreen && !text.isEmpty()) {
                result.labels.add(text);
            }
            if (visibleOnScreen && !description.isEmpty()) {
                result.labels.add(description);
            }
            String viewId = node.getViewIdResourceName();
            if (visibleOnScreen && !text.isEmpty()) {
                if (DOUYIN_CAPTION_VIEW_ID.equals(viewId)) {
                    result.captionViewIdFound = true;
                }
                if (DOUYIN_AUTHOR_VIEW_ID.equals(viewId) && text.startsWith("@")) {
                    result.authorViewIdFound = true;
                }
                if (DOUYIN_MEDIA_TYPE_VIEW_ID.equals(viewId)) {
                    result.mediaType = normalizeMediaType(text);
                }
            }

            if (visibleOnScreen
                    && node.isEditable()
                    && (text.contains("评论") || description.contains("评论"))) {
                result.editableCommentField = true;
            }

            if (visibleOnScreen && (isLiveEntryLabel(text) || isLiveEntryLabel(description))) {
                result.liveStreamFeedFound = true;
            }
            if (visibleOnScreen
                    && result.author.isEmpty()
                    && text.startsWith("@")
                    && text.length() <= 80) {
                result.author = text;
            }
            if (visibleOnScreen && fallbackLiveAuthor.isEmpty()) {
                String liveAuthor = extractLiveAuthor(description);
                if (!liveAuthor.isEmpty()) {
                    fallbackLiveAuthor = liveAuthor;
                }
            }
            if (visibleOnScreen && description.startsWith("音乐，")) {
                result.musicNodeFound = true;
                if (result.music.isEmpty()) {
                    String extracted = description.substring(3);
                    extracted = extracted.replaceFirst("，按钮$", "").trim();
                    if (!extracted.isEmpty()) {
                        result.music = extracted;
                    }
                }
            }

            if (visibleOnScreen && isCaptionCandidate(text)) {
                int score = text.length();
                if (bounds.top > metrics.heightPixels * 0.62f) {
                    score += 60;
                }
                if (bounds.left < metrics.widthPixels / 2) {
                    score += 20;
                }
                if (score > captionScore) {
                    caption = text.replaceAll("[>＞]+$", "").trim();
                    captionScore = score;
                    result.relevanceScore = score;
                }
            }

            int childCount = node.getChildCount();
            for (int i = 0; i < childCount && visited < maxNodes; i++) {
                visit(node.getChild(i), depth + 1);
            }
        }

        private boolean isLiveEntryLabel(String value) {
            if (value == null || value.isEmpty()) {
                return false;
            }
            String compact = normalize(value);
            return compact.equals(LIVE_ENTRY_TEXT) || compact.equals(LIVE_ENTRY_DESC);
        }

        /**
         * 直播卡片的节点描述常形如“@主播名直播中，按钮”或“主播名直播中”；
         * 当页面上没有以 @ 开头的独立作者文本节点时，兜底从中剥离主播名。
         */
        private String extractLiveAuthor(String value) {
            if (value == null || value.isEmpty()) {
                return "";
            }
            String candidate = value.trim()
                    .replaceFirst("^(正在直播)[·\\s]*", "")
                    .replaceFirst("(?:[·\\s]*正在直播|[·\\s]*直播中)(?:[，,]?按钮)?$", "")
                    .trim();
            if (candidate.isEmpty() || candidate.length() > 80 || candidate.equals(value.trim())) {
                return "";
            }
            String compact = normalize(candidate);
            if (UI_LABELS.contains(compact) || compact.matches("[0-9.,万wW+]+")) {
                return "";
            }
            return candidate;
        }

        private boolean isCaptionCandidate(String text) {
            if (text.length() < 4 || text.length() > 500 || text.startsWith("@")) {
                return false;
            }
            String compact = normalize(text);
            if (UI_LABELS.contains(compact)
                    || FEEDBACK_MENU_LABELS.contains(compact)
                    || compact.matches("[0-9.,万wW+]+")
                    || compact.contains("评论")
                    || compact.contains("点赞")
                    || compact.contains("收藏")
                    || compact.contains("分享")) {
                return false;
            }
            return true;
        }

        private boolean isVisibleOnScreen(
                AccessibilityNodeInfo node,
                Rect bounds,
                DisplayMetrics metrics
        ) {
            return node.isVisibleToUser()
                    && bounds.width() > 0
                    && bounds.height() > 0
                    && bounds.bottom > 0
                    && bounds.right > 0
                    && bounds.top < metrics.heightPixels
                    && bounds.left < metrics.widthPixels;
        }

        void finish(DisplayMetrics metrics) {
            result.caption = caption == null ? "" : caption;
            if (result.author.isEmpty() && !fallbackLiveAuthor.isEmpty()) {
                result.author = fallbackLiveAuthor;
            }
            if (result.mediaType.isEmpty()) {
                result.mediaType = detectMediaType(result.labels);
            }
            if (result.mediaType.isEmpty() && result.liveStreamFeedFound) {
                result.mediaType = "直播";
            }
            Matcher matcher = HASHTAG_PATTERN.matcher(result.caption);
            LinkedHashSet<String> tags = new LinkedHashSet<>();
            while (matcher.find()) {
                tags.add("#" + matcher.group(1).trim());
            }
            result.tags = String.join(" ", tags);
            result.fingerprint = Integer.toHexString(
                    (result.author + "\n" + result.caption + "\n" + result.music + "\n"
                            + result.mediaType).hashCode()
            );
        }
    }

    private String detectMediaType(Set<String> labels) {
        for (String label : labels) {
            String type = normalizeMediaType(label);
            if (!type.isEmpty()) {
                return type;
            }
        }
        return "";
    }

    private String normalizeMediaType(String value) {
        String compact = normalize(value);
        if (compact.equals("正在直播")
                || compact.contains("·直播中")
                || compact.endsWith("直播中")
                || compact.endsWith("直播中，按钮")
                || compact.endsWith("直播中,按钮")
                || compact.endsWith("直播中按钮")) {
            return "直播";
        }
        if (compact.equals("图文") || compact.contains("图文作品")) {
            return "图文";
        }
        if (compact.equals("文章") || compact.contains("文章作品")) {
            return "文章";
        }
        return "";
    }

    private static final class ScanResult {
        final LinkedHashSet<String> labels = new LinkedHashSet<>();
        FeedSnapshot snapshot = new FeedSnapshot();
        String author = "";
        String caption = "";
        String music = "";
        String mediaType = "";
        String tags = "";
        String fingerprint = "";
        int relevanceScore = Integer.MIN_VALUE;
        boolean captionViewIdFound;
        boolean authorViewIdFound;
        boolean musicNodeFound;
        boolean liveStreamFeedFound;
        boolean commentSheetDetected;
        boolean editableCommentField;

        boolean isPlaybackPage() {
            if (isReasonSheet() || isFeedbackMenu()
                    || commentSheetDetected || editableCommentField) {
                return false;
            }
            // desc 是视频详情页的专用文案节点；推荐流直播卡片没有 desc，改由直播入口节点兜底。
            if (!captionViewIdFound && !liveStreamFeedFound) {
                return false;
            }
            return !caption.isEmpty()
                    || authorViewIdFound
                    || musicNodeFound
                    || liveStreamFeedFound
                    || mediaTypeIdFound();
        }

        private boolean mediaTypeIdFound() {
            return "直播".equals(mediaType) || "图文".equals(mediaType) || "文章".equals(mediaType);
        }

        boolean isFeedbackMenu() {
            int hits = 0;
            for (String label : labels) {
                if (FEEDBACK_MENU_LABELS.contains(normalize(label))) {
                    hits++;
                }
            }
            return hits >= 2;
        }

        boolean isReasonSheet() {
            for (String label : labels) {
                String compact = normalize(label);
                if (compact.contains("为什么不喜欢该内容")
                        || compact.equals("反馈内容问题")) {
                    return true;
                }
            }
            return false;
        }

        void finish(DisplayMetrics ignored) {
            for (String label : labels) {
                if (COMMENT_SHEET_LABELS.contains(normalize(label))) {
                    commentSheetDetected = true;
                    break;
                }
            }
            snapshot.author = author;
            snapshot.caption = caption;
            snapshot.music = music;
            snapshot.mediaType = mediaType;
            snapshot.tags = tags;
            snapshot.fingerprint = fingerprint;
            snapshot.capturedAt = System.currentTimeMillis();
        }

        private String normalize(String value) {
            return value == null ? "" : value.replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
        }
    }

    private static final class FeedSnapshot {
        String author = "";
        String caption = "";
        String music = "";
        String mediaType = "";
        String tags = "";
        String fingerprint = "";
        long capturedAt;

        boolean isValid() {
            return !caption.isEmpty() || !music.isEmpty() || !mediaType.isEmpty();
        }

        FeedSnapshot copy() {
            FeedSnapshot copy = new FeedSnapshot();
            copy.author = author;
            copy.caption = caption;
            copy.music = music;
            copy.mediaType = mediaType;
            copy.tags = tags;
            copy.fingerprint = fingerprint;
            copy.capturedAt = capturedAt;
            return copy;
        }

        String summary() {
            return (mediaType.isEmpty() ? "视频" : mediaType)
                    + " " + safe(author) + "：" + safe(caption);
        }

        private String safe(String value) {
            return value == null || value.isEmpty() ? "未知" : value;
        }
    }
}
