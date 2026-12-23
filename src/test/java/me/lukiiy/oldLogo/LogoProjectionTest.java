package me.lukiiy.oldLogo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LogoProjectionTest {
    @Test
    void matchesNativeViewportAndGuiScale() {
        assertEquals(1, LogoProjection.guiScale(854, 854));
        assertEquals(2, LogoProjection.guiScale(854, 427));
        assertEquals(3, LogoProjection.guiScale(1920, 640));
        assertEquals(120, LogoProjection.viewportHeight(854, 854));
        assertEquals(240, LogoProjection.viewportHeight(854, 427));
        assertEquals(360, LogoProjection.viewportHeight(1920, 640));
        assertEquals(1920f / 360f, LogoProjection.aspect(1920, 360));
    }

    @Test
    void usesNativeBtaFovUnitsRatherThanDegrees() {
        assertEquals(70.0F, LogoProjection.NATIVE_FOV);

        double nativeHalfFovTangent = Math.tan(LogoProjection.NATIVE_FOV * 0.5);
        double degreeHalfFovTangent = Math.tan(Math.toRadians(70.0) * 0.5);
        double customToNativeSize = nativeHalfFovTangent / degreeHalfFovTangent;

        assertEquals(0.6766775485249706, customToNativeSize, 1.0e-9);
        assertTrue(customToNativeSize < 0.7);
        assertTrue(customToNativeSize > 0.65);
    }
}
