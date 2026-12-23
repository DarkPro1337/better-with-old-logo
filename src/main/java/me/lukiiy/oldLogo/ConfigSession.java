package me.lukiiy.oldLogo;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Predicate;

public final class ConfigSession {
    public static final char DEFAULT_MATERIAL_CHAR = '*';
    public static final String DEFAULT_MATERIAL = "1";
    public static final boolean DEFAULT_ANIMATION = true;
    public static final double DEFAULT_ANIMATION_SPEED = 1.0;
    public static final boolean DEFAULT_SHADOW = true;
    public static final boolean DEFAULT_INVERTED = true;
    public static final float[] DEFAULT_ROTATION = {15f, 0f, 0f};
    public static final boolean DEFAULT_SCROLLING = false;
    public static final double DEFAULT_SCROLLING_SPEED = 0.1;
    public static final boolean DEFAULT_ONLY_TITLE = false;
    public static final String DEFAULT_MODE = LogoMode.DEFAULT_MODE.id();
    public static final String[] DEFAULT_LOGO = {
            " *   * * *   * *** *** *** *** *** *** ",
            " ** ** * **  * *   *   * * * * *    *  ",
            " * * * * * * * **  *   **  *** **   *  ",
            " *   * * *  ** *   *   * * * * *    *  ",
            " *   * * *   * *** *** * * * * *    *  "
    };

    public static final double ANIMATION_SPEED_MIN = 0.1;
    public static final double ANIMATION_SPEED_MAX = 4.0;
    public static final double SCROLL_SPEED_MIN = 0.0;
    public static final double SCROLL_SPEED_MAX = 1.0;
    public static final double ROTATION_MIN = -180.0;
    public static final double ROTATION_MAX = 180.0;

    public enum ApplyResult {
        SUCCESS,
        INVALID,
        SAVE_FAILED
    }

    private final Config config;
    private final Map<Character, String> preservedMap = new LinkedHashMap<>();

    public boolean animation;
    public double animationSpeed;
    public boolean shadow;
    public boolean inverted;
    public String mode;
    public String material;
    public float rotationX;
    public float rotationY;
    public float rotationZ;
    public boolean scrolling;
    public double scrollingSpeed;
    public boolean onlyTitle;

    private ConfigSession(Config config) {
        this.config = config;
        loadFromConfig();
    }

    public static ConfigSession open(Config config) {
        return new ConfigSession(config);
    }

    public void resetToDefaults() {
        animation = DEFAULT_ANIMATION;
        animationSpeed = DEFAULT_ANIMATION_SPEED;
        shadow = DEFAULT_SHADOW;
        inverted = DEFAULT_INVERTED;
        mode = DEFAULT_MODE;
        material = DEFAULT_MATERIAL;
        rotationX = DEFAULT_ROTATION[0];
        rotationY = DEFAULT_ROTATION[1];
        rotationZ = DEFAULT_ROTATION[2];
        scrolling = DEFAULT_SCROLLING;
        scrollingSpeed = DEFAULT_SCROLLING_SPEED;
        onlyTitle = DEFAULT_ONLY_TITLE;
    }

    public boolean isValid(Predicate<String> blockValidator) {
        if (!Double.isFinite(animationSpeed) || animationSpeed <= 0) return false;
        if (!Double.isFinite(scrollingSpeed)) return false;
        if (!Float.isFinite(rotationX) || !Float.isFinite(rotationY) || !Float.isFinite(rotationZ)) return false;
        if (material == null || material.isBlank()) return false;
        return blockValidator == null || blockValidator.test(material.trim());
    }

    public boolean isOrdinaryValid() {
        if (!Double.isFinite(animationSpeed) || animationSpeed <= 0) return false;
        if (!Double.isFinite(scrollingSpeed)) return false;
        if (LogoMode.from(mode) == null) return false;
        return Float.isFinite(rotationX) && Float.isFinite(rotationY) && Float.isFinite(rotationZ);
    }

    public ApplyResult applyOrdinary() {
        if (!isOrdinaryValid()) return ApplyResult.INVALID;

        writeOrdinary();
        if (!config.save()) {
            config.load();
            return ApplyResult.SAVE_FAILED;
        }

        return ApplyResult.SUCCESS;
    }

    public ApplyResult apply(Predicate<String> blockValidator) {
        if (!isValid(blockValidator)) return ApplyResult.INVALID;

        Map<Character, String> nextMap = new LinkedHashMap<>(preservedMap);
        nextMap.put(DEFAULT_MATERIAL_CHAR, material.trim());

        writeOrdinary();
        config.setWithoutSave("blocks.map", serializeMap(nextMap));

        if (!config.save()) {
            config.load();
            return ApplyResult.SAVE_FAILED;
        }

        preservedMap.clear();
        preservedMap.putAll(nextMap);
        return ApplyResult.SUCCESS;
    }

