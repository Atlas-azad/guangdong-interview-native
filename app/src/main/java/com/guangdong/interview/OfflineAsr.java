package com.guangdong.interview;

import android.app.DownloadManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;

/**
 * 离线语音转写模型管理（两档可选）：
 * - 标准版：Paraformer 轻量中文模型（约 78MB），速度快、占内存少；
 * - 高精度版：SenseVoice（约 229MB），识别更准、自动带标点，适合 5 分钟长作答；
 * - 词表随安装包内置；模型优先从 Azad 资料库直链下载，失败时自动切换 hf-mirror 备用源；
 * - 模型交给系统 DownloadManager 仅 Wi-Fi 下载，可随时删除；只保存在本机应用目录，音频和转写结果不上传。
 */
public final class OfflineAsr {
    private OfflineAsr() {}

    public static final int MODEL_STANDARD = 0;
    public static final int MODEL_HIGH = 1;
    public static final int MODEL_COUNT = 2;

    private static final String[] MODEL_NAMES = {
            "asr_paraformer_zh_small.int8.onnx",
            "asr_sensevoice_zh_en_ja_ko_yue.int8.onnx"
    };
    private static final long[] MODEL_BYTES = {81828675L, 239233841L};
    private static final long[] TOKENS_BYTES = {75352L, 315894L};
    private static final long[] MODEL_SIZE_MB = {78L, 229L};
    private static final String[] MODEL_SHA256 = {
            "3ef6c19369b912f7caf3cef8e545c5ccd1a33d9d7ec792a46668dc41c4b229ec",
            "c71f0ce00bec95b07744e116345e33d8cbbe08cef896382cf907bf4b51a2cd51"
    };
    private static final String[] TOKENS_ASSETS = {"asr/tokens.txt", "asr/tokens_sensevoice.txt"};
    private static final String[] TOKENS_FILES = {"tokens.txt", "tokens_sensevoice.txt"};
    // 主下载源：Azad 资料库直链（同文件已校验大小与 SHA-256）；备用源：hf-mirror。
    private static final String[] MODEL_URLS_PRIMARY = {
            "https://media.doubao.com/space/api/box/stream/download/all_by_mount_point/MQX8bxwLqovVldx3FE3cOITmnpk",
            "https://media.doubao.com/space/api/box/stream/download/all_by_mount_point/N0fQbnMHmo7tJjxAUQmcEKhUnhd"
    };
    private static final String[] MODEL_URLS_BACKUP = {
            "https://hf-mirror.com/csukuangfj/sherpa-onnx-paraformer-zh-small-2024-03-09/resolve/main/model.int8.onnx",
            "https://hf-mirror.com/csukuangfj/sherpa-onnx-sense-voice-zh-en-ja-ko-yue-2024-07-17/resolve/main/model.int8.onnx"
    };
    private static final String[] MODEL_TITLES = {"标准版", "高精度版"};
    private static final String[] MODEL_SUBTITLES = {"Paraformer 轻量 · 速度快", "SenseVoice · 更准、带标点"};
    private static final String[] MODEL_SUMMARIES = {
            "约 78MB，速度快、占内存少，适合大多数手机和日常练习",
            "约 229MB，识别更准、自动带标点，适合 5 分钟长作答和口音较重的情况；更占内存"
    };

    private static final String PREFS = "offline_asr_prefs";
    private static final String KEY_ACTIVE = "active_model";

    public static final int STATE_UNSUPPORTED = 0;
    public static final int STATE_NOT_INSTALLED = 1;
    public static final int STATE_QUEUED = 2;
    public static final int STATE_DOWNLOADING = 3;
    public static final int STATE_READY = 4;
    public static final int STATE_FAILED = 5;

    public static final class Status {
        public int state;
        public int percent = -1;
        public long bytes;
        public long total;
        public String message = "";
    }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String idKey(int model) {
        return model == MODEL_STANDARD ? "download_id" : "high_download_id";
    }

    private static String urlKey(int model) {
        return model == MODEL_STANDARD ? "url_index" : "high_url_index";
    }

    private static String verifiedKey(int model) {
        return model == MODEL_STANDARD ? "model_verified" : "high_model_verified";
    }

