package com.guangdong.interview;

import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** 只负责向用户自己配置的 OpenAI 兼容服务发起 HTTPS 请求，不经过开发者服务器。 */
public final class AiClient {
    private AiClient() {}

    public static String normalizeBase(String raw) {
        String s = raw == null ? "" : raw.trim();
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        if (s.endsWith("/chat/completions")) s = s.substring(0, s.length() - "/chat/completions".length());
        if (s.endsWith("/audio/transcriptions")) s = s.substring(0, s.length() - "/audio/transcriptions".length());
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        try {
            java.net.URI u = java.net.URI.create(s);
            if (u.getPath() == null || u.getPath().isEmpty() || "/".equals(u.getPath())) s = s + "/v1";
        } catch (Exception ignored) {}
        return s;
    }

    public static boolean isSecureUrl(String raw) {
        try {
            java.net.URI u = java.net.URI.create(normalizeBase(raw));
            if (!"https".equalsIgnoreCase(u.getScheme()) || u.getHost() == null || u.getHost().isEmpty()) return false;
            return u.getUserInfo() == null && u.getQuery() == null && u.getFragment() == null;
        } catch (Exception e) { return false; }
    }

    public static String chat(String baseUrl, String apiKey, String model, String system, String user, int maxTokens) throws IOException {
        String endpoint = normalizeBase(baseUrl) + "/chat/completions";
        JSONObject body = new JSONObject();
        try {
            body.put("model", model);
            JSONArray messages = new JSONArray();
            messages.put(new JSONObject().put("role", "system").put("content", system));
            messages.put(new JSONObject().put("role", "user").put("content", user));
            body.put("messages", messages);
            body.put("temperature", 0.3);
            body.put("max_tokens", maxTokens);
            body.put("stream", false);
        } catch (Exception e) { throw new IOException("请求参数错误"); }
        HttpURLConnection conn = open(endpoint, apiKey, "application/json; charset=utf-8");
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        try (DataOutputStream out = new DataOutputStream(conn.getOutputStream())) {
            out.write(body.toString().getBytes(StandardCharsets.UTF_8));
            out.flush();
        }
        String response = readResponse(conn);
        try {
            JSONObject root = new JSONObject(response);
            JSONArray choices = root.optJSONArray("choices");
            if (choices == null || choices.length() == 0) throw new IOException("模型未返回内容");
            return choices.getJSONObject(0).optJSONObject("message").optString("content", "");
        } catch (IOException e) { throw e; } catch (Exception e) { throw new IOException("模型响应无法解析"); }
    }

    /**
     * 把本题录音以 base64 data URL 发给支持音频输入的多模态模型（如硅基流动 Qwen3-Omni）。
     * 采用流式写出 base64，避免 5 分钟录音在内存里生成超大字符串。
     */
    public static String chatAudio(String baseUrl, String apiKey, String model, String system, String userText,
                                   File audio, int maxTokens) throws IOException {
        if (audio == null || !audio.exists() || audio.length() <= 44) throw new IOException("没有可用的作答录音");
        String endpoint = normalizeBase(baseUrl) + "/chat/completions";
        HttpURLConnection conn = open(endpoint, apiKey, "application/json; charset=utf-8");
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setReadTimeout(150000);
        String prefix = "{\"model\":" + JSONObject.quote(model)
                + ",\"messages\":[{\"role\":\"system\",\"content\":" + JSONObject.quote(system)
                + "},{\"role\":\"user\",\"content\":[{\"type\":\"audio_url\",\"audio_url\":{\"url\":\"data:audio/wav;base64,";
        String suffix = "\"}},{\"type\":\"text\",\"text\":" + JSONObject.quote(userText)
                + "}]}],\"temperature\":0.2,\"max_tokens\":" + maxTokens + ",\"stream\":false}";
        try (OutputStream out = conn.getOutputStream()) {
            out.write(prefix.getBytes(StandardCharsets.UTF_8));
            byte[] buf = new byte[12288]; // 3 的倍数，分块 base64 不产生中间填充
            try (FileInputStream in = new FileInputStream(audio)) {
                int n;
                while ((n = in.read(buf)) > 0) {
                    byte[] enc = Base64.encodeToString(buf, 0, n, Base64.NO_WRAP).getBytes(StandardCharsets.US_ASCII);
                    out.write(enc);
                }
            }
            out.write(suffix.getBytes(StandardCharsets.UTF_8));
            out.flush();
        }
        String response = readResponse(conn);
        try {
            JSONObject root = new JSONObject(response);
            JSONArray choices = root.optJSONArray("choices");
            if (choices == null || choices.length() == 0) throw new IOException("模型未返回内容");
            return choices.getJSONObject(0).optJSONObject("message").optString("content", "");
        } catch (IOException e) { throw e; } catch (Exception e) { throw new IOException("模型响应无法解析"); }
    }

    public static String transcribe(File file, String baseUrl, String apiKey, String asrModel) throws IOException {
        String endpoint = normalizeBase(baseUrl) + "/audio/transcriptions";
        String boundary = "----InterviewLocal" + System.currentTimeMillis();
        HttpURLConnection conn = open(endpoint, apiKey, "multipart/form-data; boundary=" + boundary);
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        try (DataOutputStream out = new DataOutputStream(conn.getOutputStream())) {
            out.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"model\"\r\n\r\n" + asrModel + "\r\n").getBytes(StandardCharsets.UTF_8));
            out.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"answer.wav\"\r\nContent-Type: audio/wav\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            try (FileInputStream in = new FileInputStream(file)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            }
            out.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
            out.flush();
        }
        String response = readResponse(conn);
        try { return new JSONObject(response).optString("text", "").trim(); }
        catch (Exception e) { throw new IOException("转写结果无法解析"); }
    }

    private static HttpURLConnection open(String endpoint, String apiKey, String contentType) throws IOException {
        if (!isSecureUrl(endpoint)) throw new IOException("仅支持 HTTPS 接口");
        HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
        conn.setInstanceFollowRedirects(false); // 禁止自动跳转，避免把 API Key 转发到其他地址
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(90000);
        conn.setRequestProperty("Authorization", "Bearer " + apiKey);
        conn.setRequestProperty("Content-Type", contentType);
        conn.setRequestProperty("Accept", "application/json");
        return conn;
    }

    private static final int MAX_RESPONSE_CHARS = 1024 * 1024; // 1MB 上限，防止异常响应耗尽内存

    private static String streamText(InputStream is) throws IOException {
        BufferedReader r = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        char[] buf = new char[4096]; int n;
        while ((n = r.read(buf)) > 0) {
            if (sb.length() + n > MAX_RESPONSE_CHARS) throw new IOException("服务响应内容过大");
            sb.append(buf, 0, n);
        }
        return sb.toString();
    }

    private static String readResponse(HttpURLConnection conn) throws IOException {
        int code;
        try { code = conn.getResponseCode(); }
        catch (IOException e) { conn.disconnect(); throw e; }
        InputStream is = null;
        try {
            is = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
            String body = is == null ? "" : streamText(is);
            if (code < 200 || code >= 300) {
                String brief = body.replaceAll("\\s+", " ");
                if (brief.length() > 160) brief = brief.substring(0, 160);
                throw new IOException("服务返回 " + code + (brief.isEmpty() ? "" : "：" + brief));
            }
            return body;
        } finally {
            if (is != null) { try { is.close(); } catch (Exception ignored) {} }
            conn.disconnect();
        }
    }
}
