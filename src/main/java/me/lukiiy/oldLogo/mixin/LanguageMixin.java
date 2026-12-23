package me.lukiiy.oldLogo.mixin;

import me.lukiiy.oldLogo.OldLogo;
import net.minecraft.core.lang.Language;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

@Mixin(value = Language.class, remap = false)
public abstract class LanguageMixin {
    @Shadow
    protected Properties entries;

    @Shadow
    public abstract String getId();

    @Inject(method = "<init>(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/util/List;Ljava/util/zip/ZipFile;)V", at = @At("RETURN"))
    private void oldLogo$loadZipLanguage(CallbackInfo ci) {
        loadOldLogoTranslations();
    }

    @Inject(method = "<init>(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/util/List;Ljava/io/File;)V", at = @At("RETURN"))
    private void oldLogo$loadFileLanguage(CallbackInfo ci) {
        loadOldLogoTranslations();
    }

    private void loadOldLogoTranslations() {
        String languageId = getId();
        if (languageId == null || languageId.isBlank()) return;

        if (!"en_US".equals(languageId)) {
            loadLanguage("en_US");
        }
        loadLanguage(languageId);
    }

    private void loadLanguage(String languageId) {
        load("/assets/" + OldLogo.LANG_NAMESPACE + "/lang/" + languageId + "/" + languageId + ".lang");
        load("/assets/" + OldLogo.LANG_NAMESPACE + "/lang/" + languageId + "/gamesettings.lang");
    }

    private void load(String path) {
        try (InputStream stream = OldLogo.class.getResourceAsStream(path)) {
            if (stream == null) return;

            Properties properties = new Properties();
            properties.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
            entries.putAll(properties);
        } catch (Exception ignored) {
        }
    }
}
