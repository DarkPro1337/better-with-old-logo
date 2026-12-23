package me.lukiiy.oldLogo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScreenMainMenu;
import net.minecraft.client.render.texture.Texture;

public final class BackgroundScroll {
    private static final String BACKGROUND_TEXTURE = "/assets/minecraft/textures/gui/background.png";

    private static Texture backgroundTexture;
    private static boolean backgroundBound;

    private BackgroundScroll() {}

    public static void rememberTexture(String path, Texture texture) {
        if (BACKGROUND_TEXTURE.equals(path)) backgroundTexture = texture;
    }

    public static void onTextureBound(Texture texture) {
        backgroundBound = texture != null && texture == backgroundTexture;
    }

    public static void onTextureUnbound() {
        backgroundBound = false;
    }

    public static double apply(double v) {
        if (!backgroundBound) return v;

        OldLogo.ensureConfig();
        if (!OldLogo.scrollingBackground.get()) return v;

        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft == null) return v;
        if (OldLogo.scrollingBackgroundRestricted.get() && !(minecraft.currentScreen instanceof ScreenMainMenu)) return v;

        double speed = OldLogo.scrollingBackgroundSpeed.get();
        if (!Double.isFinite(speed)) return v;

        return v + offset(minecraft.ticksRan, speed);
    }

    static double offset(int ticksRan, double speed) {
        return ticksRan * speed / 10.0;
    }
}
