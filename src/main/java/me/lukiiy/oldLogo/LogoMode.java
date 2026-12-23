package me.lukiiy.oldLogo;

import java.util.Locale;

public enum LogoMode {
    DEFAULT("default"),
    CLASSIC("classic"),
    CUSTOM("custom");

    public static final LogoMode DEFAULT_MODE = CUSTOM;

    private final String id;

    LogoMode(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public boolean usesCustomRenderer() {
        return this == CUSTOM;
    }

    public boolean usesNativeRenderer() {
        return this != CUSTOM;
    }

    public static LogoMode from(String raw) {
        if (raw == null || raw.isBlank()) return DEFAULT_MODE;

        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        for (LogoMode mode : values()) {
            if (mode.id.equals(normalized) || mode.name().equalsIgnoreCase(normalized)) {
                return mode;
            }
        }

        return DEFAULT_MODE;
    }
}
