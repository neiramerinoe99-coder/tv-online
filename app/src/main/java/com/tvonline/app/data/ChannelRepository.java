package com.tvonline.app.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.tvonline.app.model.AppConfig;
import com.tvonline.app.model.Channel;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChannelRepository {

    public static final String REMOTE_JSON_URL =
            "https://raw.githubusercontent.com/neiramerinoe99-coder/tv-online/main/channels.json";

    public interface Callback {
        void onResult(AppConfig config, boolean fromRemote);
    }

    private final Context context;
    private final PrefsManager prefs;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public ChannelRepository(Context context, PrefsManager prefs) {
        this.context = context.getApplicationContext();
        this.prefs = prefs;
    }

    public void loadConfig(Callback callback) {
        executor.execute(() -> {
            // 1. Pintado instantáneo desde caché o assets locales
            String localJson = prefs.getCachedJson();
            if (localJson == null || localJson.isEmpty()) {
                localJson = loadAssetJson();
            }
            AppConfig localConfig = parseConfig(localJson);
            mainHandler.post(() -> callback.onResult(localConfig, false));

            // 2. Descarga remota en segundo plano desde GitHub
            String remoteJson = fetchRemoteJson();
            if (remoteJson != null && !remoteJson.isEmpty()) {
                AppConfig remoteConfig = parseConfig(remoteJson);
                if (!remoteConfig.channels.isEmpty()) {
                    prefs.saveCachedJson(remoteJson);
                    mainHandler.post(() -> callback.onResult(remoteConfig, true));
                }
            }
        });
    }

    private String fetchRemoteJson() {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(REMOTE_JSON_URL + "?t=" + System.currentTimeMillis());
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(6000);
            conn.setRequestMethod("GET");
            conn.setUseCaches(false);
            conn.setRequestProperty("Cache-Control", "no-cache");

            if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                return readStream(conn.getInputStream());
            }
        } catch (Exception ignored) {
        } finally {
            if (conn != null) conn.disconnect();
        }
        return null;
    }

    private String loadAssetJson() {
        try (InputStream is = context.getAssets().open("channels.json")) {
            return readStream(is);
        } catch (Exception e) {
            return "{}";
        }
    }

    private String readStream(InputStream is) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    private AppConfig parseConfig(String rawJson) {
        AppConfig config = new AppConfig();
        if (rawJson == null || rawJson.isEmpty()) return config;

        try {
            JSONObject root = new JSONObject(rawJson);
            config.scriptUrl = root.optString("script_url", config.scriptUrl);
            config.baseOrigin = root.optString("base_origin", config.baseOrigin);

            JSONArray blocked = root.optJSONArray("blocked_domains");
            if (blocked != null) {
                for (int i = 0; i < blocked.length(); i++) {
                    config.blockedDomains.add(blocked.optString(i));
                }
            }

            JSONArray channelsArr = root.optJSONArray("channels");
            if (channelsArr != null) {
                for (int i = 0; i < channelsArr.length(); i++) {
                    JSONObject obj = channelsArr.getJSONObject(i);
                    Channel ch = new Channel();
                    ch.id = obj.optString("id");
                    ch.name = obj.optString("name");
                    ch.category = obj.optString("category", "General");
                    ch.logo = obj.optString("logo", "");

                    JSONArray serversArr = obj.optJSONArray("servers");
                    if (serversArr != null && serversArr.length() > 0) {
                        for (int j = 0; j < serversArr.length(); j++) {
                            JSONObject s = serversArr.getJSONObject(j);
                            ch.servers.add(new Channel.ServerOption(
                                    s.optString("label", "Opción " + (j + 1)),
                                    s.optString("embed_id", ch.id)
                            ));
                        }
                    } else {
                        ch.servers.add(new Channel.ServerOption("Opción 1", ch.id));
                    }
                    config.channels.add(ch);
                }
            }
        } catch (Exception ignored) {
        }
        return config;
    }
}
