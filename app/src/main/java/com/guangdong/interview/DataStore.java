package com.guangdong.interview;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Collator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public final class DataStore {
    private static DataStore instance;
    private final Context context;
    private final List<Models.Question> questions = new ArrayList<>();
    private final Map<String, Models.Question> byId = new LinkedHashMap<>();
    private final DBHelper db;
    private boolean loaded = false;

    private DataStore(Context c) {
        context = c.getApplicationContext();
        db = new DBHelper(context);
    }

    public static synchronized DataStore get(Context c) {
        if (instance == null) instance = new DataStore(c);
        return instance;
    }

    public synchronized void load() {
        if (loaded) return;
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(context.getAssets().open("questions.json"), StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            char[] buf = new char[8192];
            int n;
            while ((n = r.read(buf)) > 0) sb.append(buf, 0, n);
            r.close();
            JSONArray arr = new JSONArray(sb.toString());
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Models.Question q = new Models.Question();
                q.id = o.optString("id"); q.source = o.optString("source"); q.province = o.optString("province");
                q.year = o.optInt("year"); q.category = o.optString("category"); q.title = o.optString("title");
                q.duration = o.optString("duration"); q.examType = o.optString("exam_type"); q.material = o.optString("material");
                JSONObject a = o.optJSONObject("answer");
                if (a != null) { q.answer.analysis = a.optString("analysis"); q.answer.approach = a.optString("approach"); q.answer.answer = a.optString("answer"); q.answer.tips = a.optString("tips"); }
                q.referencePoints = Models.stringList(o.optJSONArray("referencePoints"));
                questions.add(q); byId.put(q.id, q);
            }
        } catch (Exception ignored) {}
        loaded = true;
    }

    public int questionCount() { load(); return questions.size(); }
    public List<Models.Question> allQuestions() { load(); return questions; }
    public Models.Question question(String id) { load(); return byId.get(id); }

    public List<String> examTypes() {
        load();
        Set<String> set = new LinkedHashSet<>();
        for (Models.Question q : questions) if (q.examType != null && !q.examType.isEmpty()) set.add(q.examType);
        return new ArrayList<>(set);
    }

    public List<String> categories() {
        load();
        Set<String> set = new LinkedHashSet<>();
        for (Models.Question q : questions) if (q.category != null && !q.category.isEmpty()) set.add(q.category);
        return new ArrayList<>(set);
    }

    public static boolean inRegion(Models.Question q, String province) {
        if (province == null || province.trim().isEmpty() || "all".equals(province)) return true;
        String p = province.trim();
        if ("广东".equals(p)) return "广东".equals(q.province) || (q.province != null && q.province.startsWith("广东·"));
        return p.equals(q.province);
    }

    private static String norm(String s) {
        if (s == null) return "";
        return Normalizer.normalize(s, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).trim();
    }

    private static String compact(String s) {
        String n = norm(s);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n.length(); i++) {
            char ch = n.charAt(i);
            if (Character.isLetterOrDigit(ch)) sb.append(ch);
        }
        return sb.toString();
    }

    private static String[] tokens(String raw) {
        String n = norm(raw);
        if (n.isEmpty()) return new String[0];
        StringBuilder cleaned = new StringBuilder();
        for (int i = 0; i < n.length(); i++) {
            char ch = n.charAt(i);
            cleaned.append(Character.isLetterOrDigit(ch) ? ch : ' ');
        }
        String[] parts = cleaned.toString().trim().split("\\s+");
        List<String> out = new ArrayList<>();
        for (String p : parts) if (!p.isEmpty()) out.add(p);
        return out.toArray(new String[0]);
    }

    private static String hay(Models.Question q) {
        return norm((q.title == null ? "" : q.title) + " " + (q.material == null ? "" : q.material) + " "
                + (q.category == null ? "" : q.category) + " " + (q.source == null ? "" : q.source) + " "
                + (q.province == null ? "" : q.province) + " " + q.year + " " + (q.examType == null ? "" : q.examType)
                + " " + (q.answer == null ? "" : q.answer.analysis + " " + q.answer.approach + " " + q.answer.answer + " " + q.answer.tips)
                + " " + String.join(" ", q.referencePoints));
    }

    public boolean matches(Models.Question q, String province, String examType, String category, String year, String rawQuery) {
        if (!inRegion(q, province)) return false;
        if (examType != null && !examType.trim().isEmpty() && !"all".equals(examType) && !examType.equals(q.examType)) return false;
        if (category != null && !category.trim().isEmpty() && !"all".equals(category) && !category.equals(q.category)) return false;
        if (year != null && !year.trim().isEmpty() && !"all".equals(year)) {
            if (!String.valueOf(q.year).equals(year.trim())) return false;
        }
        if (rawQuery != null && !rawQuery.trim().isEmpty()) {
            String h = hay(q);
            String cq = compact(rawQuery);
            String[] ts = tokens(rawQuery);
            if (cq.isEmpty()) return true;
            if (!h.replace(" ", "").contains(cq)) {
                for (String t : ts) if (!h.contains(t) && !h.replace(" ", "").contains(t)) return false;
            }
        }
        return true;
    }

    public List<Models.Question> filter(String province, String examType, String category, String year, String rawQuery, int limit) {
        load();
        List<Models.Question> out = new ArrayList<>();
        for (Models.Question q : questions) {
            if (!matches(q, province, examType, category, year, rawQuery)) continue;
            out.add(q);
            if (limit > 0 && out.size() >= limit) break;
        }
        return out;
    }

    public int count(String province, String examType, String category, String year, String rawQuery) {
        load();
        int n = 0;
        for (Models.Question q : questions) {
            if (matches(q, province, examType, category, year, rawQuery)) n++;
        }
        return n;
    }

    public List<Models.CountOption> provinceOptions() {
        load();
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Models.Question q : questions) {
            if (q.province == null || q.province.trim().isEmpty()) continue;
            String p = q.province.trim();
            if (p.equals("广东") || p.startsWith("广东·")) {
                counts.put("广东", counts.containsKey("广东") ? counts.get("广东") + 1 : 1);
                if (p.startsWith("广东·")) counts.put(p, counts.containsKey(p) ? counts.get(p) + 1 : 1);
            } else {
                counts.put(p, counts.containsKey(p) ? counts.get(p) + 1 : 1);
            }
        }
        List<Models.CountOption> out = new ArrayList<>();
        if (counts.containsKey("广东")) out.add(new Models.CountOption("广东", "广东全省", counts.get("广东")));
        Collator collator = Collator.getInstance(Locale.CHINA);
        List<String> gdCities = new ArrayList<>();
        List<String> others = new ArrayList<>();
        for (String k : counts.keySet()) {
            if (k.equals("广东")) continue;
            if (k.startsWith("广东·")) gdCities.add(k);
            else others.add(k);
        }
        Collections.sort(gdCities, collator);
        Collections.sort(others, collator);
        for (String k : gdCities) out.add(new Models.CountOption(k, k, counts.get(k)));
        for (String k : others) out.add(new Models.CountOption(k, k, counts.get(k)));
        return out;
    }

    public List<Models.CountOption> categoryOptions(String province, String examType) {
        load();
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Models.Question q : questions) {
            if (!inRegion(q, province)) continue;
            if (examType != null && !examType.isEmpty() && !"all".equals(examType) && !examType.equals(q.examType)) continue;
            if (q.category == null || q.category.isEmpty()) continue;
            counts.put(q.category, counts.containsKey(q.category) ? counts.get(q.category) + 1 : 1);
        }
        List<Models.CountOption> out = new ArrayList<>();
        for (Map.Entry<String, Integer> e : counts.entrySet()) out.add(new Models.CountOption(e.getKey(), e.getKey(), e.getValue()));
        Collections.sort(out, (a, b) -> Integer.compare(b.count, a.count));
        return out;
    }

    public List<Models.CountOption> yearOptions(String province, String examType) {
        load();
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Models.Question q : questions) {
            if (!inRegion(q, province)) continue;
            if (examType != null && !examType.isEmpty() && !"all".equals(examType) && !examType.equals(q.examType)) continue;
            if (q.year <= 0) continue;
            String k = String.valueOf(q.year);
            counts.put(k, counts.containsKey(k) ? counts.get(k) + 1 : 1);
        }
        List<String> keys = new ArrayList<>(counts.keySet());
        Collections.sort(keys, (a, b) -> Integer.compare(Integer.parseInt(b), Integer.parseInt(a)));
        List<Models.CountOption> out = new ArrayList<>();
        for (String k : keys) out.add(new Models.CountOption(k, k + " 年", counts.get(k)));
        return out;
    }

    public List<Models.Question> search(String rawQuery, String examType, String category, int limit) {
        return filter("", examType, category, "", rawQuery, limit);
    }

    public List<Models.Question> searchRanked(String rawQuery, int limit) {
        load();
        String qc = compact(rawQuery);
        if (qc.isEmpty()) return new ArrayList<>();
        String[] ts = tokens(rawQuery);
        final Map<String, Integer> scores = new LinkedHashMap<>();
        for (Models.Question q : questions) {
            int score = 0;
            String title = compact(q.title);
            String mat = compact(q.material);
            String all = compact((q.title == null ? "" : q.title) + (q.material == null ? "" : q.material)
                    + (q.category == null ? "" : q.category) + (q.source == null ? "" : q.source)
                    + (q.examType == null ? "" : q.examType) + q.year + (q.province == null ? "" : q.province)
                    + (q.answer == null ? "" : q.answer.analysis + q.answer.approach + q.answer.answer + q.answer.tips)
                    + String.join("", q.referencePoints));
            if (title.contains(qc)) score += 24;
            if (mat.contains(qc)) score += 14;
            if (all.contains(qc)) score += 8;
            for (String t : ts) {
                if (t.length() == 1) continue;
                if (title.contains(t)) score += 5;
                if (mat.contains(t)) score += 3;
                if (all.contains(t)) score += 2;
            }
            if (score == 0 && qc.length() >= 6) {
                int chunkHits = 0;
                for (int i = 0; i + 6 <= qc.length(); i += 3) {
                    if (all.contains(qc.substring(i, i + 6))) chunkHits++;
                }
                if (chunkHits > 0) score += chunkHits * 3;
            }
            if (score > 0) scores.put(q.id, score);
        }
        List<Models.Question> out = new ArrayList<>();
        for (String id : scores.keySet()) out.add(byId.get(id));
        Collections.sort(out, (a, b) -> {
            int sa = scores.containsKey(a.id) ? scores.get(a.id) : 0;
            int sb = scores.containsKey(b.id) ? scores.get(b.id) : 0;
            if (sa != sb) return Integer.compare(sb, sa);
            return Integer.compare(b.year, a.year);
        });
        if (limit > 0 && out.size() > limit) return new ArrayList<>(out.subList(0, limit));
        return out;
    }

    /** 按面试单位/考区/招录系统搜索：只匹配题目来源中的单位与来源描述，避免题干里的同名词语误命中。 */
    public List<Models.Question> searchByUnit(String rawQuery, int limit) {
        load();
        String qc = compact(rawQuery);
        if (qc.isEmpty()) return new ArrayList<>();
        String[] ts = tokens(rawQuery);
        final Map<String, Integer> scores = new LinkedHashMap<>();
        for (Models.Question q : questions) {
            String source = compact(q.source);
            if (source.isEmpty()) continue;
            int score = 0;
            if (source.contains(qc)) score += 40;
            boolean allTokens = true;
            for (String t : ts) {
                if (t.isEmpty()) continue;
                if (source.contains(t)) score += 6;
                else allTokens = false;
            }
            if (score == 0) continue;
            if (!source.contains(qc) && ts.length > 1 && !allTokens) continue;
            scores.put(q.id, score);
        }
        List<Models.Question> out = new ArrayList<>();
        for (String id : scores.keySet()) out.add(byId.get(id));
        Collections.sort(out, (a, b) -> {
            int sa = scores.containsKey(a.id) ? scores.get(a.id) : 0;
            int sb = scores.containsKey(b.id) ? scores.get(b.id) : 0;
            if (sa != sb) return Integer.compare(sb, sa);
            if (a.year != b.year) return Integer.compare(b.year, a.year);
            String xa = a.source == null ? "" : a.source;
            String xb = b.source == null ? "" : b.source;
            return xa.compareTo(xb);
        });
        if (limit > 0 && out.size() > limit) return new ArrayList<>(out.subList(0, limit));
        return out;
    }

    public List<Models.Question> random(int count) {
        load();
        List<Models.Question> copy = new ArrayList<>(questions);
        Collections.shuffle(copy, new Random());
        return copy.subList(0, Math.min(count, copy.size()));
    }

    public List<Models.Question> randomFiltered(String province, String examType, String category, String year, int count) {
        load();
        List<Models.Question> copy = filter(province, examType, category, year, "", 0);
        Collections.shuffle(copy, new Random());
        return copy.subList(0, Math.min(count, copy.size()));
    }

    public List<Models.Question> recommended(int count) {
        load();
        List<Models.Question> out = new ArrayList<>();
        for (int i = questions.size() - 1; i >= 0 && out.size() < count; i--) {
            Models.Question q = questions.get(i);
            if ("广东".equals(q.province) && q.year >= 2022) out.add(q);
        }
        return out;
    }

    public long saveAttempt(Models.Attempt a) {
        ContentValues v = new ContentValues();
        v.put("question_id", a.questionId); v.put("title", a.title); v.put("category", a.category);
        v.put("source", a.source); v.put("mode", a.mode); v.put("transcript", a.transcript);
        v.put("session_id", a.sessionId == null ? "" : a.sessionId);
        v.put("thinking_sec", a.thinkingSec); v.put("answer_sec", a.answerSec);
        v.put("total_score", a.totalScore); v.put("content_score", a.contentScore); v.put("speech_score", a.speechScore);
        v.put("eval_json", a.evaluation.toJson().toString()); v.put("created_at", a.createdAt);
        a.id = db.getWritableDatabase().insert("records", null, v);
        return a.id;
    }

    public List<Models.Attempt> attempts(int limit) {
        List<Models.Attempt> out = new ArrayList<>();
        Cursor c = db.getReadableDatabase().query("records", null, null, null, null, null, "created_at DESC", String.valueOf(limit));
        while (c.moveToNext()) out.add(readAttempt(c));
        c.close();
        return out;
    }

    public Models.Attempt attempt(long id) {
        Cursor c = db.getReadableDatabase().query("records", null, "id=?", new String[]{String.valueOf(id)}, null, null, null, "1");
        Models.Attempt a = c.moveToFirst() ? readAttempt(c) : null;
        c.close();
        return a;
    }

    private Models.Attempt readAttempt(Cursor c) {
        Models.Attempt a = new Models.Attempt();
        a.id = c.getLong(c.getColumnIndexOrThrow("id"));
        a.questionId = c.getString(c.getColumnIndexOrThrow("question_id"));
        a.title = c.getString(c.getColumnIndexOrThrow("title"));
        a.category = c.getString(c.getColumnIndexOrThrow("category"));
        a.source = c.getString(c.getColumnIndexOrThrow("source"));
        a.mode = c.getString(c.getColumnIndexOrThrow("mode"));
        a.transcript = c.getString(c.getColumnIndexOrThrow("transcript"));
        int sid = c.getColumnIndex("session_id");
        if (sid >= 0) a.sessionId = c.getString(sid);
        if (a.sessionId == null) a.sessionId = "";
        a.thinkingSec = c.getInt(c.getColumnIndexOrThrow("thinking_sec"));
        a.answerSec = c.getInt(c.getColumnIndexOrThrow("answer_sec"));
        a.totalScore = c.getInt(c.getColumnIndexOrThrow("total_score"));
        a.contentScore = c.getInt(c.getColumnIndexOrThrow("content_score"));
        a.speechScore = c.getInt(c.getColumnIndexOrThrow("speech_score"));
        a.createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"));
        a.evaluation = Models.Evaluation.fromJson(c.getString(c.getColumnIndexOrThrow("eval_json")));
        return a;
    }

    public Models.Stats stats() {
        Models.Stats s = new Models.Stats();
        s.offlineQuestions = questionCount();
        Cursor c = db.getReadableDatabase().rawQuery("SELECT COUNT(*), COALESCE(AVG(total_score),0), COALESCE(MAX(total_score),0), COALESCE(SUM(answer_sec),0) FROM records", null);
        if (c.moveToFirst()) {
            s.count = c.getInt(0); s.avg = Math.round(c.getFloat(1)); s.best = c.getInt(2);
            s.totalSec = c.getInt(3);
        }
        c.close();
        // 只把当前题库仍存在的题目计入“已学”，与收藏/错题计数保持一致。
        int learned = 0;
        Cursor q = db.getReadableDatabase().rawQuery("SELECT DISTINCT question_id FROM records", null);
        while (q.moveToNext()) {
            String id = q.getString(0);
            if (id != null && byId.containsKey(id)) learned++;
        }
        q.close();
        s.learned = learned;
        return s;
    }

    public boolean isFavorite(String qid) {
        if (qid == null) return false;
        Cursor c = db.getReadableDatabase().query("favorites", new String[]{"question_id"}, "question_id=?", new String[]{qid}, null, null, null, "1");
        boolean exists = c.moveToFirst();
        c.close();
        return exists;
    }

    public boolean toggleFavorite(String qid) {
        if (qid == null) return false;
        if (isFavorite(qid)) {
            db.getWritableDatabase().delete("favorites", "question_id=?", new String[]{qid});
            return false;
        }
        ContentValues v = new ContentValues();
        v.put("question_id", qid);
        v.put("created_at", System.currentTimeMillis());
        v.put("updated_at", System.currentTimeMillis());
        db.getWritableDatabase().insertWithOnConflict("favorites", null, v, SQLiteDatabase.CONFLICT_REPLACE);
        return true;
    }

    public int favoriteCount() {
        load();
        Cursor c = db.getReadableDatabase().query("favorites", new String[]{"question_id"}, null, null, null, null, null);
        int n = 0;
        while (c.moveToNext()) if (byId.containsKey(c.getString(0))) n++;
        c.close();
        return n;
    }

    public String favoriteNote(String qid) {
        Cursor c = db.getReadableDatabase().query("favorites", new String[]{"note"}, "question_id=?", new String[]{qid}, null, null, null, "1");
        String s = c.moveToFirst() ? c.getString(0) : "";
        c.close();
        return s == null ? "" : s;
    }

    public void setFavoriteNote(String qid, String note) {
        ContentValues v = new ContentValues();
        v.put("note", note == null ? "" : note.trim());
        v.put("updated_at", System.currentTimeMillis());
        db.getWritableDatabase().update("favorites", v, "question_id=?", new String[]{qid});
    }

    public String favoriteGroup(String qid) {
        Cursor c = db.getReadableDatabase().query("favorites", new String[]{"group_name"}, "question_id=?", new String[]{qid}, null, null, null, "1");
        String s = c.moveToFirst() ? c.getString(0) : "";
        c.close();
        return s == null ? "" : s;
    }

    public void setFavoriteGroup(String qid, String group) {
        ContentValues v = new ContentValues();
        v.put("group_name", group == null ? "" : group.trim());
        v.put("updated_at", System.currentTimeMillis());
        db.getWritableDatabase().update("favorites", v, "question_id=?", new String[]{qid});
    }

    public List<Models.Question> favorites() { return favorites("all"); }

    public List<Models.Question> favorites(String group) {
        load();
        List<Models.Question> out = new ArrayList<>();
        String where = null;
        String[] args = null;
        if (group != null && !group.isEmpty() && !"all".equals(group)) {
            if ("未分组".equals(group)) where = "COALESCE(group_name,'')=''";
            else { where = "group_name=?"; args = new String[]{group}; }
        }
        Cursor c = db.getReadableDatabase().query("favorites", new String[]{"question_id"}, where, args, null, null, "updated_at DESC, created_at DESC");
        while (c.moveToNext()) {
            Models.Question q = byId.get(c.getString(0));
            if (q != null) out.add(q);
        }
        c.close();
        return out;
    }

    // ==================== 我的摘抄 ====================
    public long addExcerpt(String qid, String questionTitle, String source, String section, String text, String note, String group) {
        String clean = text == null ? "" : text.trim();
        if (clean.isEmpty()) return -1;
        long now = System.currentTimeMillis();
        ContentValues v = new ContentValues();
        v.put("question_id", qid == null ? "" : qid);
        v.put("question_title", questionTitle == null ? "" : questionTitle.trim());
        v.put("source", source == null ? "" : source.trim());
        v.put("section", section == null ? "" : section.trim());
        v.put("text", clean);
        v.put("note", note == null ? "" : note.trim());
        v.put("group_name", group == null ? "" : group.trim());
        v.put("created_at", now);
        v.put("updated_at", now);
        return db.getWritableDatabase().insert("excerpts", null, v);
    }

    public void updateExcerpt(long id, String text, String note, String group) {
        ContentValues v = new ContentValues();
        v.put("text", text == null ? "" : text.trim());
        v.put("note", note == null ? "" : note.trim());
        v.put("group_name", group == null ? "" : group.trim());
        v.put("updated_at", System.currentTimeMillis());
        db.getWritableDatabase().update("excerpts", v, "id=?", new String[]{String.valueOf(id)});
    }

    public void deleteExcerpt(long id) {
        db.getWritableDatabase().delete("excerpts", "id=?", new String[]{String.valueOf(id)});
    }

    public int excerptCount() {
        Cursor c = db.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM excerpts", null);
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    public List<String> excerptGroups() {
        List<String> out = new ArrayList<>();
        Cursor c = db.getReadableDatabase().rawQuery("SELECT DISTINCT TRIM(group_name) FROM excerpts WHERE TRIM(COALESCE(group_name,''))<>'' ORDER BY TRIM(group_name) COLLATE NOCASE", null);
        while (c.moveToNext()) {
            String g = c.getString(0);
            if (g != null && !g.isEmpty() && !out.contains(g)) out.add(g);
            if (out.size() >= 30) break;
        }
        c.close();
        return out;
    }

    public List<Models.Excerpt> excerpts(String group) {
        List<Models.Excerpt> out = new ArrayList<>();
        String where = null;
        String[] args = null;
        if (group != null && !group.isEmpty() && !"all".equals(group)) {
            if ("未分组".equals(group)) where = "TRIM(COALESCE(group_name,''))=''";
            else { where = "TRIM(group_name)=?"; args = new String[]{group}; }
        }
        Cursor c = db.getReadableDatabase().query("excerpts", null, where, args, null, null, "created_at DESC, id DESC");
        while (c.moveToNext()) {
            Models.Excerpt e = new Models.Excerpt();
            e.id = c.getLong(c.getColumnIndexOrThrow("id"));
            e.questionId = optString(c, "question_id");
            e.questionTitle = optString(c, "question_title");
            e.source = optString(c, "source");
            e.section = optString(c, "section");
            e.text = optString(c, "text");
            e.note = optString(c, "note");
            e.group = optString(c, "group_name");
            e.createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"));
            e.updatedAt = c.getLong(c.getColumnIndexOrThrow("updated_at"));
            out.add(e);
        }
        c.close();
        return out;
    }

    private static String optString(Cursor c, String col) {
        int i = c.getColumnIndex(col);
        if (i < 0) return "";
        String s = c.getString(i);
        return s == null ? "" : s;
    }

    // ==================== 我的模板 ====================
    public long addTemplate(String title, String content) {
        String clean = content == null ? "" : content.trim();
        if (clean.isEmpty()) return -1;
        long now = System.currentTimeMillis();
        ContentValues v = new ContentValues();
        v.put("title", title == null || title.trim().isEmpty() ? "未命名模板" : title.trim());
        v.put("content", clean);
        v.put("created_at", now);
        v.put("updated_at", now);
        return db.getWritableDatabase().insert("templates", null, v);
    }

    public void updateTemplate(long id, String title, String content) {
        ContentValues v = new ContentValues();
        v.put("title", title == null || title.trim().isEmpty() ? "未命名模板" : title.trim());
        v.put("content", content == null ? "" : content.trim());
        v.put("updated_at", System.currentTimeMillis());
        db.getWritableDatabase().update("templates", v, "id=?", new String[]{String.valueOf(id)});
    }

    public void deleteTemplate(long id) {
        db.getWritableDatabase().delete("templates", "id=?", new String[]{String.valueOf(id)});
    }

    public int templateCount() {
        Cursor c = db.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM templates", null);
        int n = c.moveToFirst() ? c.getInt(0) : 0;
        c.close();
        return n;
    }

    public Models.Template template(long id) {
        Cursor c = db.getReadableDatabase().query("templates", null, "id=?", new String[]{String.valueOf(id)}, null, null, null, "1");
        Models.Template t = c.moveToFirst() ? readTemplate(c) : null;
        c.close();
        return t;
    }

    public List<Models.Template> templates() {
        List<Models.Template> out = new ArrayList<>();
        Cursor c = db.getReadableDatabase().query("templates", null, null, null, null, null, "updated_at DESC, id DESC");
        while (c.moveToNext()) out.add(readTemplate(c));
        c.close();
        return out;
    }

    private Models.Template readTemplate(Cursor c) {
        Models.Template t = new Models.Template();
        t.id = c.getLong(c.getColumnIndexOrThrow("id"));
        t.title = optString(c, "title");
        t.content = optString(c, "content");
        t.createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"));
        t.updatedAt = c.getLong(c.getColumnIndexOrThrow("updated_at"));
        return t;
    }

    // ==================== 错题本 ====================
    public boolean isWrong(String qid) {
        if (qid == null) return false;
        Cursor c = db.getReadableDatabase().query("wrong_questions", new String[]{"question_id"}, "question_id=?", new String[]{qid}, null, null, null, "1");
        boolean exists = c.moveToFirst();
        c.close();
        return exists;
    }

    public void addWrong(String qid, String reason) {
        if (qid == null) return;
        long now = System.currentTimeMillis();
        if (isWrong(qid)) {
            db.getWritableDatabase().execSQL("UPDATE wrong_questions SET wrong_count=wrong_count+1, streak=0, reason=?, updated_at=? WHERE question_id=?",
                    new Object[]{reason == null ? "" : reason, now, qid});
            return;
        }
        ContentValues v = new ContentValues();
        v.put("question_id", qid);
        v.put("wrong_count", 1);
        v.put("streak", 0);
        v.put("reason", reason == null ? "" : reason);
        v.put("created_at", now);
        v.put("updated_at", now);
        db.getWritableDatabase().insertWithOnConflict("wrong_questions", null, v, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void removeWrong(String qid) {
        if (qid == null) return;
        db.getWritableDatabase().delete("wrong_questions", "question_id=?", new String[]{qid});
    }

    public int toggleWrong(String qid, String reason) {
        if (isWrong(qid)) { removeWrong(qid); return 0; }
        addWrong(qid, reason);
        return 1;
    }

    /** 提交评分后更新错题本：低于60自动收录，已有错题连续两次达到75分移出。 */
    public void recordScoreForWrongBook(String qid, int score) {
        if (qid == null) return;
        long now = System.currentTimeMillis();
        if (score < 60) {
            addWrong(qid, "评分低于 60 分");
            return;
        }
        if (score >= 75 && isWrong(qid)) {
            Cursor c = db.getReadableDatabase().query("wrong_questions", new String[]{"streak"}, "question_id=?", new String[]{qid}, null, null, null, "1");
            int streak = c.moveToFirst() ? c.getInt(0) : 0;
            c.close();
            if (streak + 1 >= 2) removeWrong(qid);
            else {
                ContentValues v = new ContentValues();
                v.put("streak", streak + 1);
                v.put("updated_at", now);
                db.getWritableDatabase().update("wrong_questions", v, "question_id=?", new String[]{qid});
            }
        } else if (score < 75 && isWrong(qid)) {
            // 中间分数打断“连续 2 次达到 75 分”的计数，否则会出现 80→65→80 也被移出的漏洞。
            ContentValues v = new ContentValues();
            v.put("streak", 0);
            v.put("updated_at", now);
            db.getWritableDatabase().update("wrong_questions", v, "question_id=?", new String[]{qid});
        }
    }

    public int wrongCount() {
        load();
        Cursor c = db.getReadableDatabase().query("wrong_questions", new String[]{"question_id"}, null, null, null, null, null);
        int n = 0;
        while (c.moveToNext()) if (byId.containsKey(c.getString(0))) n++;
        c.close();
        return n;
    }

    public List<Models.WrongEntry> wrongEntries() {
        load();
        List<Models.WrongEntry> out = new ArrayList<>();
        Cursor c = db.getReadableDatabase().query("wrong_questions", null, null, null, null, null, "updated_at DESC");
        while (c.moveToNext()) {
            Models.WrongEntry w = new Models.WrongEntry();
            w.question = byId.get(c.getString(c.getColumnIndexOrThrow("question_id")));
            if (w.question == null) continue;
            w.wrongCount = c.getInt(c.getColumnIndexOrThrow("wrong_count"));
            w.streak = c.getInt(c.getColumnIndexOrThrow("streak"));
            int ri = c.getColumnIndex("reason");
            w.reason = ri >= 0 ? c.getString(ri) : "";
            w.createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"));
            int ui = c.getColumnIndex("updated_at");
            w.updatedAt = ui >= 0 ? c.getLong(ui) : w.createdAt;
            out.add(w);
        }
        c.close();
        return out;
    }

    public List<Models.Attempt> attemptsBySession(String sessionId) {
        List<Models.Attempt> out = new ArrayList<>();
        if (sessionId == null || sessionId.isEmpty()) return out;
        Cursor c = db.getReadableDatabase().query("records", null, "session_id=?", new String[]{sessionId}, null, null, "id ASC", null);
        while (c.moveToNext()) out.add(readAttempt(c));
        c.close();
        return out;
    }

    public List<Long> attemptTimestamps() {
        List<Long> out = new ArrayList<>();
        Cursor c = db.getReadableDatabase().query("records", new String[]{"created_at"}, null, null, null, null, "created_at DESC");
        while (c.moveToNext()) out.add(c.getLong(0));
        c.close();
        return out;
    }

    // ==================== 本地备份 ====================
    public JSONObject exportBackup() throws Exception {
        JSONObject root = new JSONObject();
        root.put("app", "广东面试通"); root.put("schema", 1); root.put("exported_at", System.currentTimeMillis());
        JSONArray records = new JSONArray();
        Cursor c = db.getReadableDatabase().rawQuery("SELECT question_id,title,category,source,mode,transcript,session_id,thinking_sec,answer_sec,total_score,content_score,speech_score,eval_json,created_at FROM records ORDER BY id ASC", null);
        while (c.moveToNext()) {
            JSONObject o = new JSONObject();
            o.put("question_id", c.getString(0)); o.put("title", c.getString(1)); o.put("category", c.getString(2));
            o.put("source", c.getString(3)); o.put("mode", c.getString(4)); o.put("transcript", c.getString(5));
            o.put("session_id", c.getString(6)); o.put("thinking_sec", c.getInt(7)); o.put("answer_sec", c.getInt(8));
            o.put("total_score", c.getInt(9)); o.put("content_score", c.getInt(10)); o.put("speech_score", c.getInt(11));
            o.put("eval_json", c.getString(12)); o.put("created_at", c.getLong(13));
            records.put(o);
        }
        c.close(); root.put("records", records);
        JSONArray favs = new JSONArray();
        c = db.getReadableDatabase().rawQuery("SELECT question_id,created_at,COALESCE(note,''),COALESCE(group_name,''),COALESCE(updated_at,created_at) FROM favorites ORDER BY created_at ASC", null);
        while (c.moveToNext()) {
            JSONObject o = new JSONObject();
            o.put("question_id", c.getString(0)); o.put("created_at", c.getLong(1));
            o.put("note", c.getString(2)); o.put("group_name", c.getString(3)); o.put("updated_at", c.getLong(4));
            favs.put(o);
        }
        c.close(); root.put("favorites", favs);
        JSONArray wrong = new JSONArray();
        c = db.getReadableDatabase().rawQuery("SELECT question_id,wrong_count,streak,reason,created_at,updated_at FROM wrong_questions ORDER BY updated_at DESC", null);
        while (c.moveToNext()) {
            JSONObject o = new JSONObject();
            o.put("question_id", c.getString(0)); o.put("wrong_count", c.getInt(1)); o.put("streak", c.getInt(2));
            o.put("reason", c.getString(3)); o.put("created_at", c.getLong(4)); o.put("updated_at", c.getLong(5));
            wrong.put(o);
        }
        c.close(); root.put("wrong_questions", wrong);
        JSONArray excerpts = new JSONArray();
        c = db.getReadableDatabase().rawQuery("SELECT question_id,question_title,source,section,text,note,group_name,created_at,updated_at FROM excerpts ORDER BY created_at ASC", null);
        while (c.moveToNext()) {
            JSONObject o = new JSONObject();
            o.put("question_id", c.getString(0)); o.put("question_title", c.getString(1));
            o.put("source", c.getString(2)); o.put("section", c.getString(3));
            o.put("text", c.getString(4)); o.put("note", c.getString(5));
            o.put("group_name", c.getString(6)); o.put("created_at", c.getLong(7)); o.put("updated_at", c.getLong(8));
            excerpts.put(o);
        }
        c.close(); root.put("excerpts", excerpts);
        JSONArray templates = new JSONArray();
        c = db.getReadableDatabase().rawQuery("SELECT title,content,created_at,updated_at FROM templates ORDER BY created_at ASC", null);
        while (c.moveToNext()) {
            JSONObject o = new JSONObject();
            o.put("title", c.getString(0)); o.put("content", c.getString(1));
            o.put("created_at", c.getLong(2)); o.put("updated_at", c.getLong(3));
            templates.put(o);
        }
        c.close(); root.put("templates", templates);
        return root;
    }

    /** 覆盖导入备份中的练习记录、收藏（含笔记/分组）和错题本。 */
    public void importBackup(JSONObject root) throws Exception {
        SQLiteDatabase w = db.getWritableDatabase();
        w.beginTransaction();
        try {
            w.delete("records", null, null);
            w.delete("favorites", null, null);
            w.delete("wrong_questions", null, null);
            w.delete("excerpts", null, null);
            w.delete("templates", null, null);
            JSONArray records = root.optJSONArray("records");
            if (records != null) for (int i = 0; i < records.length(); i++) {
                JSONObject o = records.getJSONObject(i);
                ContentValues v = new ContentValues();
                v.put("question_id", o.optString("question_id")); v.put("title", o.optString("title"));
                v.put("category", o.optString("category")); v.put("source", o.optString("source"));
                v.put("mode", o.optString("mode", "single")); v.put("transcript", o.optString("transcript"));
                v.put("session_id", o.optString("session_id")); v.put("thinking_sec", o.optInt("thinking_sec"));
                v.put("answer_sec", o.optInt("answer_sec")); v.put("total_score", o.optInt("total_score"));
                v.put("content_score", o.optInt("content_score")); v.put("speech_score", o.optInt("speech_score"));
                v.put("eval_json", o.optString("eval_json")); v.put("created_at", o.optLong("created_at", System.currentTimeMillis()));
                w.insert("records", null, v);
            }
            JSONArray favs = root.optJSONArray("favorites");
            if (favs != null) for (int i = 0; i < favs.length(); i++) {
                JSONObject o = favs.getJSONObject(i);
                ContentValues v = new ContentValues();
                v.put("question_id", o.optString("question_id")); v.put("created_at", o.optLong("created_at", System.currentTimeMillis()));
                v.put("note", o.optString("note")); v.put("group_name", o.optString("group_name"));
                v.put("updated_at", o.optLong("updated_at", System.currentTimeMillis()));
                w.insertWithOnConflict("favorites", null, v, SQLiteDatabase.CONFLICT_REPLACE);
            }
            JSONArray wrong = root.optJSONArray("wrong_questions");
            if (wrong != null) for (int i = 0; i < wrong.length(); i++) {
                JSONObject o = wrong.getJSONObject(i);
                ContentValues v = new ContentValues();
                v.put("question_id", o.optString("question_id")); v.put("wrong_count", o.optInt("wrong_count", 1));
                v.put("streak", o.optInt("streak", 0)); v.put("reason", o.optString("reason"));
                v.put("created_at", o.optLong("created_at", System.currentTimeMillis())); v.put("updated_at", o.optLong("updated_at", System.currentTimeMillis()));
                w.insertWithOnConflict("wrong_questions", null, v, SQLiteDatabase.CONFLICT_REPLACE);
            }
            JSONArray excerpts = root.optJSONArray("excerpts");
            if (excerpts != null) for (int i = 0; i < excerpts.length(); i++) {
                JSONObject o = excerpts.getJSONObject(i);
                String text = o.optString("text", "").trim();
                if (text.isEmpty()) continue;
                ContentValues v = new ContentValues();
                v.put("question_id", o.optString("question_id")); v.put("question_title", o.optString("question_title"));
                v.put("source", o.optString("source")); v.put("section", o.optString("section"));
                v.put("text", text); v.put("note", o.optString("note")); v.put("group_name", o.optString("group_name"));
                long created = o.optLong("created_at", System.currentTimeMillis());
                v.put("created_at", created); v.put("updated_at", o.optLong("updated_at", created));
                w.insert("excerpts", null, v);
            }
            JSONArray templates = root.optJSONArray("templates");
            if (templates != null) for (int i = 0; i < templates.length(); i++) {
                JSONObject o = templates.getJSONObject(i);
                String content = o.optString("content", "").trim();
                if (content.isEmpty()) continue;
                ContentValues v = new ContentValues();
                v.put("title", o.optString("title", "未命名模板")); v.put("content", content);
                long created = o.optLong("created_at", System.currentTimeMillis());
                v.put("created_at", created); v.put("updated_at", o.optLong("updated_at", created));
                w.insert("templates", null, v);
            }
            w.setTransactionSuccessful();
        } finally { w.endTransaction(); }
    }

    public void clearHistory() { db.getWritableDatabase().delete("records", null, null); }
    public void closeDb() { db.close(); }

    private static class DBHelper extends SQLiteOpenHelper {
        DBHelper(Context c) { super(c, "local_interview.db", null, 6); }
        @Override public void onCreate(SQLiteDatabase db) {
            createRecords(db);
            createFavorites(db);
            createWrong(db);
            createExcerpts(db);
            createTemplates(db);
        }
        private void createRecords(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE records (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "question_id TEXT NOT NULL, title TEXT NOT NULL, category TEXT, source TEXT," +
                    "mode TEXT NOT NULL DEFAULT 'single', transcript TEXT, session_id TEXT DEFAULT '', thinking_sec INTEGER DEFAULT 0," +
                    "answer_sec INTEGER DEFAULT 0, total_score INTEGER DEFAULT 0, content_score INTEGER DEFAULT 0," +
                    "speech_score INTEGER DEFAULT 0, eval_json TEXT, created_at INTEGER NOT NULL)");
            db.execSQL("CREATE INDEX idx_records_created ON records(created_at DESC)");
        }
        private void createFavorites(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS favorites (question_id TEXT PRIMARY KEY, created_at INTEGER NOT NULL, note TEXT DEFAULT '', group_name TEXT DEFAULT '', updated_at INTEGER DEFAULT 0)");
        }
        private void createWrong(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS wrong_questions (question_id TEXT PRIMARY KEY, wrong_count INTEGER DEFAULT 1, streak INTEGER DEFAULT 0, reason TEXT DEFAULT '', created_at INTEGER NOT NULL, updated_at INTEGER NOT NULL)");
        }
        private void createExcerpts(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS excerpts (id INTEGER PRIMARY KEY AUTOINCREMENT, question_id TEXT DEFAULT '', question_title TEXT DEFAULT '', source TEXT DEFAULT '', section TEXT DEFAULT '', text TEXT NOT NULL, note TEXT DEFAULT '', group_name TEXT DEFAULT '', created_at INTEGER NOT NULL, updated_at INTEGER NOT NULL)");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_excerpts_created ON excerpts(created_at DESC)");
        }
        private void createTemplates(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS templates (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, content TEXT NOT NULL, created_at INTEGER NOT NULL, updated_at INTEGER NOT NULL)");
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_templates_updated ON templates(updated_at DESC)");
        }
        @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
            if (oldVersion < 2) {
                try { db.execSQL("ALTER TABLE records ADD COLUMN mode TEXT NOT NULL DEFAULT 'single'"); } catch (Exception ignored) {}
                try { db.execSQL("ALTER TABLE records ADD COLUMN session_id TEXT DEFAULT ''"); } catch (Exception ignored) {}
            }
            if (oldVersion < 3) createFavorites(db);
            if (oldVersion < 4) {
                try { db.execSQL("ALTER TABLE favorites ADD COLUMN note TEXT DEFAULT ''"); } catch (Exception ignored) {}
                try { db.execSQL("ALTER TABLE favorites ADD COLUMN group_name TEXT DEFAULT ''"); } catch (Exception ignored) {}
                try { db.execSQL("ALTER TABLE favorites ADD COLUMN updated_at INTEGER DEFAULT 0"); } catch (Exception ignored) {}
                createWrong(db);
            }
            if (oldVersion < 5) createExcerpts(db);
            if (oldVersion < 6) createTemplates(db);
        }
    }
}