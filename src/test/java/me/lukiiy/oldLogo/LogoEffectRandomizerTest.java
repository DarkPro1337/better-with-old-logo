package me.lukiiy.oldLogo;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class LogoEffectRandomizerTest {
    @Test
    void startsAboveTheRestingHeight() {
        LogoEffectRandomizer effect = new LogoEffectRandomizer(new Random(1), 2, 3, 1f);

        assertTrue(effect.current > 0);
        assertEquals(effect.current, effect.target);
    }

    @Test
    void eventuallySettlesAtZero() {
        LogoEffectRandomizer effect = new LogoEffectRandomizer(new Random(2), 0, 0, 1f);

        for (int i = 0; i < 400; i++) effect.tick();

        assertEquals(0.0, effect.target);
        assertEquals(0.0, effect.velocity);
    }

    @Test
    void higherSpeedChangesTheDropCurve() {
        LogoEffectRandomizer slow = new LogoEffectRandomizer(new Random(3), 1, 1, 0.5f);
        LogoEffectRandomizer fast = new LogoEffectRandomizer(new Random(3), 1, 1, 2.0f);

        slow.tick();
        fast.tick();

        assertNotEquals(slow.target, fast.target);
    }
}
