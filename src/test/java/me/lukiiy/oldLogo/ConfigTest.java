package me.lukiiy.oldLogo;

import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ConfigTest {
    @TempDir
    Path tempDir;

    @Test
    void writesDefaultsAndReloadsNestedValues() {
        Config config = new Config(tempDir.toFile(), "oldLogo");
        ConfigKey<String[]> logo = ConfigKey.stringArray(config, "logo.lines", new String[]{"AB", "C"});
        ConfigKey<Boolean> shadow = ConfigKey.bool(config, "logo.shadow", true);
        ConfigKey<Map<Character, String>> blocks = ConfigKey.charMap(config, "blocks.map", Map.of('*', "1"));

        assertArrayEquals(new String[]{"AB", "C"}, logo.get());
        assertTrue(shadow.get());
        assertEquals("1", blocks.get().get('*'));
        assertTrue(Files.exists(tempDir.resolve("oldLogo.json")));
    }

    @Test
    void keepsNumericBlockIdsAndAcceptsNamedIdentifiers() throws Exception {
        Path file = tempDir.resolve("oldLogo.json");
        Files.writeString(file, """
                {
                  "blocks": {
                    "map": {
                      "*": 1,
                      "#": "minecraft:stone",
                      "A": "dirt"
                    }
                  }
                }
                """, StandardCharsets.UTF_8);

        Config config = new Config(tempDir.toFile(), "oldLogo");
        ConfigKey<Map<Character, String>> blocks = ConfigKey.charMap(config, "blocks.map", Map.of('*', "1"));

        assertEquals("1", blocks.get().get('*'));
        assertEquals("minecraft:stone", blocks.get().get('#'));
        assertEquals("dirt", blocks.get().get('A'));
    }

    @Test
    void fallsBackWhenJsonIsMalformed() throws Exception {
        Files.writeString(tempDir.resolve("oldLogo.json"), "{ this is not json", StandardCharsets.UTF_8);

        Config config = new Config(tempDir.toFile(), "oldLogo");
        ConfigKey<Boolean> animation = ConfigKey.bool(config, "logo.animation.enabled", true);

        assertTrue(animation.get());
        assertTrue(Files.exists(tempDir.resolve("oldLogo.json.invalid")));
        assertEquals("{ this is not json", Files.readString(tempDir.resolve("oldLogo.json.invalid")));
    }

    @Test
    void saveReplacesTheConfigFileAtomically() throws Exception {
        Config config = new Config(tempDir.toFile(), "oldLogo");
        config.set("logo.shadow", new JsonPrimitive(false));

        assertTrue(Files.exists(tempDir.resolve("oldLogo.json")));
        assertFalse(Files.exists(tempDir.resolve("oldLogo.json.tmp")));
        assertFalse(JsonParser.parseString(Files.readString(tempDir.resolve("oldLogo.json")))
                .getAsJsonObject()
                .getAsJsonObject("logo")
                .get("shadow")
                .getAsBoolean());
    }

    @Test
    void fallsBackWhenValueTypesAreInvalid() throws Exception {
        Files.writeString(tempDir.resolve("oldLogo.json"), """
                {
                  "logo": {
                    "rotation": "nope",
                    "animation": { "speed": "fast" }
                  }
                }
                """, StandardCharsets.UTF_8);

        Config config = new Config(tempDir.toFile(), "oldLogo");
        ConfigKey<float[]> rotation = ConfigKey.floatArray(config, "logo.rotation", new float[]{15f, 0f, 0f});
        ConfigKey<Double> speed = ConfigKey.doubleVal(config, "logo.animation.speed", 1.0);

        assertArrayEquals(new float[]{15f, 0f, 0f}, rotation.get());
        assertEquals(1.0, speed.get());
    }
}
