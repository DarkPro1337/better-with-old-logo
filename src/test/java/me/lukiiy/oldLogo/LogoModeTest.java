package me.lukiiy.oldLogo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LogoModeTest {
    @Test
    void parsesKnownModesAndFallsBackToCustom() {
        assertEquals(LogoMode.DEFAULT, LogoMode.from("default"));
        assertEquals(LogoMode.CLASSIC, LogoMode.from("Classic"));
        assertEquals(LogoMode.CUSTOM, LogoMode.from("CUSTOM"));
        assertEquals(LogoMode.CUSTOM, LogoMode.from(null));
        assertEquals(LogoMode.CUSTOM, LogoMode.from(" "));
        assertEquals(LogoMode.CUSTOM, LogoMode.from("unknown"));
        assertTrue(LogoMode.CUSTOM.usesCustomRenderer());
        assertTrue(LogoMode.DEFAULT.usesNativeRenderer());
        assertTrue(LogoMode.CLASSIC.usesNativeRenderer());
    }
}
