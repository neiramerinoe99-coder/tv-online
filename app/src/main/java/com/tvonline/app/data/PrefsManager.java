package com.tvonline.app.data;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

public class PrefsManager {
    private static final String PREF_NAME = "tv_online_prefs";
    private static final String KEY_FAVORITES = "favorites";
    private static final String KEY_LAST_CHANNEL = "last_channel_id";
    private static final String KEY_CACHED_JSON = "cached_channels_json";

    private final SharedPreferences prefs;

    public PrefsManager(Context context) {
        this.prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public Set<String> getFavorites() {
        return new HashSet<>(prefs.getStringSet(KEY_FAVORITES, new HashSet<>()));
    }

    public boolean isFavorite(String channelId) {
        return getFavorites().contains(channelId);
    }

    public boolean toggleFavorite(String channelId) {
        Set<String> favs = getFavorites();
        boolean added;
        if (favs.contains(channelId)) {
            favs.remove(channelId);
            added = false;
        } else {
            favs.add(channelId);
            added = true;
        }
        prefs.edit().putStringSet(KEY_FAVORITES, favs).apply();
        return added;
    }

    public void setLastChannelId(String channelId) {
        prefs.edit().putString(KEY_LAST_CHANNEL, channelId).apply();
    }

    public String getLastChannelId() {
        return prefs.getString(KEY_LAST_CHANNEL, null);
    }

    public void saveCachedJson(String json) {
        prefs.edit().putString(KEY_CACHED_JSON, json).apply();
    }

    public String getCachedJson() {
        return prefs.getString(KEY_CACHED_JSON, null);
    }
}
