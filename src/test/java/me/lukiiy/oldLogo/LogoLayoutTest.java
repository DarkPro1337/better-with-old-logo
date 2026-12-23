package me.lukiiy.oldLogo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LogoLayoutTest {
    @Test
    void handlesUnequalAndMissingRows() {
        String[] logo = {"***", null, "*"};

        assertEquals(3, LogoLayout.width(logo));
        assertEquals(3, LogoLayout.height(logo));
        assertEquals('*', LogoLayout.charAt(logo, 0, 0));
        assertEquals(' ', LogoLayout.charAt(logo, 1, 1));
        assertEquals(' ', LogoLayout.charAt(logo, 2, 2));
        assertEquals('*', LogoLayout.charAt(logo, 0, 2));
        assertFalse(LogoLayout.isEmpty(logo));
        assertTrue(LogoLayout.isEmpty(new String[]{"", null}));
    }

    @Test
    void sanitizesRotationAndAnimationSpeed() {
        assertArrayEquals(new float[]{15f, 0f, 0f}, LogoLayout.rotation(null));
        assertArrayEquals(new float[]{20f, 0f, 0f}, LogoLayout.rotation(new float[]{20f}));
        assertArrayEquals(new float[]{15f, 5f, 0f}, LogoLayout.rotation(new float[]{Float.NaN, 5f}));
        assertEquals(1f, LogoLayout.animationSpeed(null));
        assertEquals(1f, LogoLayout.animationSpeed(-2.0));
        assertEquals(2.5f, LogoLayout.animationSpeed(2.5));
    }

    @Test
    void defaultLayoutMatchesNativeClassicLogoBounds() {
        assertEquals(39, LogoLayout.width(ConfigSession.DEFAULT_LOGO));
        assertEquals(5, LogoLayout.height(ConfigSession.DEFAULT_LOGO));
        assertEquals(' ', LogoLayout.charAt(ConfigSession.DEFAULT_LOGO, 38, 0));
        assertEquals('*', LogoLayout.charAt(ConfigSession.DEFAULT_LOGO, 1, 0));
    }
}
