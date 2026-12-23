package me.lukiiy.oldLogo;

/**
 * Matches Better Than Adventure 8.0.1 {@code ScreenMainMenu.drawLogo(F)}.
 * Native code passes {@code 70.0F} straight into JOML's radian-based
 * {@code perspective()} and sizes the logo viewport as {@code 120 * guiScale}.
 */
public final class LogoProjection {
    public static final float NATIVE_FOV = 70.0F;
    public static final float NEAR_PLANE = 0.05F;
    public static final float FAR_PLANE = 100.0F;
    public static final int VIEWPORT_HEIGHT_AT_SCALE_1 = 120;
    public static final float CAMERA_X = 0.4F;
    public static final float CAMERA_Y = 0.6F;
    public static final float CAMERA_Z = -12.0F;

    private LogoProjection() {
    }

    public static int guiScale(int widthPixels, int scaledWidth) {
        int safeWidth = Math.max(1, widthPixels);
        int safeScaled = Math.max(1, scaledWidth);
        return Math.max(1, safeWidth / safeScaled);
    }

    public static int viewportHeight(int widthPixels, int scaledWidth) {
        return VIEWPORT_HEIGHT_AT_SCALE_1 * guiScale(widthPixels, scaledWidth);
    }

    public static float aspect(int widthPixels, int viewportHeight) {
        return (float) widthPixels / (float) Math.max(1, viewportHeight);
    }
}
