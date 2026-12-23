package me.lukiiy.oldLogo;

import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.util.collection.NamespaceID;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class BlockLookup {
    private static final Map<String, Optional<Block<?>>> CACHE = new ConcurrentHashMap<>();

    private BlockLookup() {
    }

    public static Block<?> resolve(String identifier) {
        if (identifier == null) return null;

        String cacheKey = identifier.trim();
        Optional<Block<?>> cached = CACHE.get(cacheKey);
        if (cached != null) return cached.orElse(null);

        Block<?> resolved = resolveUncached(identifier);
        CACHE.put(cacheKey, Optional.ofNullable(resolved));
        return resolved;
    }

    public static boolean isValid(String identifier) {
        return resolve(identifier) != null;
    }

    public static void invalidate() {
        CACHE.clear();
    }

    public static String namedId(Block<?> block) {
        if (block == null) return null;

        try {
            NamespaceID namespaceId = block.namespaceId();
            if (namespaceId != null) return namespaceId.toString();
        } catch (Exception ignored) {
        }

        try {
            String key = block.getKey();
            if (key != null && !key.isBlank()) return key;
        } catch (Exception ignored) {
        }

        return Integer.toString(block.id());
    }

    private static Block<?> resolveUncached(String identifier) {
        String value = identifier.trim();
        if (value.isEmpty() || "0".equals(value) || "air".equalsIgnoreCase(value) || "minecraft:air".equalsIgnoreCase(value)) {
            return null;
        }

        try {
            if (value.matches("-?\\d+")) {
                int id = Integer.parseInt(value);
                if (id <= 0 || id >= Blocks.blocksList.length) return null;

                Block<?> block = Blocks.getBlock(id);
                return block == null || block == Blocks.AIR ? null : block;
            }

            String normalized = normalize(value);

            for (Block<?> block : Blocks.blocksList) {
                if (block == null || block == Blocks.AIR) continue;

                try {
                    if (matches(block, value, normalized)) return block;
                } catch (Exception ignored) {
                    // Skip blocks with incomplete registry data instead of aborting the whole lookup.
                }
            }
        } catch (Exception e) {
            OldLogo.LOGGER.warn("Ignoring invalid logo block identifier '{}': {}", identifier, e.getMessage());
        }

        return null;
    }

    static String normalize(String identifier) {
        String value = identifier.trim();

        if (value.regionMatches(true, 0, "minecraft:", 0, 10)) {
            value = value.substring(10);
        }
        if (value.regionMatches(true, 0, "tile.", 0, 5)) {
            value = value.substring(5);
        }
        if (value.length() > 5 && value.regionMatches(true, value.length() - 5, ".name", 0, 5)) {
            value = value.substring(0, value.length() - 5);
        }

        return value.toLowerCase();
    }

    private static boolean matches(Block<?> block, String raw, String normalized) {
        NamespaceID namespaceId = block.namespaceId();
        if (namespaceId != null) {
            if (raw.equalsIgnoreCase(namespaceId.toString())) return true;
            if (normalized.equalsIgnoreCase(namespaceId.value())) return true;
            if (normalized.equalsIgnoreCase(normalize(namespaceId.toString()))) return true;
        }

        String key = block.getKey();
        if (key != null) {
            if (raw.equalsIgnoreCase(key)) return true;
            if (normalized.equalsIgnoreCase(normalize(key))) return true;
        }

        return false;
    }
}
