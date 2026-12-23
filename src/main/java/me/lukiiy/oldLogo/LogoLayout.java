package me.lukiiy.oldLogo;

public final class LogoLayout {
    private LogoLayout() {
    }

    public static boolean isEmpty(String[] logo) {
        if (logo == null || logo.length == 0) return true;

        for (String row : logo) {
            if (row != null && !row.isEmpty()) return false;
        }

        return true;
    }

    public static int width(String[] logo) {
        int width = 0;
        if (logo == null) return 0;

        for (String row : logo) {
            if (row != null) width = Math.max(width, row.length());
        }

        return width;
    }

    public static int height(String[] logo) {
        return logo == null ? 0 : logo.length;
    }

    public static char charAt(String[] logo, int x, int y) {
        if (logo == null || y < 0 || y >= logo.length) return ' ';

        String row = logo[y];
        if (row == null || x < 0 || x >= row.length()) return ' ';

        return row.charAt(x);
    }

    public static float[] rotation(float[] rotation) {
        float[] out = new float[]{15f, 0f, 0f};
        if (rotation == null) return out;

        for (int i = 0; i < Math.min(3, rotation.length); i++) {
            float value = rotation[i];
            out[i] = Float.isFinite(value) ? value : out[i];
        }

        return out;
    }

    public static float animationSpeed(Double speed) {
        if (speed == null || !Double.isFinite(speed) || speed <= 0) return 1f;

        return speed.floatValue();
    }
}
