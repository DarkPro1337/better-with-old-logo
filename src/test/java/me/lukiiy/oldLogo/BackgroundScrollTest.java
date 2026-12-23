package me.lukiiy.oldLogo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BackgroundScrollTest {
    @Test
    void matchesOriginalTickSpeedFormula() {
        assertEquals(0.0, BackgroundScroll.offset(0, 0.1));
        assertEquals(4.0, BackgroundScroll.offset(100, 0.4));
        assertEquals(1.0, BackgroundScroll.offset(100, 0.1));
    }
}
