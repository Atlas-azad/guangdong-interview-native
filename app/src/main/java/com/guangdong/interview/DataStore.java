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
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public final class DataStore {
    private static DataStore instance; private final Context context; private final List<Models.Question> questions = new ArrayList<>(); private final Map<String, Models.Question> byId = new LinkedHashMap<>(); private final DBHelper db; private boolean loaded = false;
    private DataStore(Context c) { context = c.getApplicationContext(); db = new DBHelper(context); }
    public static synchronized DataStore get(Context c) { if (instance == null) instance = new DataStore(c); return instance; }
    public synchronized void load() {
        if (loaded) return;
        try { BufferedReader r = new BufferedReader(new InputStreamReader(context.getAssets().open("questions.json"), StandardCharsets.UTF_8)); StringBuilder sb = new StringBuilder(); char[] buf = new char[8192]; int n; while ((n = r.read(buf)) > 0) sb.append(buf, 0, n); r.close(); JSONArray arr = new JSONArray(sb.toString());
            for (int i = 0; i < arr.length(); i++) { JSONObject o = arr.getJSONObject(i); Models.Question q = new Models.Question(); q.id = o.optString("id"); q.source = o.optString("source"); q.province = o.optString("province"); q.year = o.optInt("year"); q.category = o.optString("category"); q.title = o.optString("title"); q.duration = o.optString("duration"); q.examType = o.optString("exam_type"); q.material = o.optString("material"); JSONObject a = o.optJSONObject("answer"); if (a != null) { q.answer.analysis = a.optString("analysis"); q.answer.approach = a.optString("approach"); q.answer.answer = a.optString("answer"); q.answer.tips = a.optString("tips"); } q.referencePoints = Models.stringList(o.optJSONArray("referencePoints")); questions.add(q); byId.put(q.id, q); }
        } catch (Exception ignored) {} loaded = true;
    }
    public int questionCount() { load(); return questions.size(); }
    public List<Models.Question> allQuestions() { load(); return questions; }
    public Models.Question question(String id) { load(); return byId.get(id); }
    public List<String> examTypes() { load(); Set<String> set = new LinkedHashSet<>(); for (Models.Question q : questions) if (q.examType != null && !q.examType.isEmpty()) set.add(q.examType); return new ArrayList<>(set); }
    public List<String> categories() { load(); Set<String> set = new LinkedHashSet<>(); for (Models.Question q : questions) if (q.category != null && !q.category.isEmpty()) set.add(q.category); return new ArrayList<>(set); }
    public List<Models.Question> search(String rawQuery, String examType, String category, int limit) {
        load(); String query = rawQuery == null ? "" : rawQuery.trim().toLowerCase(Locale.ROOT); String[] tokens = query.isEmpty() ? new String[0] : query.split("\\s+"); List<Models.Question> out = new ArrayList<>();
        for (Models.Question q : questions) { if (examType != null && !examType.isEmpty() && !examType.equals(q.examType)) continue; if (category != null && !category.isEmpty() && !category.equals(q.category)) continue; if (tokens.length > 0) { String hay = (q.title + " " + q.material + " " + q.category + " " + q.source + " " + q.year + " " + q.examType).toLowerCase(Locale.ROOT); boolean ok = true; for (String t : tokens) if (!hay.contains(t)) { ok = false; break; } if (!ok) continue; } out.add(q); if (out.size() >= limit) break; }
        return out;
    }
    public List<Models.Question> random(int count) { load(); List<Models.Question> copy = new ArrayList<>(questions); Collections.shuffle(copy, new Random()); return copy.subList(0, Math.min(count, copy.size())); }
    public List<Models.Question> recommended(int count) { load(); List<Models.Question> out = new ArrayList<>(); for (int i = questions.size() - 1; i >= 0 && out.size() < count; i--) { Models.Question q = questions.get(i); if ("广东".equals(q.province) && q.year >= 2022) out.add(q); } return out; }
    public long saveAttempt(Models.Attempt a) { ContentValues v = new ContentValues(); v.put("question_id", a.questionId); v.put("title", a.title); v.put("category", a.category); v.put("source", a.source); v.put("mode", a.mode); v.put("transcript", a.transcript); v.put("thinking_sec", a.thinkingSec); v.put("answer_sec", a.answerSec); v.put("total_score", a.totalScore); v.put("content_score", a.contentScore); v.put("speech_score", a.speechScore); v.put("eval_json", a.evaluation.toJson().toString()); v.put("created_at", a.createdAt); a.id = db.getWritableDatabase().insert("records", null, v); return a.id; }
    public List<Models.Attempt> attempts(int limit) { List<Models.Attempt> out = new ArrayList<>(); Cursor c = db.getReadableDatabase().query("records", null, null, null, null, null, "created_at DESC", String.valueOf(limit)); while (c.moveToNext()) out.add(readAttempt(c)); c.close(); return out; }
    public Models.Attempt attempt(long id) { Cursor c = db.getReadableDatabase().query("records", null, "id=?", new String[]{String.valueOf(id)}, null, null, null, "1"); Models.Attempt a = c.moveToFirst() ? readAttempt(c) : null; c.close(); return a; }
    private Models.Attempt readAttempt(Cursor c) { Models.Attempt a = new Models.Attempt(); a.id = c.getLong(c.getColumnIndexOrThrow("id")); a.questionId = c.getString(c.getColumnIndexOrThrow("question_id")); a.title = c.getString(c.getColumnIndexOrThrow("title")); a.category = c.getString(c.getColumnIndexOrThrow("category")); a.source = c.getString(c.getColumnIndexOrThrow("source")); a.mode = c.getString(c.getColumnIndexOrThrow("mode")); a.transcript = c.getString(c.getColumnIndexOrThrow("transcript")); a.thinkingSec = c.getInt(c.getColumnIndexOrThrow("thinking_sec")); a.answerSec = c.getInt(c.getColumnIndexOrThrow("answer_sec")); a.totalScore = c.getInt(c.getColumnIndexOrThrow("total_score")); a.contentScore = c.getInt(c.getColumnIndexOrThrow("content_score")); a.speechScore = c.getInt(c.getColumnIndexOrThrow("speech_score")); a.createdAt = c.getLong(c.getColumnIndexOrThrow("created_at")); a.evaluation = Models.Evaluation.fromJson(c.getString(c.getColumnIndexOrThrow("eval_json"))); return a; }
    public Models.Stats stats() { Models.Stats s = new Models.Stats(); s.offlineQuestions = questionCount(); Cursor c = db.getReadableDatabase().rawQuery("SELECT COUNT(*), COALESCE(AVG(total_score),0), COALESCE(MAX(total_score),0) FROM records", null); if (c.moveToFirst()) { s.count = c.getInt(0); s.avg = Math.round(c.getFloat(1)); s.best = c.getInt(2); } c.close(); return s; }
    public void clearHistory() { db.getWritableDatabase().delete("records", null, null); }
    private static class DBHelper extends SQLiteOpenHelper {
        DBHelper(Context c) { super(c, "local_interview.db", null, 1); }
        @Override public void onCreate(SQLiteDatabase db) { db.execSQL("CREATE TABLE records (id INTEGER PRIMARY KEY AUTOINCREMENT, question_id TEXT NOT NULL, title TEXT NOT NULL, category TEXT, source TEXT, mode TEXT NOT NULL DEFAULT 'single', transcript TEXT, thinking_sec INTEGER DEFAULT 0, answer_sec INTEGER DEFAULT 0, total_score INTEGER DEFAULT 0, content_score INTEGER DEFAULT 0, speech_score INTEGER DEFAULT 0, eval_json TEXT, created_at INTEGER NOT NULL)"); db.execSQL("CREATE INDEX idx_records_created ON records(created_at DESC)"); }
        @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {}
    }
}
