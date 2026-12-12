/*
 * Copyright 2026 PrathxmOp
 * https://github.com/PrathxmOp/Prathxm-Patches
 */

package app.prathxm.chess.extension.titles;

import android.util.Log;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import org.json.JSONObject;

import app.prathxm.chess.extension.Features;

public final class CustomTitlesExtension {
    private static final String TAG = "CustomTitlesExt";
    private static final String JSON_URL = "https://raw.githubusercontent.com/PrathxmOp/my-apis/refs/heads/main/chess.json";
    private static final Map<String, String> TITLE_OVERRIDES = new HashMap<>();
    private static final Map<String, String> ICON_OVERRIDES = new HashMap<>();
    private static volatile boolean initialized;

    private CustomTitlesExtension() {}

    public static void init() {
        if (initialized) return;
        initialized = true;
        new Thread(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(JSON_URL).openConnection();
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                conn.setRequestMethod("GET");
                if (conn.getResponseCode() == 200) {
                    StringBuilder sb = new StringBuilder();
                    try (BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                        String line;
                        while ((line = reader.readLine()) != null) sb.append(line);
                    }
                    JSONObject json = new JSONObject(sb.toString());
                    JSONObject titlesJson = json.has("titles") ? json.getJSONObject("titles") : json;
                    synchronized (TITLE_OVERRIDES) {
                        TITLE_OVERRIDES.clear();
                        Iterator<String> keys = titlesJson.keys();
                        while (keys.hasNext()) {
                            String key = keys.next();
                            String value = titlesJson.optString(key, "");
                            if (!value.isEmpty()) {
                                TITLE_OVERRIDES.put(key.toLowerCase().trim(), value.toUpperCase().trim());
                            }
                        }
                    }
                    JSONObject iconsJson = json.optJSONObject("icons");
                    if (iconsJson == null) iconsJson = json.optJSONObject("badges");
                    if (iconsJson == null) iconsJson = json.optJSONObject("membership");
                    synchronized (ICON_OVERRIDES) {
                        ICON_OVERRIDES.clear();
                        if (iconsJson != null) {
                            Iterator<String> keys = iconsJson.keys();
                            while (keys.hasNext()) {
                                String key = keys.next();
                                String value = iconsJson.optString(key, "");
                                if (!value.isEmpty()) {
                                    ICON_OVERRIDES.put(key.toLowerCase().trim(), value.toUpperCase().trim());
                                }
                            }
                        }
                    }
                    Log.i(TAG, "Loaded " + TITLE_OVERRIDES.size() + " custom titles and " + ICON_OVERRIDES.size() + " custom icons.");
                }
                conn.disconnect();
            } catch (Throwable t) {
                Log.e(TAG, "Fetch failed: " + t.getMessage());
            }
        }, "MorpheCustomTitles").start();
    }

    private static boolean active() {
        return !Features.customTitlesPatched() || Features.isEnabled(Features.CUSTOM_TITLES);
    }

    public static String getOverrideOrNull(String username) {
        if (!active() || username == null) return null;
        synchronized (TITLE_OVERRIDES) {
            return TITLE_OVERRIDES.get(username.toLowerCase().trim());
        }
    }

    public static String getOverride(String username, String defaultTitle) {
        String override = getOverrideOrNull(username);
        return override != null ? override : defaultTitle;
    }

    public static String getIconOverrideOrNull(String username) {
        if (!active() || username == null) return null;
        synchronized (ICON_OVERRIDES) {
            return ICON_OVERRIDES.get(username.toLowerCase().trim());
        }
    }

    public static Object overrideModelPremiumStatus(Object modelObj, Object original) {
        if (modelObj == null || original == null) return original;
        try {
            String username = extractUsername(modelObj);
            String iconCode = getIconOverrideOrNull(username);
            if (iconCode != null) {
                Object enumVal = findEnumByName(original.getClass(), iconCode);
                if (enumVal != null) return enumVal;
            }
        } catch (Throwable ignored) {}
        return original;
    }

    private static String extractUsername(Object obj) {
        if (obj == null) return null;
        String str = obj.toString();
        int index = str.indexOf("username=");
        if (index != -1) {
            int start = index + "username=".length();
            int endComma = str.indexOf(",", start);
            int endParen = str.indexOf(")", start);
            int end = (endComma != -1 && endParen != -1) ? Math.min(endComma, endParen) : Math.max(endComma, endParen);
            if (end != -1) {
                String u = str.substring(start, end).trim();
                if (!u.isEmpty() && !"null".equalsIgnoreCase(u)) return u;
            }
        }
        try {
            Method m = obj.getClass().getMethod("getUsername");
            Object val = m.invoke(obj);
            if (val instanceof String && !((String) val).isEmpty()) return (String) val;
        } catch (Throwable ignored) {}
        return null;
    }

    public static String overrideModelChessTitle(Object modelObj) {
        if (modelObj == null) return null;
        try {
            String username = extractUsername(modelObj);
            Field titleField = null;
            for (String name : new String[]{"chess_title", "chessTitle"}) {
                try {
                    titleField = modelObj.getClass().getDeclaredField(name);
                    break;
                } catch (NoSuchFieldException ignored) {}
            }
            if (titleField == null) {
                for (Field f : modelObj.getClass().getDeclaredFields()) {
                    if (f.getType() == String.class && f.getName().toLowerCase().contains("title")) {
                        titleField = f;
                        break;
                    }
                }
            }
            String defaultTitle = null;
            if (titleField != null) {
                titleField.setAccessible(true);
                Object v = titleField.get(modelObj);
                if (v instanceof String) defaultTitle = (String) v;
            }
            return getOverride(username, defaultTitle);
        } catch (Throwable t) {
            Log.e(TAG, "overrideModelChessTitle failed: " + t.getMessage());
            return null;
        }
    }

    public static Boolean overrideUserVerified(Object userData, Boolean original) {
        if (userData == null) return original;
        try {
            String username = extractUsername(userData);
            if (getOverrideOrNull(username) != null) return Boolean.TRUE;
        } catch (Throwable ignored) {}
        return original;
    }

    /** Called at the end of UsernameUiState / UserProfileHeader / AppUsernameUiState / AppUserProfileHeader <init>. */
    public static void overrideUiState(Object state) {
        if (state == null || !active()) return;
        try {
            String str = state.toString();
            String username = extractUsername(state);
            if (username == null) {
                // Fallback for obfuscated toString() if username= wasn't present: first non-empty field a
                try {
                    Field f = state.getClass().getDeclaredField("a");
                    f.setAccessible(true);
                    Object v = f.get(state);
                    if (v instanceof String) username = (String) v;
                } catch (Throwable ignored) {}
            }
            String override = getOverrideOrNull(username);
            String iconOverride = getIconOverrideOrNull(username);
            if (override == null && iconOverride == null) return;

            for (Field f : state.getClass().getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                String typeName = f.getType().getName();
                if (override != null && "com.chess.palette.compose.component.ChessTitle".equals(typeName)) {
                    Object enumVal = findPaletteChessTitle(f.getType(), override);
                    if (enumVal != null) {
                        f.setAccessible(true);
                        f.set(state, enumVal);
                    }
                } else if (override != null && "com.chess.entities.ChessTitle".equals(typeName)) {
                    Object enumVal = findEntitiesChessTitle(override);
                    if (enumVal != null) {
                        f.setAccessible(true);
                        f.set(state, enumVal);
                    }
                } else if (iconOverride != null && ("com.chess.palette.compose.component.PremiumStatus".equals(typeName)
                        || "com.chess.entities.PremiumStatus".equals(typeName))) {
                    Object enumVal = findEnumByName(f.getType(), iconOverride);
                    if (enumVal != null) {
                        f.setAccessible(true);
                        f.set(state, enumVal);
                    }
                } else if (override != null && f.getType() == String.class && str.contains("AppUserProfileHeader") && "f".equals(f.getName())) {
                    f.setAccessible(true);
                    f.set(state, override);
                } else if (override != null && f.getType() == boolean.class && (str.contains("UserProfileHeader") || str.contains("AppUserProfileHeader")) && "e".equals(f.getName())) {
                    // isVerified field on UserProfileHeader / AppUserProfileHeader
                    f.setAccessible(true);
                    f.setBoolean(state, true);
                }
            }
        } catch (Throwable t) {
            Log.e(TAG, "overrideUiState failed: " + t.getMessage());
        }
    }

    private static Object findPaletteChessTitle(Class<?> chessTitleClass, String code) {
        try {
            Object[] values = (Object[]) chessTitleClass.getMethod("values").invoke(null);
            if (values == null) return null;
            Field codeField = null;
            for (Field f : chessTitleClass.getDeclaredFields()) {
                if (!Modifier.isStatic(f.getModifiers()) && f.getType() == String.class) {
                    codeField = f;
                    break;
                }
            }
            if (codeField == null) return null;
            codeField.setAccessible(true);
            for (Object val : values) {
                if (code.equalsIgnoreCase((String) codeField.get(val))) return val;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static Object findEntitiesChessTitle(String code) {
        try {
            Class<?> cls = Class.forName("com.chess.entities.ChessTitle");
            Class<?> comp = Class.forName("com.chess.entities.ChessTitle$Companion");
            Object inst = cls.getField("Companion").get(null);
            return comp.getMethod("fromCode", String.class).invoke(inst, code);
        } catch (Throwable ignored) {}
        return null;
    }

    private static Object findEnumByName(Class<?> enumClass, String name) {
        try {
            Object[] constants = enumClass.getEnumConstants();
            if (constants == null) return null;
            for (Object c : constants) {
                if (c instanceof Enum && ((Enum<?>) c).name().equalsIgnoreCase(name)) {
                    return c;
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }
}
