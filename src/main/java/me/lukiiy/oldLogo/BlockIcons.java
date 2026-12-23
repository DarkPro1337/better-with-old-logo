package me.lukiiy.oldLogo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ItemElement;
import net.minecraft.client.render.renderer.GLRenderer;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.lang.I18n;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class BlockIcons {
    private static final Map<Integer, Entry> CACHE = new ConcurrentHashMap<>();
    private static List<Entry> catalog;
    private static String catalogLanguage;
    private static ItemElement itemElement;

    private BlockIcons() {
    }

    public static List<Entry> catalog() {
        String language = currentLanguage();
        if (catalog == null || language == null || !language.equals(catalogLanguage)) {
            CACHE.clear();
            catalog = buildCatalog();
            catalogLanguage = language;
        }
        return catalog;
    }

    public static void invalidate() {
        CACHE.clear();
        catalog = null;
        catalogLanguage = null;
        itemElement = null;
    }

    public static Entry entry(Block<?> block) {
        if (block == null) return null;
        return CACHE.computeIfAbsent(block.id(), id -> create(block));
    }

    public static Entry unresolved(String identifier) {
        String value = identifier == null || identifier.isBlank() ? "?" : identifier;
        return new Entry(null, null, value, value, value);
    }

    public static void render(Minecraft minecraft, Entry entry, int x, int y) {
        render(minecraft, entry, x, y, 16);
    }

    public static void render(Minecraft minecraft, Entry entry, int x, int y, int size) {
        if (minecraft == null || entry == null || entry.stack == null || size <= 0) return;

        try {
            if (itemElement == null) itemElement = new ItemElement(minecraft);

            if (size == 16) {
                itemElement.render(entry.stack, x, y);
            } else {
                GLRenderer.pushFrame();
                try {
                    float scale = size / 16f;
                    GLRenderer.modelM4f().translate(x, y, 0).scale(scale, scale, 1f);
                    itemElement.render(entry.stack, 0, 0);
                } finally {
                    GLRenderer.popFrame();
                }
            }
        } catch (Exception ignored) {
        } finally {
            try {
                net.minecraft.client.render.Lighting.disable();
                GLRenderer.setColor4f(1f, 1f, 1f, 1f);
            } catch (Exception ignored) {
            }
        }
    }

    private static List<Entry> buildCatalog() {
        List<Entry> entries = new ArrayList<>();
        if (Blocks.blocksList == null) return entries;

        for (Block<?> block : Blocks.blocksList) {
            if (block == null || block == Blocks.AIR) continue;

            try {
                Entry created = entry(block);
                if (created != null && created.stack != null) entries.add(created);
            } catch (Exception ignored) {
            }
        }

        entries.sort(Comparator.comparing((Entry entry) -> entry.name, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(entry -> entry.namedId, String.CASE_INSENSITIVE_ORDER));
        return entries;
    }

    private static Entry create(Block<?> block) {
        ItemStack stack = null;
        try {
            stack = new ItemStack(block);
            if (stack.getItem() == null) stack = null;
        } catch (Exception ignored) {
            stack = null;
        }

        String namedId = BlockLookup.namedId(block);
        String name = displayName(block, namedId);
        String search = (name + " " + namedId + " " + block.id()).toLowerCase(Locale.ROOT);
        return new Entry(block, stack, namedId, name, search);
    }

    public static String displayName(Block<?> block, String fallback) {
        if (block == null) return fallback;

        try {
            String key = block.getLanguageKey(0);
            if (key != null) {
                String translated = OldLogoLang.translateSilent(key + ".name");
                if (translated != null && !translated.equals(key + ".name")) return translated;
            }
        } catch (Exception ignored) {
        }

        return fallback == null ? Integer.toString(block.id()) : fallback;
    }

    private static String currentLanguage() {
        try {
            I18n i18n = I18n.getInstance();
            if (i18n == null || i18n.getCurrentLanguage() == null) return "en_US";
            return i18n.getCurrentLanguage().getId();
        } catch (Exception e) {
            return "en_US";
        }
    }

    public record Entry(Block<?> block, ItemStack stack, String namedId, String name, String search) {
        public boolean matches(String needle) {
            return needle == null || needle.isEmpty() || search.contains(needle);
        }
    }
}
