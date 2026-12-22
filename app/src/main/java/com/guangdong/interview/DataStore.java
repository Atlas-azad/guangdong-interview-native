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
        Cursor c = db.getReadableDatabase().rawQuery("SELECT COUNT(*), COALESCE(AVG(total_score),0), COALESCE(MAX(total_score),0), COUNT(DISTINCT question_id), COALESCE(SUM(answer_sec),0) FROM records", null);
        if (c.moveToFirst()) {
            s.count = c.getInt(0); s.avg = Math.round(c.getFloat(1)); s.best = c.getInt(2);
            s.learned = c.getInt(3); s.totalSec = c.getInt(4);
        }
        c.close();
        return s;
    }

    public void clearHistory() { db.getWritableDatabase().delete("records", null, null); }
    public void closeDb() { db.close(); }

    private static class DBHelper extends SQLiteOpenHelper {
        DBHelper(Context c) { super(c, "local_interview.db", null, 2); }
        @Override public void onCreate(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE records (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "question_id TEXT NOT NULL, title TEXT NOT NULL, category TEXT, source TEXT," +
                    "mode TEXT NOT NULL DEFAULT 'single', transcript TEXT, session_id TEXT DEFAULT '', thinking_sec INTEGER DEFAULT 0," +
                    "answer_sec INTEGER DEFAULT 0, total_score INTEGER DEFAULT 0, content_score INTEGER DEFAULT 0," +
                    "speech_score INTEGER DEFAULT 0, eval_json TEXT, created_at INTEGER NOT NULL)");
            db.execSQL("CREATE INDEX idx_records_created ON records(created_at DESC)");
        }
        @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
            if (oldVersion < 2) {
                try { db.execSQL("ALTER TABLE records ADD COLUMN session_id TEXT DEFAULT ''"); } catch (Exception ignored) {}
            }
        }
    }
}