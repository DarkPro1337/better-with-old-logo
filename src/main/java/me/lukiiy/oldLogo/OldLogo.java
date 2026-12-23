package me.lukiiy.oldLogo;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.data.registry.Registries;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

public class OldLogo implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("oldlogo");
    public static final String MOD_ID = "oldlogo";
    public static final String LANG_NAMESPACE = "oldLogo";

    public static Config CONFIG;
    public static ConfigKey<String[]> logo;
    public static ConfigKey<String> logoMode;
    public static ConfigKey<float[]> logoRotation;
    public static ConfigKey<Map<Character, String>> blockMap;
    public static ConfigKey<Boolean> invertedBlocks;
    public static ConfigKey<Boolean> scrollingBackground;
    public static ConfigKey<Double> scrollingBackgroundSpeed;
    public static ConfigKey<Boolean> scrollingBackgroundRestricted;
    public static ConfigKey<Boolean> shadow;
    public static ConfigKey<Boolean> animation;
    public static ConfigKey<Double> animationSpeed;

    private static int configGeneration;

    @Override
    public void onInitializeClient() {
        registerNamespace();
        ensureConfig();
    }

    public static synchronized void ensureConfig() {
        if (CONFIG != null) return;

        File gameDir = resolveGameDir();
        CONFIG = new Config(new File(gameDir, "config"), "oldLogo");

        logo = ConfigKey.stringArray(CONFIG, "logo.lines", ConfigSession.DEFAULT_LOGO);
        logoMode = ConfigKey.string(CONFIG, "logo.mode", LogoMode.DEFAULT_MODE.id());
        logoRotation = ConfigKey.floatArray(CONFIG, "logo.rotation", ConfigSession.DEFAULT_ROTATION.clone());

        Map<Character, String> defaultMap = new LinkedHashMap<>();
        defaultMap.put(ConfigSession.DEFAULT_MATERIAL_CHAR, ConfigSession.DEFAULT_MATERIAL);
        blockMap = ConfigKey.charMap(CONFIG, "blocks.map", defaultMap);

        invertedBlocks = ConfigKey.bool(CONFIG, "blocks.inverted", ConfigSession.DEFAULT_INVERTED);
        scrollingBackground = ConfigKey.bool(CONFIG, "scrollingBackground.enabled", ConfigSession.DEFAULT_SCROLLING);
        scrollingBackgroundSpeed = ConfigKey.doubleVal(CONFIG, "scrollingBackground.speed", ConfigSession.DEFAULT_SCROLLING_SPEED);
        scrollingBackgroundRestricted = ConfigKey.bool(CONFIG, "scrollingBackground.onlyTitle", ConfigSession.DEFAULT_ONLY_TITLE);
        shadow = ConfigKey.bool(CONFIG, "logo.shadow", ConfigSession.DEFAULT_SHADOW);
        animation = ConfigKey.bool(CONFIG, "logo.animation.enabled", ConfigSession.DEFAULT_ANIMATION);
        animationSpeed = ConfigKey.doubleVal(CONFIG, "logo.animation.speed", ConfigSession.DEFAULT_ANIMATION_SPEED);
    }

    public static synchronized void reloadRuntime() {
        ensureConfig();
        CONFIG.load();
        reloadKeys();
        BlockLookup.invalidate();
        configGeneration++;
    }

    public static synchronized void reloadKeys() {
        if (logo == null) return;

        logo.load();
        logoMode.load();
        logoRotation.load();
        blockMap.load();
        invertedBlocks.load();
        scrollingBackground.load();
        scrollingBackgroundSpeed.load();
        scrollingBackgroundRestricted.load();
        shadow.load();
        animation.load();
        animationSpeed.load();
    }

    public static int configGeneration() {
        return configGeneration;
    }

    public static synchronized void bumpGeneration() {
        configGeneration++;
    }

    public static ConfigSession.ApplyResult applySession(ConfigSession session) {
        ensureConfig();

        ConfigSession.ApplyResult result = session.apply(BlockLookup::isValid);
        if (result == ConfigSession.ApplyResult.SAVE_FAILED) {
            reloadKeys();
            BlockLookup.invalidate();
            return result;
        }
        if (result != ConfigSession.ApplyResult.SUCCESS) return result;

        reloadKeys();
        BlockLookup.invalidate();
        configGeneration++;
        return result;
    }

    private static void registerNamespace() {
        try {
            if (Registries.NAMESPACES.getItem(LANG_NAMESPACE) == null) {
                Registries.NAMESPACES.register(LANG_NAMESPACE, LANG_NAMESPACE);
            }
        } catch (Exception e) {
            LOGGER.warn("Could not register the OldLogo language namespace: {}", e.getMessage());
        }
    }

    private static File resolveGameDir() {
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft != null && minecraft.getMinecraftDir() != null) return minecraft.getMinecraftDir();

        return new File(".");
    }
}
