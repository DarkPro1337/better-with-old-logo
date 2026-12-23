package me.lukiiy.oldLogo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LogoModeSyncTest {
    @Test
    void missingOrCustomModeIgnoresAlphaMenu() {
        assertEquals(LogoMode.CUSTOM, LogoModeSync.effectiveMode(null, false));
        assertEquals(LogoMode.CUSTOM, LogoModeSync.effectiveMode(null, true));
        assertEquals(LogoMode.CUSTOM, LogoModeSync.effectiveMode("custom", false));
        assertEquals(LogoMode.CUSTOM, LogoModeSync.effectiveMode("custom", true));
        assertFalse(LogoModeSync.nativeClickChangesMode("custom"));
        assertFalse(LogoModeSync.nativeClickChangesMode(null));
    }

    @Test
    void nativeModesFollowAlphaMenuAfterALogoClick() {
        assertEquals(LogoMode.DEFAULT, LogoModeSync.effectiveMode("default", false));
        assertEquals(LogoMode.CLASSIC, LogoModeSync.effectiveMode("default", true));
        assertEquals(LogoMode.CLASSIC, LogoModeSync.effectiveMode("classic", true));
        assertEquals(LogoMode.DEFAULT, LogoModeSync.effectiveMode("classic", false));
        assertTrue(LogoModeSync.nativeClickChangesMode("default"));
        assertTrue(LogoModeSync.nativeClickChangesMode("classic"));
    }

    @Test
    void selectingNativeModesMapsToAlphaMenu() {
        assertFalse(LogoModeSync.alphaMenuFor(LogoMode.DEFAULT));
        assertTrue(LogoModeSync.alphaMenuFor(LogoMode.CLASSIC));
        assertFalse(LogoModeSync.alphaMenuFor(LogoMode.CUSTOM));
    }
}
