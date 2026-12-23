package me.lukiiy.oldLogo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.options.ScreenOptions;
import net.minecraft.client.gui.options.components.BooleanOptionComponent;
import net.minecraft.client.gui.options.components.FloatOptionComponent;
import net.minecraft.client.gui.options.components.OptionsCategory;
import net.minecraft.client.gui.options.components.ShortcutComponent;
import net.minecraft.client.gui.options.components.ToggleableOptionComponent;
import net.minecraft.client.gui.options.data.OptionsPage;
import net.minecraft.client.gui.options.data.OptionsPages;
import net.minecraft.client.option.GameSettings;
import net.minecraft.client.option.OptionBoolean;
import net.minecraft.client.option.OptionEnum;
import net.minecraft.client.option.OptionFloat;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.item.ItemStack;

public final class OldLogoSettings {
    public static final OptionEnum<LogoMode> MODE = new OptionEnum<>("oldlogo.mode", LogoMode.class, LogoMode.DEFAULT_MODE)
            .withDisplayStringProvider((mc, i18n, option) -> i18n.translateKey("options.oldlogo.mode." + option.value.id()));
    public static final OptionBoolean ANIMATION = new OptionBoolean("oldlogo.animation", ConfigSession.DEFAULT_ANIMATION);
    public static final OptionFloat ANIMATION_SPEED = rangedFloat("oldlogo.animation.speed", (float) ConfigSession.DEFAULT_ANIMATION_SPEED);
    public static final OptionBoolean SHADOW = new OptionBoolean("oldlogo.shadow", ConfigSession.DEFAULT_SHADOW);
    public static final OptionBoolean INVERTED = new OptionBoolean("oldlogo.inverted", ConfigSession.DEFAULT_INVERTED);
    public static final OptionFloat ROTATION_X = rangedFloat("oldlogo.rotation.x", ConfigSession.DEFAULT_ROTATION[0]);
    public static final OptionFloat ROTATION_Y = rangedFloat("oldlogo.rotation.y", ConfigSession.DEFAULT_ROTATION[1]);
    public static final OptionFloat ROTATION_Z = rangedFloat("oldlogo.rotation.z", ConfigSession.DEFAULT_ROTATION[2]);
    public static final OptionBoolean SCROLLING = new OptionBoolean("oldlogo.scrolling", ConfigSession.DEFAULT_SCROLLING);
    public static final OptionFloat SCROLLING_SPEED = rangedFloat("oldlogo.scrolling.speed", (float) ConfigSession.DEFAULT_SCROLLING_SPEED);
    public static final OptionBoolean ONLY_TITLE = new OptionBoolean("oldlogo.scrolling.onlyTitle", ConfigSession.DEFAULT_ONLY_TITLE);

    private static boolean pageRegistered;
    private static boolean registering;
    private static boolean syncing;
    private static boolean dirty;
    private static boolean startupModeApplied;

    private OldLogoSettings() {
    }

    public static synchronized void registerPage() {
        if (pageRegistered || registering) return;
        if (Blocks.STONE == null) return;

        registering = true;
        try {
            bindCallbacks();
            syncFromConfig();
            registerPageContents();
            pageRegistered = true;
        } finally {
            registering = false;
        }
    }

    private static void registerPageContents() {

        OptionsPage page = new OptionsPage(
                "gui.options.page.oldlogo.title",
                new ItemStack(Blocks.STONE)
        ).withComponent(
                new OptionsCategory("gui.options.page.oldlogo.category.logo", new ItemStack(Blocks.STONE), "gui.options.page.oldlogo.category.logo.tooltip")
                        .withComponent(new ToggleableOptionComponent<>(MODE, "options.oldlogo.mode.tooltip"))
                        .withComponent(new BooleanOptionComponent(ANIMATION, "options.oldlogo.animation.tooltip"))
                        .withComponent(new FloatOptionComponent(ANIMATION_SPEED, (float) ConfigSession.ANIMATION_SPEED_MIN, (float) ConfigSession.ANIMATION_SPEED_MAX, "options.oldlogo.animation.speed.tooltip"))
                        .withComponent(new BooleanOptionComponent(SHADOW, "options.oldlogo.shadow.tooltip"))
                        .withComponent(new BooleanOptionComponent(INVERTED, "options.oldlogo.inverted.tooltip"))
                        .withComponent(new FloatOptionComponent(ROTATION_X, (float) ConfigSession.ROTATION_MIN, (float) ConfigSession.ROTATION_MAX, "options.oldlogo.rotation.x.tooltip"))
                        .withComponent(new FloatOptionComponent(ROTATION_Y, (float) ConfigSession.ROTATION_MIN, (float) ConfigSession.ROTATION_MAX, "options.oldlogo.rotation.y.tooltip"))
                        .withComponent(new FloatOptionComponent(ROTATION_Z, (float) ConfigSession.ROTATION_MIN, (float) ConfigSession.ROTATION_MAX, "options.oldlogo.rotation.z.tooltip"))
                        .withComponent(new ShortcutComponent("gui.options.page.oldlogo.editLayout", OldLogoSettings::openEditor))
        ).withComponent(
                new OptionsCategory("gui.options.page.oldlogo.category.background", new ItemStack(Blocks.STONE), "gui.options.page.oldlogo.category.background.tooltip")
                        .withComponent(new BooleanOptionComponent(SCROLLING, "options.oldlogo.scrolling.tooltip"))
                        .withComponent(new FloatOptionComponent(SCROLLING_SPEED, (float) ConfigSession.SCROLL_SPEED_MIN, (float) ConfigSession.SCROLL_SPEED_MAX, "options.oldlogo.scrolling.speed.tooltip"))
                        .withComponent(new BooleanOptionComponent(ONLY_TITLE, "options.oldlogo.scrolling.onlyTitle.tooltip"))
        );

        OptionsPages.register(page);
    }

