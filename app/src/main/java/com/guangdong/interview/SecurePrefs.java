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
    public boolean hasAiKey() { return !getApiKey().isEmpty(); }

    public void saveAi(String baseUrl, String apiKey, String model, String asrModel) {
        SharedPreferences.Editor e = sp.edit();
        e.putString("base_url", baseUrl.trim());
        e.putString("model", model.trim());
        e.putString("asr_model", asrModel.trim());
        if (apiKey.trim().isEmpty()) e.putString("api_key_cipher", "");
        else e.putString("api_key_cipher", encrypt(apiKey.trim()));
        e.apply();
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

    private static String encrypt(String plain) {
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, getKey());
            byte[] iv = c.getIV();
            byte[] enc = c.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            return Base64.encodeToString(iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(enc, Base64.NO_WRAP);
        } catch (Exception e) { return ""; }
    }

    private static String decrypt(String stored) throws Exception {
        String[] parts = stored.split(":", 2);
        if (parts.length != 2) return "";
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, getKey(), new GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)));
        return new String(c.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), StandardCharsets.UTF_8);
    }
}