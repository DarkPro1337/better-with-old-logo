package me.lukiiy.oldLogo;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BlockLookupTest {
    @Test
    void normalizesNamedBlockIdentifiers() {
        assertEquals("dirt", BlockLookup.normalize("minecraft:dirt"));
        assertEquals("dirt", BlockLookup.normalize("DIRT"));
        assertEquals("dirt", BlockLookup.normalize("tile.dirt"));
        assertEquals("dirt", BlockLookup.normalize("tile.dirt.name"));
        assertEquals("stone", BlockLookup.normalize("minecraft:stone"));
    }
}