    public static synchronized void syncFromConfig() {
        OldLogo.ensureConfig();
        OldLogo.CONFIG.load();
        OldLogo.reloadKeys();

        syncing = true;
        try {
            LogoMode mode = LogoModeSync.effectiveMode(OldLogo.logoMode.get(), alphaMenuEnabled());
            if (!mode.id().equals(OldLogo.logoMode.get())) {
                OldLogo.logoMode.writeWithoutSave(mode.id());
                dirty = true;
            }

            MODE.value = mode;
            ANIMATION.value = Boolean.TRUE.equals(OldLogo.animation.get());
            ANIMATION_SPEED.value = OldLogo.animationSpeed.get().floatValue();
            SHADOW.value = Boolean.TRUE.equals(OldLogo.shadow.get());
            INVERTED.value = Boolean.TRUE.equals(OldLogo.invertedBlocks.get());

            float[] rotation = LogoLayout.rotation(OldLogo.logoRotation.get());
            ROTATION_X.value = rotation[0];
            ROTATION_Y.value = rotation[1];
            ROTATION_Z.value = rotation[2];

            SCROLLING.value = Boolean.TRUE.equals(OldLogo.scrollingBackground.get());
            SCROLLING_SPEED.value = OldLogo.scrollingBackgroundSpeed.get().floatValue();
            ONLY_TITLE.value = Boolean.TRUE.equals(OldLogo.scrollingBackgroundRestricted.get());
        } finally {
            syncing = false;
        }
    }

    public static synchronized void persistIfNeeded() {
        if (!dirty) return;
        persist();
    }

    public static synchronized boolean persist() {
        OldLogo.ensureConfig();

        ConfigSession session = ConfigSession.open(OldLogo.CONFIG);
        session.mode = MODE.value == null ? LogoMode.DEFAULT_MODE.id() : MODE.value.id();
        session.animation = Boolean.TRUE.equals(ANIMATION.value);
        session.animationSpeed = ANIMATION_SPEED.value;
        session.shadow = Boolean.TRUE.equals(SHADOW.value);
        session.inverted = Boolean.TRUE.equals(INVERTED.value);
        session.rotationX = ROTATION_X.value;
        session.rotationY = ROTATION_Y.value;
        session.rotationZ = ROTATION_Z.value;
        session.scrolling = Boolean.TRUE.equals(SCROLLING.value);
        session.scrollingSpeed = SCROLLING_SPEED.value;
        session.onlyTitle = Boolean.TRUE.equals(ONLY_TITLE.value);

        ConfigSession.ApplyResult result = session.applyOrdinary();
        if (result == ConfigSession.ApplyResult.SAVE_FAILED) {
            OldLogo.LOGGER.error("Could not save OldLogo settings to {}", OldLogo.CONFIG.getFile());
            OldLogo.reloadKeys();
            return false;
        }
        if (result != ConfigSession.ApplyResult.SUCCESS) {
            OldLogo.LOGGER.error("OldLogo settings were invalid and were not saved");
            return false;
        }

        OldLogo.reloadKeys();
        BlockLookup.invalidate();
        OldLogo.bumpGeneration();
        dirty = false;
        return true;
    }