    private void writeOrdinary() {
        config.setWithoutSave("logo.mode", new JsonPrimitive(LogoMode.from(mode).id()));
        config.setWithoutSave("logo.animation.enabled", new JsonPrimitive(animation));
        config.setWithoutSave("logo.animation.speed", new JsonPrimitive(animationSpeed));
        config.setWithoutSave("logo.shadow", new JsonPrimitive(shadow));
        config.setWithoutSave("blocks.inverted", new JsonPrimitive(inverted));
        config.setWithoutSave("logo.rotation", serializeRotation());
        config.setWithoutSave("scrollingBackground.enabled", new JsonPrimitive(scrolling));
        config.setWithoutSave("scrollingBackground.speed", new JsonPrimitive(scrollingSpeed));
        config.setWithoutSave("scrollingBackground.onlyTitle", new JsonPrimitive(onlyTitle));
    }

    public Map<Character, String> preservedMappings() {
        return Map.copyOf(preservedMap);
    }

    public static float toSlider(double value, double min, double max) {
        if (!Double.isFinite(value) || max <= min) return 0f;

        double clamped = Math.max(min, Math.min(max, value));
        return (float) ((clamped - min) / (max - min));
    }

    public static double fromSlider(float slider, double min, double max) {
        float clamped = Math.max(0f, Math.min(1f, slider));
        return min + clamped * (max - min);
    }

    private void loadFromConfig() {
        animation = readBoolean("logo.animation.enabled", DEFAULT_ANIMATION);
        animationSpeed = readDouble("logo.animation.speed", DEFAULT_ANIMATION_SPEED);
        shadow = readBoolean("logo.shadow", DEFAULT_SHADOW);
        inverted = readBoolean("blocks.inverted", DEFAULT_INVERTED);
        mode = LogoMode.from(readString("logo.mode", DEFAULT_MODE)).id();

        float[] rotation = readRotation();
        rotationX = rotation[0];
        rotationY = rotation[1];
        rotationZ = rotation[2];

        scrolling = readBoolean("scrollingBackground.enabled", DEFAULT_SCROLLING);
        scrollingSpeed = readDouble("scrollingBackground.speed", DEFAULT_SCROLLING_SPEED);
        onlyTitle = readBoolean("scrollingBackground.onlyTitle", DEFAULT_ONLY_TITLE);

        preservedMap.clear();
        preservedMap.putAll(readMap());
        material = preservedMap.getOrDefault(DEFAULT_MATERIAL_CHAR, DEFAULT_MATERIAL);
    }

    private String readString(String key, String fallback) {
        JsonElement raw = config.get(key);
        if (raw == null || !raw.isJsonPrimitive()) return fallback;

        try {
            String value = raw.getAsString();
            return value == null || value.isBlank() ? fallback : value;
        } catch (Exception e) {
            return fallback;
        }
    }

    private boolean readBoolean(String key, boolean fallback) {
        JsonElement raw = config.get(key);
        if (raw == null || !raw.isJsonPrimitive()) return fallback;

        try {
            return raw.getAsBoolean();
        } catch (Exception e) {
            return fallback;
        }
    }

    private double readDouble(String key, double fallback) {
        JsonElement raw = config.get(key);
        if (raw == null || !raw.isJsonPrimitive()) return fallback;

        try {
            return raw.getAsDouble();
        } catch (Exception e) {
            return fallback;
        }
    }

    private float[] readRotation() {
        float[] rotation = DEFAULT_ROTATION.clone();
        JsonElement raw = config.get("logo.rotation");
        if (raw == null || !raw.isJsonArray()) return rotation;

        JsonArray array = raw.getAsJsonArray();
        for (int i = 0; i < Math.min(3, array.size()); i++) {
            try {
                float value = array.get(i).getAsFloat();
                if (Float.isFinite(value)) rotation[i] = value;
            } catch (Exception ignored) {
            }
        }

        return rotation;
    }

    private Map<Character, String> readMap() {
        Map<Character, String> map = new LinkedHashMap<>();
        JsonElement raw = config.get("blocks.map");
        if (raw == null || !raw.isJsonObject()) {
            map.put(DEFAULT_MATERIAL_CHAR, DEFAULT_MATERIAL);
            return map;
        }

        JsonObject obj = raw.getAsJsonObject();
        for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
            String key = entry.getKey();
            JsonElement value = entry.getValue();
            if (key.length() != 1 || value == null || !value.isJsonPrimitive()) continue;

            JsonPrimitive primitive = value.getAsJsonPrimitive();
            if (primitive.isNumber()) map.put(key.charAt(0), Integer.toString(primitive.getAsInt()));
            else if (primitive.isString()) map.put(key.charAt(0), primitive.getAsString());
        }

        if (!map.containsKey(DEFAULT_MATERIAL_CHAR)) map.put(DEFAULT_MATERIAL_CHAR, DEFAULT_MATERIAL);
        return map;
    }

    private JsonArray serializeRotation() {
        JsonArray array = new JsonArray();
        array.add(rotationX);
        array.add(rotationY);
        array.add(rotationZ);
        return array;
    }

    private static JsonObject serializeMap(Map<Character, String> map) {
        JsonObject obj = new JsonObject();

        for (Map.Entry<Character, String> entry : map.entrySet()) {
            String value = entry.getValue();
            if (value != null && value.matches("-?\\d+")) obj.addProperty(String.valueOf(entry.getKey()), Integer.parseInt(value));
            else obj.addProperty(String.valueOf(entry.getKey()), value);
        }

        return obj;
    }
}
