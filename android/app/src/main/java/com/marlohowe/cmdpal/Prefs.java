package com.marlohowe.cmdpal;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class Prefs {
    private static final String FILE = "cmd_pal";
    private static final String FAVORITES = "favorites";
    private static final String RECENTS = "recents";
    private static final String SHORTCUTS = "shortcuts";
    private static final String LIGHT_THEME = "light_theme";
    private static final String COMPACT_OVERLAY = "compact_overlay";
    private static final String OVERLAY_SCALE = "overlay_scale";
    private static final String OVERLAY_OPACITY = "overlay_opacity";
    private static final String SEARCH_PROVIDER = "search_provider";

    private Prefs() {
    }

    private static SharedPreferences get(Context context) {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    static Set<String> favorites(Context context) {
        return new HashSet<>(get(context).getStringSet(FAVORITES, Collections.emptySet()));
    }

    static void setFavorite(Context context, String packageName, boolean favorite) {
        Set<String> values = favorites(context);
        if (favorite) {
            values.add(packageName);
        } else {
            values.remove(packageName);
        }
        get(context).edit().putStringSet(FAVORITES, values).apply();
    }

    static List<String> recents(Context context) {
        String value = get(context).getString(RECENTS, "");
        List<String> result = new ArrayList<>();
        if (!value.isEmpty()) {
            Collections.addAll(result, value.split("\n"));
        }
        return result;
    }

    static void addRecent(Context context, String packageName) {
        List<String> values = recents(context);
        values.remove(packageName);
        values.add(0, packageName);
        if (values.size() > 12) {
            values = new ArrayList<>(values.subList(0, 12));
        }
        get(context).edit().putString(RECENTS, String.join("\n", values)).apply();
    }

    static void clearRecents(Context context) {
        get(context).edit().remove(RECENTS).apply();
    }

    static void clearFavorites(Context context) {
        get(context).edit().remove(FAVORITES).apply();
    }

    static boolean lightTheme(Context context) {
        return get(context).getBoolean(LIGHT_THEME, false);
    }

    static void setLightTheme(Context context, boolean light) {
        get(context).edit().putBoolean(LIGHT_THEME, light).apply();
    }

    static boolean compactOverlay(Context context) {
        return get(context).getBoolean(COMPACT_OVERLAY, true);
    }

    static void setCompactOverlay(Context context, boolean compact) {
        get(context).edit().putBoolean(COMPACT_OVERLAY, compact).apply();
    }

    static int overlayScale(Context context) {
        return clamp(get(context).getInt(OVERLAY_SCALE, 85), 65, 120);
    }

    static void setOverlayScale(Context context, int scale) {
        get(context).edit().putInt(OVERLAY_SCALE, clamp(scale, 65, 120)).apply();
    }

    static int overlayOpacity(Context context) {
        return clamp(get(context).getInt(OVERLAY_OPACITY, 85), 35, 100);
    }

    static void setOverlayOpacity(Context context, int opacity) {
        get(context).edit().putInt(OVERLAY_OPACITY, clamp(opacity, 35, 100)).apply();
    }

    static String searchProvider(Context context) {
        String provider = get(context).getString(SEARCH_PROVIDER, "google");
        return isSearchProvider(provider) ? provider : "google";
    }

    static void setSearchProvider(Context context, String provider) {
        if (!isSearchProvider(provider)) {
            throw new IllegalArgumentException("Unsupported search provider");
        }
        get(context).edit().putString(SEARCH_PROVIDER, provider).apply();
    }

    static String searchUrl(Context context, String query) {
        String baseUrl;
        switch (searchProvider(context)) {
            case "duckduckgo":
                baseUrl = "https://duckduckgo.com/?q=";
                break;
            case "bing":
                baseUrl = "https://www.bing.com/search?q=";
                break;
            default:
                baseUrl = "https://www.google.com/search?q=";
        }
        return baseUrl + android.net.Uri.encode(query);
    }

    static boolean requiresOverlayRerender(String key) {
        return LIGHT_THEME.equals(key) || COMPACT_OVERLAY.equals(key)
                || OVERLAY_SCALE.equals(key) || OVERLAY_OPACITY.equals(key);
    }

    static List<WebShortcut> shortcuts(Context context) {
        String json = get(context).getString(SHORTCUTS, "[]");
        List<WebShortcut> result = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject item = array.getJSONObject(i);
                result.add(new WebShortcut(item.getString("label"), item.getString("url")));
            }
        } catch (JSONException exception) {
            return result;
        }
        return result;
    }

    static void saveShortcuts(Context context, List<WebShortcut> shortcuts) {
        JSONArray array = new JSONArray();
        for (WebShortcut shortcut : shortcuts) {
            JSONObject item = new JSONObject();
            try {
                item.put("label", shortcut.label);
                item.put("url", shortcut.url);
            } catch (JSONException exception) {
                throw new IllegalStateException("Could not save web shortcut", exception);
            }
            array.put(item);
        }
        get(context).edit().putString(SHORTCUTS, array.toString()).apply();
    }

    private static boolean isSearchProvider(String provider) {
        return "google".equals(provider) || "duckduckgo".equals(provider)
                || "bing".equals(provider);
    }

    private static int clamp(int value, int minimum, int maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

}
