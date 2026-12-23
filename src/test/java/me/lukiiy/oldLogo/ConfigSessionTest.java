package me.lukiiy.oldLogo;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ConfigSessionTest {
    private static final Set<String> VALID_BLOCKS = Set.of("1", "minecraft:stone", "minecraft:dirt", "dirt");

    @TempDir
    Path tempDir;

    @Test
    void openingLoadsCurrentSettingsWithoutWriting() throws Exception {
        writeConfig("""
                {
                  "logo": {
                    "animation": { "enabled": false, "speed": 2.5 },
                    "shadow": false,
                    "rotation": [20.0, 5.0, -10.0]
                  },
                  "blocks": {
                    "inverted": false,
                    "map": { "*": "minecraft:dirt" }
                  },
                  "scrollingBackground": { "enabled": true, "speed": 0.4, "onlyTitle": true }
                }
                """);

        Config config = new Config(tempDir.toFile(), "oldLogo");
        String before = Files.readString(tempDir.resolve("oldLogo.json"));
        ConfigSession session = ConfigSession.open(config);

        assertFalse(session.animation);
        assertEquals(2.5, session.animationSpeed);
        assertFalse(session.shadow);
        assertFalse(session.inverted);
        assertEquals("minecraft:dirt", session.material);
        assertEquals(20f, session.rotationX);
        assertEquals(5f, session.rotationY);
        assertEquals(-10f, session.rotationZ);
        assertTrue(session.scrolling);
        assertEquals(0.4, session.scrollingSpeed);
        assertTrue(session.onlyTitle);
        assertEquals(ConfigSession.DEFAULT_MODE, session.mode);
        assertEquals(before, Files.readString(tempDir.resolve("oldLogo.json")));
    }

    @Test
    void cancelLeavesDiskUnchanged() throws Exception {
        Config config = new Config(tempDir.toFile(), "oldLogo");
        ConfigSession session = ConfigSession.open(config);
        session.animation = false;
        session.shadow = false;
        session.material = "minecraft:dirt";

        Config reloaded = new Config(tempDir.toFile(), "oldLogo");
        ConfigSession restored = ConfigSession.open(reloaded);

        assertTrue(restored.animation);
        assertTrue(restored.shadow);
        assertEquals("1", restored.material);
    }

    @Test
    void applyPersistsEditedValues() throws Exception {
        Config config = new Config(tempDir.toFile(), "oldLogo");
        ConfigSession session = ConfigSession.open(config);
        session.animation = false;
        session.animationSpeed = 1.75;
        session.shadow = false;
        session.inverted = false;
        session.material = "minecraft:dirt";
        session.rotationX = 30f;
        session.rotationY = 12f;
        session.rotationZ = -8f;
        session.scrolling = true;
        session.scrollingSpeed = 0.35;
        session.onlyTitle = true;
        session.mode = LogoMode.CLASSIC.id();

        assertEquals(ConfigSession.ApplyResult.SUCCESS, session.apply(VALID_BLOCKS::contains));

        Config reloaded = new Config(tempDir.toFile(), "oldLogo");
        ConfigSession restored = ConfigSession.open(reloaded);
        assertFalse(restored.animation);
        assertEquals(1.75, restored.animationSpeed);
        assertFalse(restored.shadow);
        assertFalse(restored.inverted);
        assertEquals("minecraft:dirt", restored.material);
        assertEquals(30f, restored.rotationX);
        assertEquals(12f, restored.rotationY);
        assertEquals(-8f, restored.rotationZ);
        assertTrue(restored.scrolling);
        assertEquals(0.35, restored.scrollingSpeed);
        assertTrue(restored.onlyTitle);
        assertEquals(LogoMode.CLASSIC.id(), restored.mode);
    }

    @Test
    void resetRestoresEditableDefaultsWithoutTouchingDisk() throws Exception {
        writeConfig("""
                {
                  "logo": {
                    "lines": ["CUSTOM"],
                    "animation": { "enabled": false, "speed": 3.0 },
                    "shadow": false,
                    "rotation": [40.0, 1.0, 2.0]
                  },
                  "blocks": {
                    "inverted": false,
                    "map": { "*": "minecraft:dirt", "#": "minecraft:stone" }
                  },
                  "scrollingBackground": { "enabled": true, "speed": 0.8, "onlyTitle": true },
                  "advanced": { "keep": true }
                }
                """);

        Config config = new Config(tempDir.toFile(), "oldLogo");
        String before = Files.readString(tempDir.resolve("oldLogo.json"));
        ConfigSession session = ConfigSession.open(config);
        session.resetToDefaults();

        assertTrue(session.animation);
        assertEquals(1.0, session.animationSpeed);
        assertTrue(session.shadow);
        assertTrue(session.inverted);
        assertEquals("1", session.material);
        assertEquals(15f, session.rotationX);
        assertEquals(0f, session.rotationY);
        assertEquals(0f, session.rotationZ);
        assertFalse(session.scrolling);
        assertEquals(0.1, session.scrollingSpeed);
        assertFalse(session.onlyTitle);
        assertEquals(ConfigSession.DEFAULT_MODE, session.mode);
        assertEquals("minecraft:stone", session.preservedMappings().get('#'));
        assertEquals(before, Files.readString(tempDir.resolve("oldLogo.json")));
    }

    @Test
    void invalidSettingsAreRejected() throws Exception {
        Config config = new Config(tempDir.toFile(), "oldLogo");
        ConfigSession session = ConfigSession.open(config);
        session.animationSpeed = 0;
        assertEquals(ConfigSession.ApplyResult.INVALID, session.apply(VALID_BLOCKS::contains));

        session.animationSpeed = 1.0;
        session.material = "not_a_block";
        assertEquals(ConfigSession.ApplyResult.INVALID, session.apply(VALID_BLOCKS::contains));

        session.material = "1";
        session.scrollingSpeed = Double.NaN;
        assertEquals(ConfigSession.ApplyResult.INVALID, session.apply(VALID_BLOCKS::contains));

        ConfigSession restored = ConfigSession.open(new Config(tempDir.toFile(), "oldLogo"));
        assertEquals(1.0, restored.animationSpeed);
        assertEquals("1", restored.material);
    }

    @Test
    void preservesUnknownAdvancedFieldsAndCustomLogoLines() throws Exception {
        writeConfig("""
                {
                  "logo": {
                    "lines": ["CUSTOM", "LOGO"],
                    "animation": { "enabled": true, "speed": 1.0 }
                  },
                  "blocks": { "map": { "*": 1 } },
                  "advanced": { "keep": true, "note": "untouched" }
                }
                """);

        Config config = new Config(tempDir.toFile(), "oldLogo");
        ConfigSession session = ConfigSession.open(config);
        session.shadow = false;
        assertEquals(ConfigSession.ApplyResult.SUCCESS, session.apply(VALID_BLOCKS::contains));

        JsonObject saved = JsonParser.parseString(Files.readString(tempDir.resolve("oldLogo.json"))).getAsJsonObject();
        assertEquals("CUSTOM", saved.getAsJsonObject("logo").getAsJsonArray("lines").get(0).getAsString());
        assertEquals("LOGO", saved.getAsJsonObject("logo").getAsJsonArray("lines").get(1).getAsString());
        assertEquals(ConfigSession.DEFAULT_MODE, saved.getAsJsonObject("logo").get("mode").getAsString());
        assertTrue(saved.getAsJsonObject("advanced").get("keep").getAsBoolean());
        assertEquals("untouched", saved.getAsJsonObject("advanced").get("note").getAsString());
        assertFalse(saved.getAsJsonObject("logo").get("shadow").getAsBoolean());
    }

    @Test
    void preservesCustomCharacterMappingsWhenChangingDefaultMaterial() throws Exception {
        writeConfig("""
                {
                  "blocks": {
                    "map": {
                      "*": 1,
                      "#": "minecraft:stone",
                      "A": "dirt"
                    }
                  }
                }
                """);

        Config config = new Config(tempDir.toFile(), "oldLogo");
        ConfigSession session = ConfigSession.open(config);
        session.material = "minecraft:dirt";
        assertEquals(ConfigSession.ApplyResult.SUCCESS, session.apply(VALID_BLOCKS::contains));

        JsonObject map = JsonParser.parseString(Files.readString(tempDir.resolve("oldLogo.json")))
                .getAsJsonObject()
                .getAsJsonObject("blocks")
                .getAsJsonObject("map");
        assertEquals("minecraft:dirt", map.get("*").getAsString());
        assertEquals("minecraft:stone", map.get("#").getAsString());
        assertEquals("dirt", map.get("A").getAsString());
    }

    @Test
    void keepsOutOfRangeValuesUntilTheSliderMoves() throws Exception {
        writeConfig("""
                {
                  "logo": {
                    "animation": { "enabled": true, "speed": 8.0 },
                    "rotation": [270.0, 0.0, 0.0]
                  }
                }
                """);

        Config config = new Config(tempDir.toFile(), "oldLogo");
        ConfigSession session = ConfigSession.open(config);
        assertEquals(8.0, session.animationSpeed);
        assertEquals(270f, session.rotationX);
        assertEquals(1f, ConfigSession.toSlider(session.animationSpeed, ConfigSession.ANIMATION_SPEED_MIN, ConfigSession.ANIMATION_SPEED_MAX));

        assertEquals(ConfigSession.ApplyResult.SUCCESS, session.apply(VALID_BLOCKS::contains));
        ConfigSession restored = ConfigSession.open(new Config(tempDir.toFile(), "oldLogo"));
        assertEquals(8.0, restored.animationSpeed);
        assertEquals(270f, restored.rotationX);
    }

    @Test
    void missingModeKeepsCustomLayoutsAndDefaultsToCustom() throws Exception {
        writeConfig("""
                {
                  "logo": {
                    "lines": ["CUSTOM", "LOGO"]
                  },
                  "blocks": { "map": { "*": 1 } }
                }
                """);

        Config config = new Config(tempDir.toFile(), "oldLogo");
        ConfigSession session = ConfigSession.open(config);

        assertEquals(ConfigSession.DEFAULT_MODE, session.mode);
        session.shadow = false;
        assertEquals(ConfigSession.ApplyResult.SUCCESS, session.applyOrdinary());

        JsonObject saved = JsonParser.parseString(Files.readString(tempDir.resolve("oldLogo.json"))).getAsJsonObject();
        assertEquals("CUSTOM", saved.getAsJsonObject("logo").getAsJsonArray("lines").get(0).getAsString());
        assertEquals("LOGO", saved.getAsJsonObject("logo").getAsJsonArray("lines").get(1).getAsString());
        assertEquals(ConfigSession.DEFAULT_MODE, saved.getAsJsonObject("logo").get("mode").getAsString());
    }

    @Test
    void saveFailureIsNotReportedAsSuccess() throws Exception {
        Config config = new Config(tempDir.toFile(), "oldLogo");
        ConfigSession session = ConfigSession.open(config);
        session.shadow = false;

        Path file = tempDir.resolve("oldLogo.json");
        String original = Files.readString(file);
        Path tempFile = tempDir.resolve("oldLogo.json.tmp");
        Files.createDirectory(tempFile);
        try {
            assertEquals(ConfigSession.ApplyResult.SAVE_FAILED, session.apply(VALID_BLOCKS::contains));
            assertFalse(session.shadow);
            assertEquals(original, Files.readString(file));
        } finally {
            Files.deleteIfExists(tempFile);
        }

        ConfigSession restored = ConfigSession.open(new Config(tempDir.toFile(), "oldLogo"));
        assertTrue(restored.shadow);
    }

    private void writeConfig(String json) throws Exception {
        Files.writeString(tempDir.resolve("oldLogo.json"), json, StandardCharsets.UTF_8);
    }
}
