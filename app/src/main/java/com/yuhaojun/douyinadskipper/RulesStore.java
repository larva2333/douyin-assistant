package com.yuhaojun.douyinadskipper;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

final class RulesStore {
    static final String SOURCE_AUTHOR = "author";
    static final String SOURCE_MUSIC = "music";
    static final String SOURCE_TEXT = "text";
    static final String SOURCE_CONTENT_TYPE = "content_type";
    static final String SOURCE_SEPARATOR = ",";

    static final String MATCH_CONTAINS = "contains";
    static final String MATCH_EXACT = "exact";

    private static final String PREFS_NAME = "auto_skip_rules";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_RULES = "rules";
    private static final String KEY_HISTORY = "history";
    private static final int MAX_RULES = 100;
    private static final int MAX_HISTORY = 200;

    private RulesStore() {
    }

    static final class KeywordRule {
        String id;
        String keyword;
        String reason;
        String source;
        String matchMode;
        boolean enabled;
        long createdAt;
    }

    static final class SkipRecord {
        long time;
        String keyword;
        String reason;
        String author;
        String title;
    }

    static boolean isAutoSkipEnabled(Context context) {
        return prefs(context).getBoolean(KEY_ENABLED, true);
    }

    static void setAutoSkipEnabled(Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    static synchronized List<KeywordRule> getRules(Context context) {
        ArrayList<KeywordRule> rules = new ArrayList<>();
        String raw = prefs(context).getString(KEY_RULES, "[]");
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.getJSONObject(i);
                KeywordRule rule = new KeywordRule();
                rule.id = object.optString("id", UUID.randomUUID().toString());
                rule.keyword = object.optString("keyword", "");
                rule.reason = object.optString("reason", "");
                rule.source = normalizeSources(object.optString("source", SOURCE_TEXT));
                rule.matchMode = validMatchMode(object.optString("matchMode", MATCH_CONTAINS));
                rule.enabled = object.optBoolean("enabled", true);
                rule.createdAt = object.optLong("createdAt", System.currentTimeMillis());
                if (!rule.keyword.isEmpty()) {
                    rules.add(rule);
                }
            }
        } catch (JSONException ignored) {
            // Corrupt preferences fall back to an empty rule list.
        }
        return rules;
    }

    static synchronized void addOrUpdateRule(
            Context context,
            String keyword,
            String reason,
            String source,
            String matchMode
    ) {
        String normalizedKeyword = normalize(keyword);
        if (normalizedKeyword.isEmpty()) {
            return;
        }
        String normalizedSources = normalizeSources(source);
        String validMode = validMatchMode(matchMode);
        List<KeywordRule> rules = getRules(context);
        for (KeywordRule rule : rules) {
            if (normalize(rule.keyword).equalsIgnoreCase(normalizedKeyword)
                    && normalizedSources.equals(normalizeSources(rule.source))
                    && validMode.equals(validMatchMode(rule.matchMode))) {
                rule.reason = safe(reason);
                rule.source = normalizedSources;
                rule.matchMode = validMode;
                rule.enabled = true;
                saveRules(context, rules);
                return;
            }
        }

        KeywordRule rule = new KeywordRule();
        rule.id = UUID.randomUUID().toString();
        rule.keyword = keyword.trim();
        rule.reason = safe(reason);
        rule.source = normalizedSources;
        rule.matchMode = validMode;
        rule.enabled = true;
        rule.createdAt = System.currentTimeMillis();
        rules.add(0, rule);
        while (rules.size() > MAX_RULES) {
            rules.remove(rules.size() - 1);
        }
        saveRules(context, rules);
    }

    static synchronized void updateRule(
            Context context,
            String id,
            String keyword,
            String reason,
            String source,
            String matchMode,
            boolean enabled
    ) {
        String normalizedKeyword = normalize(keyword);
        if (normalizedKeyword.isEmpty()) {
            return;
        }
        List<KeywordRule> rules = getRules(context);
        for (KeywordRule rule : rules) {
            if (rule.id.equals(id)) {
                rule.keyword = keyword.trim();
                rule.reason = safe(reason);
                rule.source = normalizeSources(source);
                rule.matchMode = validMatchMode(matchMode);
                rule.enabled = enabled;
                break;
            }
        }
        saveRules(context, rules);
    }

    static synchronized void setRuleEnabled(Context context, String id, boolean enabled) {
        List<KeywordRule> rules = getRules(context);
        for (KeywordRule rule : rules) {
            if (rule.id.equals(id)) {
                rule.enabled = enabled;
                break;
            }
        }
        saveRules(context, rules);
    }

    static synchronized void deleteRule(Context context, String id) {
        List<KeywordRule> rules = getRules(context);
        rules.removeIf(rule -> rule.id.equals(id));
        saveRules(context, rules);
    }

    static synchronized List<SkipRecord> getHistory(Context context) {
        ArrayList<SkipRecord> history = new ArrayList<>();
        String raw = prefs(context).getString(KEY_HISTORY, "[]");
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.getJSONObject(i);
                SkipRecord record = new SkipRecord();
                record.time = object.optLong("time", 0);
                record.keyword = object.optString("keyword", "");
                record.reason = object.optString("reason", "");
                record.author = object.optString("author", "");
                record.title = object.optString("title", "");
                history.add(record);
            }
        } catch (JSONException ignored) {
            // Corrupt preferences fall back to an empty history list.
        }
        return history;
    }

    static synchronized void addHistory(
            Context context,
            String keyword,
            String reason,
            String author,
            String title
    ) {
        List<SkipRecord> history = getHistory(context);
        SkipRecord record = new SkipRecord();
        record.time = System.currentTimeMillis();
        record.keyword = safe(keyword);
        record.reason = safe(reason);
        record.author = safe(author);
        record.title = safe(title);
        history.add(0, record);
        while (history.size() > MAX_HISTORY) {
            history.remove(history.size() - 1);
        }
        saveHistory(context, history);
    }

    static synchronized void clearHistory(Context context) {
        prefs(context).edit().putString(KEY_HISTORY, "[]").apply();
    }

    private static void saveRules(Context context, List<KeywordRule> rules) {
        JSONArray array = new JSONArray();
        for (KeywordRule rule : rules) {
            JSONObject object = new JSONObject();
            try {
                object.put("id", rule.id);
                object.put("keyword", rule.keyword);
                object.put("reason", rule.reason);
                object.put("source", rule.source);
                object.put("matchMode", rule.matchMode);
                object.put("enabled", rule.enabled);
                object.put("createdAt", rule.createdAt);
            } catch (JSONException ignored) {
                continue;
            }
            array.put(object);
        }
        prefs(context).edit().putString(KEY_RULES, array.toString()).apply();
    }

    private static void saveHistory(Context context, List<SkipRecord> history) {
        JSONArray array = new JSONArray();
        for (SkipRecord record : history) {
            JSONObject object = new JSONObject();
            try {
                object.put("time", record.time);
                object.put("keyword", record.keyword);
                object.put("reason", record.reason);
                object.put("author", record.author);
                object.put("title", record.title);
            } catch (JSONException ignored) {
                continue;
            }
            array.put(object);
        }
        prefs(context).edit().putString(KEY_HISTORY, array.toString()).apply();
    }

    /** 规范化为去重、有序、逗号分隔的 source 集合；空集合回退到 text。兼容旧的单值数据。 */
    static String normalizeSources(String raw) {
        if (raw == null || raw.isEmpty()) {
            return SOURCE_TEXT;
        }
        String[] parts = raw.split(SOURCE_SEPARATOR);
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            String value = singleSource(part.trim());
            if (value == null || containsSource(builder, value)) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(SOURCE_SEPARATOR);
            }
            builder.append(value);
        }
        return builder.length() == 0 ? SOURCE_TEXT : builder.toString();
    }

    /** range 选择变化时，检查当前多选里是否包含某一项。 */
    static boolean hasSource(String sources, String source) {
        if (sources == null || source == null) {
            return false;
        }
        for (String part : sources.split(SOURCE_SEPARATOR)) {
            if (source.equals(part.trim())) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsSource(StringBuilder builder, String value) {
        for (String part : builder.toString().split(SOURCE_SEPARATOR)) {
            if (part.equals(value)) {
                return true;
            }
        }
        return false;
    }

    private static String singleSource(String source) {
        if (SOURCE_AUTHOR.equals(source)
                || SOURCE_MUSIC.equals(source)
                || SOURCE_TEXT.equals(source)
                || SOURCE_CONTENT_TYPE.equals(source)) {
            return source;
        }
        return null;
    }

    static String validSource(String source) {
        String normalized = singleSource(source);
        return normalized == null ? SOURCE_TEXT : normalized;
    }

    static String validMatchMode(String matchMode) {
        return MATCH_EXACT.equals(matchMode) ? MATCH_EXACT : MATCH_CONTAINS;
    }

    private static String normalize(String value) {
        return safe(value).replaceAll("\\s+", "").toLowerCase(Locale.ROOT);
    }

    private static String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
}