    public static boolean isDeviceSupported() {
        String[] abis = Build.SUPPORTED_ABIS;
        if (abis == null) return false;
        for (String abi : abis) {
            if ("arm64-v8a".equals(abi) || "armeabi-v7a".equals(abi)) return true;
        }
        return false;
    }

    public static int modelCount() { return MODEL_COUNT; }

    public static String modelTitle(int model) {
        return valid(model) ? MODEL_TITLES[model] : "";
    }

    public static String modelSubtitle(int model) {
        return valid(model) ? MODEL_SUBTITLES[model] : "";
    }

    public static String modelSummary(int model) {
        return valid(model) ? MODEL_SUMMARIES[model] : "";
    }

    public static long modelSizeMb(int model) {
        return valid(model) ? MODEL_SIZE_MB[model] : 0L;
    }

    public static String downloadLabel(int model) {
        return valid(model) ? "下载" + MODEL_TITLES[model] + "（约 " + MODEL_SIZE_MB[model] + "MB）" : "下载模型";
    }

    private static boolean valid(int model) {
        return model >= 0 && model < MODEL_COUNT;
    }

    /** 模型文件位于应用私有外部目录，无需存储权限，卸载时一并移除。 */
    public static File modelFile(Context c, int model) {
        if (!valid(model)) return null;
        File dir = c.getApplicationContext().getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
        if (dir == null) return null;
        return new File(dir, MODEL_NAMES[model]);
    }

    public static boolean isInstalled(Context c, int model) {
        if (!valid(model)) return false;
        File f = modelFile(c, model);
        return f != null && f.isFile() && f.length() == MODEL_BYTES[model];
    }

    public static int getActivePref(Context c) {
        int a = prefs(c).getInt(KEY_ACTIVE, -1);
        return valid(a) ? a : -1;
    }

    /** 当前实际用于转写的模型：优先用户选中的，不可用时自动回退到另一个已安装模型。 */
    public static int getReadyModel(Context c) {
        if (!isDeviceSupported()) return -1;
        int active = getActivePref(c);
        if (active >= 0 && isInstalled(c, active)) return active;
        if (isInstalled(c, MODEL_HIGH)) return MODEL_HIGH;
        if (isInstalled(c, MODEL_STANDARD)) return MODEL_STANDARD;
        return -1;
    }

    public static boolean isReady(Context c) {
        return getReadyModel(c) >= 0;
    }

    /** 只允许把已经安装好的模型设为当前使用。 */
    public static boolean setActiveModel(Context c, int model) {
        if (!valid(model) || !isInstalled(c, model)) return false;
        prefs(c).edit().putInt(KEY_ACTIVE, model).apply();
        return true;
    }

    public static boolean isVerified(Context c, int model) {
        return valid(model) && prefs(c).getBoolean(verifiedKey(model), false);
    }

