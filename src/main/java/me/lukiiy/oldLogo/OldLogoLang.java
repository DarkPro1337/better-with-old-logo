package me.lukiiy.oldLogo;

import net.minecraft.core.lang.I18n;

public final class OldLogoLang {
    private OldLogoLang() {
    }

    public static String translate(String key) {
        try {
            I18n i18n = I18n.getInstance();
            if (i18n == null) return key;
            String translated = i18n.translateKey(key);
            return translated != null ? translated : key;
        } catch (Exception e) {
            return key;
        }
    }

    public static String translateSilent(String key) {
        try {
            I18n i18n = I18n.getInstance();
            if (i18n == null) return key;
            String translated = i18n.translateKeyAndFormat(key);
            return translated != null ? translated : key;
        } catch (Exception e) {
            return key;
        }
    }

    public static String format(String key, Object... args) {
        try {
            return String.format(translate(key), args);
        } catch (Exception e) {
            return translate(key);
        }
    }
}