    public static synchronized void applyStartupLogoMode() {
        if (startupModeApplied) return;

        OldLogo.ensureConfig();
        LogoMode persisted = LogoMode.from(OldLogo.logoMode.get());
        LogoMode effective = LogoModeSync.effectiveMode(persisted.id(), alphaMenuEnabled());
        if (effective != persisted) {
            OldLogo.logoMode.set(effective.id());
        }
        startupModeApplied = true;
    }

    public static synchronized void syncAfterNativeLogoClick() {
        OldLogo.ensureConfig();
        if (!LogoModeSync.nativeClickChangesMode(OldLogo.logoMode.get())) return;

        LogoMode effective = LogoModeSync.effectiveMode(OldLogo.logoMode.get(), alphaMenuEnabled());
        if (effective.id().equals(OldLogo.logoMode.get()) && MODE.value == effective) return;

        OldLogo.logoMode.set(effective.id());
        MODE.value = effective;
    }

    private static void bindCallbacks() {
        MODE.addOnChangeCallback((mc, option) -> applyRuntime());
        ANIMATION.addOnChangeCallback((mc, option) -> applyRuntime());
        ANIMATION_SPEED.addOnChangeCallback((mc, option) -> applyRuntime());
        SHADOW.addOnChangeCallback((mc, option) -> applyRuntime());
        INVERTED.addOnChangeCallback((mc, option) -> applyRuntime());
        ROTATION_X.addOnChangeCallback((mc, option) -> applyRuntime());
        ROTATION_Y.addOnChangeCallback((mc, option) -> applyRuntime());
        ROTATION_Z.addOnChangeCallback((mc, option) -> applyRuntime());
        SCROLLING.addOnChangeCallback((mc, option) -> applyRuntime());
        SCROLLING_SPEED.addOnChangeCallback((mc, option) -> applyRuntime());
        ONLY_TITLE.addOnChangeCallback((mc, option) -> applyRuntime());
    }

    private static void applyRuntime() {
        if (syncing) return;

        OldLogo.ensureConfig();
        LogoMode mode = MODE.value == null ? LogoMode.DEFAULT_MODE : MODE.value;
        OldLogo.logoMode.writeWithoutSave(mode.id());
        OldLogo.animation.writeWithoutSave(Boolean.TRUE.equals(ANIMATION.value));
        OldLogo.animationSpeed.writeWithoutSave(ANIMATION_SPEED.value.doubleValue());
        OldLogo.shadow.writeWithoutSave(Boolean.TRUE.equals(SHADOW.value));
        OldLogo.invertedBlocks.writeWithoutSave(Boolean.TRUE.equals(INVERTED.value));
        OldLogo.logoRotation.writeWithoutSave(new float[]{ROTATION_X.value, ROTATION_Y.value, ROTATION_Z.value});
        OldLogo.scrollingBackground.writeWithoutSave(Boolean.TRUE.equals(SCROLLING.value));
        OldLogo.scrollingBackgroundSpeed.writeWithoutSave(SCROLLING_SPEED.value.doubleValue());
        OldLogo.scrollingBackgroundRestricted.writeWithoutSave(Boolean.TRUE.equals(ONLY_TITLE.value));
        applyNativeLogoMode(mode);
        BlockLookup.invalidate();
        OldLogo.bumpGeneration();
        dirty = true;
    }

    private static void applyNativeLogoMode(LogoMode mode) {
        if (mode == null || mode.usesCustomRenderer()) return;

        try {
            boolean classic = LogoModeSync.alphaMenuFor(mode);
            if (Boolean.TRUE.equals(GameSettings.ALPHA_MENU.value) != classic) {
                GameSettings.ALPHA_MENU.value = classic;
                GameSettings.saveOptions();
            }
        } catch (Throwable e) {
            OldLogo.LOGGER.warn("Could not apply the native logo mode to Alpha Menu: {}", e.getMessage());
        }
    }

    private static boolean alphaMenuEnabled() {
        try {
            return Boolean.TRUE.equals(GameSettings.ALPHA_MENU.value);
        } catch (Throwable e) {
            return false;
        }
    }

    private static void openEditor() {
        persistIfNeeded();
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft == null) return;

        Screen parent = minecraft.currentScreen;
        if (!(parent instanceof ScreenOptions)) parent = new ScreenOptions(minecraft.currentScreen);
        minecraft.displayScreen(new OldLogoEditorScreen(parent));
    }

    private static OptionFloat rangedFloat(String id, float defaultValue) {
        return new OptionFloat(id, defaultValue).withDisplayStringProvider((mc, i18n, option) ->
                String.format(java.util.Locale.ROOT, "%.2f", option.value));
    }
}