    /** 首次使用前在后台校验完整 SHA-256；不通过则删除模型，避免损坏文件导致崩溃。 */
    public static boolean verifyModel(Context c, int model) {
        if (!valid(model)) return false;
        File f = modelFile(c, model);
        if (f == null || !f.isFile() || f.length() != MODEL_BYTES[model]) return false;
        if (prefs(c).getBoolean(verifiedKey(model), false)) return true;
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            try (InputStream in = new FileInputStream(f)) {
                byte[] buf = new byte[64 * 1024];
                int n;
                while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            }
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest()) sb.append(String.format("%02x", b));
            if (MODEL_SHA256[model].equalsIgnoreCase(sb.toString())) {
                prefs(c).edit().putBoolean(verifiedKey(model), true).apply();
                return true;
            }
        } catch (Exception ignored) {
        }
        f.delete();
        prefs(c).edit().putBoolean(verifiedKey(model), false).apply();
        return false;
    }

    /** 把随包词表复制到私有目录，供本地识别引擎读取。 */
    public static File ensureTokens(Context c, int model) throws IOException {
        if (!valid(model)) throw new IOException("未知的离线模型");
        File dir = new File(c.getApplicationContext().getFilesDir(), "asr");
        if (!dir.exists() && !dir.mkdirs()) throw new IOException("无法创建模型目录");
        File out = new File(dir, TOKENS_FILES[model]);
        if (out.isFile() && out.length() == TOKENS_BYTES[model]) return out;
        File tmp = new File(dir, TOKENS_FILES[model] + ".tmp");
        try (InputStream in = c.getAssets().open(TOKENS_ASSETS[model]); OutputStream os = new FileOutputStream(tmp)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) os.write(buf, 0, n);
            os.flush();
        }
        if (out.exists()) out.delete();
        if (!tmp.renameTo(out)) {
            tmp.delete();
            throw new IOException("无法写入词表文件");
        }
        return out;
    }

    public static Status status(Context c, int model) {
        Status st = new Status();
        if (!valid(model) || !isDeviceSupported()) {
            st.state = STATE_UNSUPPORTED;
            st.message = "当前设备架构暂不支持离线模型，可直接手动输入或使用云端 AI 转写";
            return st;
        }
        SharedPreferences sp = prefs(c);
        long id = sp.getLong(idKey(model), -1L);
        DownloadManager dm = (DownloadManager) c.getApplicationContext().getSystemService(Context.DOWNLOAD_SERVICE);
        Cursor cursor = null;
        boolean active = false;
        boolean failed = false;
        boolean successful = false;
        if (id >= 0 && dm != null) {
            try {
                cursor = dm.query(new DownloadManager.Query().setFilterById(id));
                if (cursor != null && cursor.moveToFirst()) {
                    int s = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                    st.bytes = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                    st.total = cursor.getLong(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                    if (s == DownloadManager.STATUS_RUNNING) {
                        active = true;
                        st.state = STATE_DOWNLOADING;
                        st.percent = st.total > 0 ? (int) Math.max(0, Math.min(100, st.bytes * 100 / st.total)) : -1;
                        st.message = "正在下载" + MODEL_TITLES[model] + "模型" + (st.percent >= 0 ? "（" + st.percent + "%）" : "") + "…";
                    } else if (s == DownloadManager.STATUS_PAUSED || s == DownloadManager.STATUS_PENDING) {
                        active = true;
                        st.state = STATE_QUEUED;
                        st.message = "已加入下载队列，连接 Wi-Fi 后会自动开始下载（约 " + MODEL_SIZE_MB[model] + "MB）";
                    } else if (s == DownloadManager.STATUS_FAILED) {
                        failed = true;
                        int reason = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON));
                        st.state = STATE_FAILED;
                        st.message = "下载失败：" + reasonText(reason);
                    } else if (s == DownloadManager.STATUS_SUCCESSFUL) {
                        successful = true;
                    }
                }
            } catch (Exception ignored) {
            } finally {
                if (cursor != null) cursor.close();
            }
        }
        File f = modelFile(c, model);
        if (!active && f != null && f.isFile() && f.length() == MODEL_BYTES[model]) {
            st.state = STATE_READY;
            st.percent = 100;
            st.bytes = MODEL_BYTES[model];
            st.total = MODEL_BYTES[model];
            st.message = "已安装（约 " + MODEL_SIZE_MB[model] + "MB），断网也能转写，随时可删除";
            return st;
        }
        if (active) return st;
        if (failed) return st;
        if (successful) {
            sp.edit().putBoolean(verifiedKey(model), false).apply();
            st.state = STATE_FAILED;
            st.message = "下载完成但文件不完整，请重试（会自动切换备用下载源）";
            return st;
        }
        if (id >= 0) sp.edit().remove(idKey(model)).apply();
        st.state = STATE_NOT_INSTALLED;
        st.message = "未安装：下载一次约 " + MODEL_SIZE_MB[model] + "MB，之后无需 API Key、断网也能转写";
        return st;
    }

    private static String reasonText(int reason) {
        switch (reason) {
            case DownloadManager.ERROR_INSUFFICIENT_SPACE: return "手机存储空间不足";
            case DownloadManager.ERROR_DEVICE_NOT_FOUND: return "存储设备不可用";
            case DownloadManager.ERROR_FILE_ALREADY_EXISTS: return "目标文件已存在";
            case DownloadManager.ERROR_CANNOT_RESUME: return "无法继续上次下载";
            case DownloadManager.ERROR_UNHANDLED_HTTP_CODE: return "下载源返回异常状态";
            case DownloadManager.ERROR_HTTP_DATA_ERROR: return "网络传输中断";
            case DownloadManager.ERROR_TOO_MANY_REDIRECTS: return "下载源跳转异常";
            case 1010: return "下载被系统暂停";
            case DownloadManager.ERROR_FILE_ERROR: return "写入文件失败";
            default: return "网络异常或下载源不可用，可点击重试";
        }
    }

    public static boolean startDownload(Context c, int model) {
        return startDownload(c, model, false);
    }

    public static boolean retryDownload(Context c, int model) {
        return startDownload(c, model, true);
    }

    private static boolean startDownload(Context c, int model, boolean toggleSource) {
        if (!valid(model) || !isDeviceSupported()) return false;
        Status cur = status(c, model);
        if (cur.state == STATE_READY || cur.state == STATE_QUEUED || cur.state == STATE_DOWNLOADING) return true;
        Context app = c.getApplicationContext();
        SharedPreferences sp = prefs(app);
        String idKey = idKey(model);
        String urlKey = urlKey(model);
        long oldId = sp.getLong(idKey, -1L);
        DownloadManager dmOld = (DownloadManager) app.getSystemService(Context.DOWNLOAD_SERVICE);
        if (oldId >= 0 && dmOld != null) {
            try { dmOld.remove(oldId); } catch (Exception ignored) {}
        }
        File dest = modelFile(app, model);
        if (dest == null) return false;
        File parent = dest.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();
        try {
            if (parent != null) {
                android.os.StatFs fs = new android.os.StatFs(parent.getAbsolutePath());
                long avail = fs.getAvailableBytes();
                if (avail > 0 && avail < MODEL_BYTES[model] + 20L * 1024 * 1024) return false;
            }
        } catch (Exception ignored) {}
        if (toggleSource) {
            int idx = sp.getInt(urlKey, 0);
            sp.edit().putInt(urlKey, idx == 0 ? 1 : 0).apply();
        }
        if (dest.exists() && !dest.delete()) return false;
        DownloadManager dm = (DownloadManager) app.getSystemService(Context.DOWNLOAD_SERVICE);
        if (dm == null) return false;
        int idx = sp.getInt(urlKey, 0);
        if (idx < 0 || idx > 1) idx = 0;
        String[] urls = idx == 0 ? MODEL_URLS_PRIMARY : MODEL_URLS_BACKUP;
        try {
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(urls[model]));
            req.setTitle("广东面试通离线语音包·" + MODEL_TITLES[model]);
            req.setDescription("约 " + MODEL_SIZE_MB[model] + "MB，仅 Wi-Fi 下载；不会上传任何录音或作答内容");
            req.setMimeType("application/octet-stream");
            req.setAllowedOverMetered(false);   // 只在 Wi-Fi 下下载
            req.setAllowedOverRoaming(false);
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_ONLY_COMPLETION);
            req.setDestinationInExternalFilesDir(app, Environment.DIRECTORY_DOWNLOADS, MODEL_NAMES[model]);
            long id = dm.enqueue(req);
            if (id < 0) return false;
            sp.edit().putLong(idKey, id).putBoolean(verifiedKey(model), false).putInt(KEY_ACTIVE, model).apply();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static void cancelDownload(Context c, int model) {
        if (!valid(model)) return;
        Context app = c.getApplicationContext();
        SharedPreferences sp = prefs(app);
        long id = sp.getLong(idKey(model), -1L);
        DownloadManager dm = (DownloadManager) app.getSystemService(Context.DOWNLOAD_SERVICE);
        if (id >= 0 && dm != null) {
            try { dm.remove(id); } catch (Exception ignored) {}
        }
        sp.edit().remove(idKey(model)).putBoolean(verifiedKey(model), false).apply();
        File f = modelFile(app, model);
        if (f != null && f.exists()) f.delete();
    }

    public static void deleteModel(Context c, int model) {
        if (!valid(model)) return;
        cancelDownload(c, model);
        try { OfflineAsrEngine.release(); } catch (Throwable ignored) {}
        File f = modelFile(c, model);
        if (f != null && f.exists()) f.delete();
        SharedPreferences.Editor ed = prefs(c).edit();
        ed.remove(verifiedKey(model));
        if (getActivePref(c) == model) ed.remove(KEY_ACTIVE);
        ed.apply();
    }
}