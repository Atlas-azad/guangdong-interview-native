package com.guangdong.interview;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public final class SecurePrefs {
    private static final String PREFS = "local_secure_settings";
    private static final String KEY_ALIAS = "guangdong_interview_local_aes";
    private final SharedPreferences sp;

    public SecurePrefs(Context c) { sp = c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

    public String getBaseUrl() { return sp.getString("base_url", "https://api.siliconflow.cn/v1"); }
    public String getModel() { return sp.getString("model", "Qwen/Qwen2.5-72B-Instruct"); }
    public String getAsrModel() { return sp.getString("asr_model", "FunAudioLLM/SenseVoiceSmall"); }
    public boolean hasAsrModel() { return !getAsrModel().trim().isEmpty(); }
    /** 可选的 AI 语音表现分析模型；留空表示不做录音语音分析。 */
    public String getVoiceModel() { return sp.getString("voice_model", ""); }
    public boolean hasVoiceModel() { return !getVoiceModel().trim().isEmpty(); }
    public boolean hasAiKey() { return !getApiKey().isEmpty(); }

    /** AI 评分是否由用户显式开启；新安装和升级用户默认关闭，未保存 Key 时始终为 false。 */
    public boolean isAiEnabled() {
        if (!hasAiKey()) return false;
        return sp.getBoolean("ai_enabled", false);
    }

    public void setAiEnabled(boolean enabled) {
        sp.edit().putBoolean("ai_enabled", enabled && hasAiKey()).apply();
    }

    /** 保存配置；系统 Keystore 加密失败时返回 false，不写入空密文。 */
    public boolean saveAi(String baseUrl, String apiKey, String model, String asrModel) {
        return saveAi(baseUrl, apiKey, model, asrModel, getVoiceModel());
    }

    public boolean saveAi(String baseUrl, String apiKey, String model, String asrModel, String voiceModel) {
        String key = apiKey == null ? "" : apiKey.trim();
        String cipher = "";
        if (!key.isEmpty()) {
            try { cipher = encrypt(key); } catch (Exception e) { return false; }
            if (cipher == null || cipher.isEmpty()) return false;
        }
        SharedPreferences.Editor e = sp.edit();
        e.putString("base_url", baseUrl == null ? "" : baseUrl.trim());
        e.putString("model", model == null ? "" : model.trim());
        e.putString("asr_model", asrModel == null ? "" : asrModel.trim());
        e.putString("voice_model", voiceModel == null ? "" : voiceModel.trim());
        e.putString("api_key_cipher", cipher);
        if (key.isEmpty()) e.putBoolean("ai_enabled", false);
        e.apply();
        return true;
    }

    public String getApiKey() {
        String cipher = sp.getString("api_key_cipher", "");
        if (cipher.isEmpty()) return "";
        try { return decrypt(cipher); } catch (Exception e) { return ""; }
    }

    public boolean isPrivacyAccepted() { return sp.getBoolean("privacy_accepted", false); }
    public void setPrivacyAccepted(boolean accepted) { sp.edit().putBoolean("privacy_accepted", accepted).apply(); }

    private static SecretKey getKey() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(KEY_ALIAS)) return (SecretKey) ks.getKey(KEY_ALIAS, null);
        KeyGenerator kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build();
        kg.init(spec);
        return kg.generateKey();
    }

    private static String encrypt(String plain) throws Exception {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, getKey());
        byte[] iv = c.getIV();
        byte[] enc = c.doFinal(plain.getBytes(StandardCharsets.UTF_8));
        return Base64.encodeToString(iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(enc, Base64.NO_WRAP);
    }

    private static String decrypt(String stored) throws Exception {
        String[] parts = stored.split(":", 2);
        if (parts.length != 2) return "";
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, getKey(), new GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)));
        return new String(c.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), StandardCharsets.UTF_8);
    }
}
