package me.lukiiy.oldLogo;

/**
 * Resolves Better with Old Logo modes against BTA's native Alpha Menu flag.
 *
 * Custom is independent of Alpha Menu. Default and Classic follow Alpha Menu
 * because BTA already persists that flag in {@code options.txt} when the title
 * logo is clicked.
 */
public final class LogoModeSync {
    private LogoModeSync() {
    }

    public static LogoMode persistedMode(String rawMode) {
        return LogoMode.from(rawMode);
    }

    public static LogoMode effectiveMode(String rawMode, boolean alphaMenu) {
        LogoMode persisted = persistedMode(rawMode);
        if (persisted.usesCustomRenderer()) return LogoMode.CUSTOM;
        return alphaMenu ? LogoMode.CLASSIC : LogoMode.DEFAULT;
    }

    public static boolean alphaMenuFor(LogoMode mode) {
        return mode == LogoMode.CLASSIC;
    }

    public static boolean nativeClickChangesMode(String rawMode) {
        return persistedMode(rawMode).usesNativeRenderer();
    }
}
