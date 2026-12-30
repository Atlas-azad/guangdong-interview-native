package com.guangdong.interview;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public final class Models {
    private Models() {}

    public static class Answer {
        public String analysis = "", approach = "", answer = "", tips = "";
    }

    public static class Question {
        public String id = "", source = "", province = "", category = "", title = "", duration = "", examType = "", material = "";
        public int year = 0;
        public Answer answer = new Answer();
        public List<String> referencePoints = new ArrayList<>();
    }

    public static class Dimension {
        public String key = "", name = "", group = "", comment = "";
        public int score = 0, maxScore = 0;
    }

    public static class Deduction {
        public String dimension = "", issue = "", evidence = "", impact = "";
    }

    public static class Evaluation {
        public int totalScore = 0, contentScore = 0, speechScore = 0;
        public List<Dimension> dimensions = new ArrayList<>();
        public List<String> hitPoints = new ArrayList<>();
        public List<String> missedPoints = new ArrayList<>();
        public List<Deduction> deductions = new ArrayList<>();
        public List<String> suggestions = new ArrayList<>();
        public String modelAnswer = "", examinerComment = "", timeComment = "", source = "local", notice = "";
        /** 非空且 voiceAnalyzed=true 表示 AI 确实听了本次作答录音，并据此改评了语音表达维度。 */
        public boolean voiceAnalyzed = false;
        public String voiceAnalysis = "";

        public JSONObject toJson() {
            try {
                JSONObject o = new JSONObject();
                o.put("totalScore", totalScore);
                o.put("contentScore", contentScore);
                o.put("speechScore", speechScore);
                JSONArray dims = new JSONArray();
                for (Dimension d : dimensions) {
                    JSONObject x = new JSONObject();
                    x.put("key", d.key).put("name", d.name).put("group", d.group).put("score", d.score).put("maxScore", d.maxScore).put("comment", d.comment);
                    dims.put(x);
                }
                o.put("dimensions", dims);
                o.put("hitPoints", new JSONArray(hitPoints));
                o.put("missedPoints", new JSONArray(missedPoints));
                JSONArray ded = new JSONArray();
                for (Deduction d : deductions) {
                    ded.put(new JSONObject().put("dimension", d.dimension).put("issue", d.issue).put("evidence", d.evidence).put("impact", d.impact));
                }
                o.put("deductions", ded);
                o.put("suggestions", new JSONArray(suggestions));
                o.put("modelAnswer", modelAnswer);
                o.put("examinerComment", examinerComment);
                o.put("timeComment", timeComment);
                o.put("source", source);
                o.put("notice", notice);
                o.put("voiceAnalyzed", voiceAnalyzed);
                o.put("voiceAnalysis", voiceAnalysis == null ? "" : voiceAnalysis);
                return o;
            } catch (Exception e) {
                return new JSONObject();
            }
        }

        public static Evaluation fromJson(String raw) {
            Evaluation e = new Evaluation();
            try {
                JSONObject o = new JSONObject(raw);
                e.totalScore = o.optInt("totalScore");
                e.contentScore = o.optInt("contentScore");
                e.speechScore = o.optInt("speechScore");
                e.modelAnswer = o.optString("modelAnswer");
                e.examinerComment = o.optString("examinerComment");
                e.timeComment = o.optString("timeComment");
                e.source = o.optString("source", "local");
                e.notice = o.optString("notice", "");
                e.voiceAnalyzed = o.optBoolean("voiceAnalyzed", false);
                e.voiceAnalysis = o.optString("voiceAnalysis", "");
                JSONArray dims = o.optJSONArray("dimensions");
                if (dims != null) for (int i = 0; i < dims.length(); i++) {
                    JSONObject x = dims.getJSONObject(i);
                    Dimension d = new Dimension();
                    d.key = x.optString("key"); d.name = x.optString("name"); d.group = x.optString("group");
                    d.score = x.optInt("score"); d.maxScore = x.optInt("maxScore"); d.comment = x.optString("comment");
                    e.dimensions.add(d);
                }
                e.hitPoints = stringList(o.optJSONArray("hitPoints"));
                e.missedPoints = stringList(o.optJSONArray("missedPoints"));
                e.suggestions = stringList(o.optJSONArray("suggestions"));
                JSONArray ded = o.optJSONArray("deductions");
                if (ded != null) for (int i = 0; i < ded.length(); i++) {
                    JSONObject x = ded.getJSONObject(i);
                    Deduction d = new Deduction();
                    d.dimension = x.optString("dimension"); d.issue = x.optString("issue");
                    d.evidence = x.optString("evidence"); d.impact = x.optString("impact");
                    e.deductions.add(d);
                }
            } catch (Exception ignored) {}
            return e;
        }
    }

    public static List<String> stringList(JSONArray a) {
        List<String> out = new ArrayList<>();
        if (a != null) for (int i = 0; i < a.length(); i++) {
            String s = a.optString(i, "").trim();
            if (!s.isEmpty()) out.add(s);
        }
        return out;
    }

    public static class Attempt {
        public long id = 0;
        public String questionId = "", title = "", category = "", source = "", mode = "single", transcript = "", sessionId = "";
        public int thinkingSec = 0, answerSec = 0, totalScore = 0, contentScore = 0, speechScore = 0;
        public long createdAt = 0;
        public Evaluation evaluation = new Evaluation();
    }

    public static class Excerpt {
        public long id = 0;
        public String questionId = "", questionTitle = "", source = "", section = "";
        public String text = "", note = "", group = "";
        public long createdAt = 0, updatedAt = 0;
    }

    public static class Template {
        public long id = 0;
        public String title = "", content = "";
        public long createdAt = 0, updatedAt = 0;
    }

    public static class WrongEntry {
        public Question question;
        public int wrongCount = 1, streak = 0;
        public String reason = "";
        public long createdAt = 0, updatedAt = 0;
    }

    public static class Stats {
        public int count = 0, avg = 0, best = 0, offlineQuestions = 0, learned = 0, totalSec = 0;
    }

    public static class CountOption {
        public String value;
        public String label;
        public int count;
        public CountOption(String value, String label, int count) {
            this.value = value; this.label = label; this.count = count;
        }
    }
}
