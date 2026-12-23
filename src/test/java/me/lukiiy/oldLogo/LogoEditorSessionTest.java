package me.lukiiy.oldLogo;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class LogoEditorSessionTest {
    @TempDir
    Path tempDir;

    @Test
    void loadsRaggedRowsAndPreservesWhitespace() throws Exception {
        writeConfig("""
                {
                  "logo": { "lines": ["* *", "*", "  *"] },
                  "blocks": { "map": { "*": 1 } }
                }
                """);

        LogoEditorSession session = LogoEditorSession.open(new Config(tempDir.toFile(), "oldLogo"));
        assertEquals(3, session.width());
        assertEquals(3, session.height());
        assertEquals('*', session.cell(0, 0));
        assertEquals(' ', session.cell(1, 0));
        assertEquals('*', session.cell(2, 0));
        assertEquals(' ', session.cell(1, 1));
        assertEquals(' ', session.cell(0, 2));
        assertEquals('*', session.cell(2, 2));
    }

    @Test
    void paintsErasesAndRoundTripsLayoutAndPalette() throws Exception {
        Config config = new Config(tempDir.toFile(), "oldLogo");
        LogoEditorSession session = LogoEditorSession.open(config);
        Character dirt = session.addMaterial("minecraft:block/dirt");
        assertNotNull(dirt);

        session.beginStroke();
        session.selectBrush(dirt);
        session.paint(0, 0);
        session.endStroke();
        session.beginStroke();
        session.erase(1, 0);
        session.endStroke();

        assertEquals(LogoEditorSession.ApplyResult.SUCCESS, session.apply(id -> true));

        LogoEditorSession restored = LogoEditorSession.open(new Config(tempDir.toFile(), "oldLogo"));
        assertEquals(dirt.charValue(), restored.cell(0, 0));
        assertEquals(' ', restored.cell(1, 0));
        assertEquals("minecraft:block/dirt", restored.material(dirt));
        assertEquals("1", restored.material('*'));
    }

    @Test
    void resizesCanvasWithoutSilentTruncationOfExistingLargeLayouts() throws Exception {
        String wide = "*".repeat(70);
        writeConfig("""
                {
                  "logo": { "lines": ["%s"] },
                  "blocks": { "map": { "*": 1 } }
                }
                """.formatted(wide));

        LogoEditorSession session = LogoEditorSession.open(new Config(tempDir.toFile(), "oldLogo"));
        assertEquals(70, session.width());
        assertTrue(session.isAllowedSize(70, 1));
        assertFalse(session.resize(71, 1));
        assertTrue(session.resize(64, 1));
        assertEquals(64, session.width());
        assertFalse(session.isAllowedSize(65, 1));
    }

    @Test
    void assignsUniquePaletteCharacters() throws Exception {
        Config config = new Config(tempDir.toFile(), "oldLogo");
        LogoEditorSession session = LogoEditorSession.open(config);
        Character first = session.addMaterial("minecraft:block/dirt");
        Character second = session.addMaterial("minecraft:block/stone");

        assertNotNull(first);
        assertNotNull(second);
        assertNotEquals(first, second);
        assertNotEquals(' ', first);
        assertNotEquals(' ', second);
        assertNotEquals('*', first);
    }

    @Test
    void preservesExistingCustomMappingsAndUnknownFields() throws Exception {
        writeConfig("""
                {
                  "logo": { "lines": ["*#"] },
                  "blocks": { "map": { "*": 1, "#": "minecraft:stone", "A": "dirt" } },
                  "advanced": { "keep": true }
                }
                """);

        Config config = new Config(tempDir.toFile(), "oldLogo");
        LogoEditorSession session = LogoEditorSession.open(config);
        session.replaceMaterial('#', "minecraft:block/dirt");
        assertEquals(LogoEditorSession.ApplyResult.SUCCESS, session.apply(id -> true));

        JsonObject saved = JsonParser.parseString(Files.readString(tempDir.resolve("oldLogo.json"))).getAsJsonObject();
        JsonObject map = saved.getAsJsonObject("blocks").getAsJsonObject("map");
        assertEquals(1, map.get("*").getAsInt());
        assertEquals("minecraft:block/dirt", map.get("#").getAsString());
        assertEquals("dirt", map.get("A").getAsString());
        assertTrue(saved.getAsJsonObject("advanced").get("keep").getAsBoolean());
    }

    @Test
    void replacingMaterialKeepsCellsAndRemovingUsedMaterialRequiresReplacement() throws Exception {
        writeConfig("""
                {
                  "logo": { "lines": ["##"] },
                  "blocks": { "map": { "*": 1, "#": "minecraft:stone" } }
                }
                """);

        LogoEditorSession session = LogoEditorSession.open(new Config(tempDir.toFile(), "oldLogo"));
        assertTrue(session.replaceMaterial('#', "minecraft:block/dirt"));
        assertEquals('#', session.cell(0, 0));
        assertEquals("minecraft:block/dirt", session.material('#'));
        assertFalse(session.removeMaterial('#', null));
        assertTrue(session.removeMaterial('#', LogoEditorSession.EMPTY));
        assertEquals(' ', session.cell(0, 0));
        assertNull(session.material('#'));
    }

    @Test
    void undoAndRedoRestoreDrawingOperations() throws Exception {
        writeConfig("""
                {
                  "logo": { "lines": ["**"] },
                  "blocks": { "map": { "*": 1 } }
                }
                """);

        LogoEditorSession session = LogoEditorSession.open(new Config(tempDir.toFile(), "oldLogo"));
        char before = session.cell(0, 0);

        session.beginStroke();
        session.erase(0, 0);
        session.paint(0, 0);
        session.endStroke();
        session.beginStroke();
        session.erase(0, 0);
        session.endStroke();

        assertEquals(' ', session.cell(0, 0));
        assertTrue(session.undo());
        assertEquals(before, session.cell(0, 0));
        assertTrue(session.redo());
        assertEquals(' ', session.cell(0, 0));
    }

    @Test
    void cancelLeavesDiskUnchangedAndDonePersists() throws Exception {
        writeConfig("""
                {
                  "logo": { "lines": ["**"] },
                  "blocks": { "map": { "*": 1 } }
                }
                """);

        Config config = new Config(tempDir.toFile(), "oldLogo");
        String before = Files.readString(tempDir.resolve("oldLogo.json"));
        LogoEditorSession session = LogoEditorSession.open(config);
        session.beginStroke();
        session.erase(0, 0);
        session.endStroke();

        LogoEditorSession discarded = LogoEditorSession.open(new Config(tempDir.toFile(), "oldLogo"));
        assertEquals(before, Files.readString(tempDir.resolve("oldLogo.json")));
        assertEquals('*', discarded.cell(0, 0));

        assertEquals(LogoEditorSession.ApplyResult.SUCCESS, session.apply(id -> true));
        LogoEditorSession saved = LogoEditorSession.open(new Config(tempDir.toFile(), "oldLogo"));
        assertEquals(' ', saved.cell(0, 0));
    }

    @Test
    void preservesUnresolvedIdentifiers() throws Exception {
        writeConfig("""
                {
                  "logo": { "lines": ["?"] },
                  "blocks": { "map": { "*": 1, "?": "missing:block/unknown" } }
                }
                """);

        LogoEditorSession session = LogoEditorSession.open(new Config(tempDir.toFile(), "oldLogo"));
        assertEquals("missing:block/unknown", session.material('?'));
        session.beginStroke();
        session.paint(0, 0);
        session.endStroke();
        assertEquals(LogoEditorSession.ApplyResult.SUCCESS, session.apply(id -> true));

        JsonObject map = JsonParser.parseString(Files.readString(tempDir.resolve("oldLogo.json")))
                .getAsJsonObject()
                .getAsJsonObject("blocks")
                .getAsJsonObject("map");
        assertEquals("missing:block/unknown", map.get("?").getAsString());
    }

    @Test
    void remainsCompatibleWithExistingJsonConfigurations() throws Exception {
        writeConfig("""
                {
                  "logo": {
                    "lines": [" * ", "* *"],
                    "rotation": [15.0, 0.0, 0.0]
                  },
                  "blocks": { "map": { "*": 1 } },
                  "scrollingBackground": { "enabled": false }
                }
                """);

        Config config = new Config(tempDir.toFile(), "oldLogo");
        LogoEditorSession editor = LogoEditorSession.open(config);
        ConfigSession ordinary = ConfigSession.open(config);
        ordinary.shadow = false;
        assertEquals(ConfigSession.ApplyResult.SUCCESS, ordinary.applyOrdinary());
        assertEquals(LogoEditorSession.ApplyResult.SUCCESS, editor.apply(id -> true));

        JsonObject saved = JsonParser.parseString(Files.readString(tempDir.resolve("oldLogo.json"))).getAsJsonObject();
        assertEquals(" * ", saved.getAsJsonObject("logo").getAsJsonArray("lines").get(0).getAsString());
        assertFalse(saved.getAsJsonObject("logo").get("shadow").getAsBoolean());
        assertEquals(15.0, saved.getAsJsonObject("logo").getAsJsonArray("rotation").get(0).getAsDouble());
    }

    @Test
    void savingWithoutEditsPreservesRaggedRows() throws Exception {
        writeConfig("""
                {
                  "logo": { "lines": ["* *", "*", "  *"] },
                  "blocks": { "map": { "*": 1 } }
                }
                """);

        LogoEditorSession session = LogoEditorSession.open(new Config(tempDir.toFile(), "oldLogo"));
        assertEquals(LogoEditorSession.ApplyResult.SUCCESS, session.apply(id -> true));

        JsonObject saved = JsonParser.parseString(Files.readString(tempDir.resolve("oldLogo.json"))).getAsJsonObject();
        assertEquals("* *", saved.getAsJsonObject("logo").getAsJsonArray("lines").get(0).getAsString());
        assertEquals("*", saved.getAsJsonObject("logo").getAsJsonArray("lines").get(1).getAsString());
        assertEquals("  *", saved.getAsJsonObject("logo").getAsJsonArray("lines").get(2).getAsString());
    }

    private void writeConfig(String json) throws Exception {
        Files.writeString(tempDir.resolve("oldLogo.json"), json, StandardCharsets.UTF_8);
    }
}
