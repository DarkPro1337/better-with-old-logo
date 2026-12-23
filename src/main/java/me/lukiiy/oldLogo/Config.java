package me.lukiiy.oldLogo;

import com.google.gson.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class Config {
    private static final Logger LOGGER = LoggerFactory.getLogger("oldlogo");
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private JsonObject jsonObj = new JsonObject();
    private final File file;

    public Config(File confDir, String fileName) {
        if (!confDir.exists()) confDir.mkdirs();

        this.file = new File(confDir, fileName + ".json");
        load();
    }

    public void load() {
        if (!file.exists()) {
            save();
            return;
        }

        try (InputStreamReader reader = new InputStreamReader(Files.newInputStream(file.toPath()), StandardCharsets.UTF_8)) {
            JsonElement parsed = gson.fromJson(reader, JsonElement.class);

            if (parsed != null && parsed.isJsonObject()) {
                jsonObj = parsed.getAsJsonObject();
            } else {
                backupInvalidFile();
                jsonObj = new JsonObject();
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load {}: {}", file.getName(), e.getMessage());
            backupInvalidFile();
            jsonObj = new JsonObject();
        }
    }

    public boolean save() {
        Path target = file.toPath();
        Path temp = target.resolveSibling(file.getName() + ".tmp");

        try {
            Path parent = target.getParent();
            if (parent != null) Files.createDirectories(parent);

            try (OutputStreamWriter writer = new OutputStreamWriter(Files.newOutputStream(temp), StandardCharsets.UTF_8)) {
                gson.toJson(jsonObj, writer);
            }

            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicFailed) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }

            return true;
        } catch (IOException e) {
            LOGGER.error("Failed to save {}: {}", file.getName(), e.getMessage());
            try {
                Files.deleteIfExists(temp);
            } catch (IOException ignored) {
            }
            return false;
        }
    }

    private void backupInvalidFile() {
        try {
            Path backup = file.toPath().resolveSibling(file.getName() + ".invalid");
            Files.copy(file.toPath(), backup, StandardCopyOption.REPLACE_EXISTING);
            LOGGER.warn("Backed up unreadable {} to {}", file.getName(), backup.getFileName());
        } catch (Exception e) {
            LOGGER.error("Could not back up {}: {}", file.getName(), e.getMessage());
        }
    }

    public File getFile() {
        return file;
    }

    public boolean has(String key) {
        return get(key) != null;
    }

    public JsonElement get(String key) {
        String[] parts = key.split("\\.");
        JsonElement current = jsonObj;

        for (String part : parts) {
            if (!current.isJsonObject()) return null;

            current = current.getAsJsonObject().get(part);
            if (current == null) return null;
        }

        return current;
    }

    public void set(String key, JsonElement value) {
        setWithoutSave(key, value);
        save();
    }

    public void setWithoutSave(String key, JsonElement value) {
        JsonObject parent = getObjectPath(key);
        String leaf = key.substring(key.lastIndexOf('.') + 1);

        parent.add(leaf, value);
    }

    public void setIfAbsent(String key, JsonElement value) {
        if (has(key)) return;

        set(key, value);
    }

    private JsonObject getObjectPath(String key) {
        String[] parts = key.split("\\.");
        JsonObject current = jsonObj;

        for (int i = 0; i < parts.length - 1; i++) {
            String part = parts[i];

            JsonElement next = current.get(part);
            if (next == null || !next.isJsonObject()) {
                JsonObject created = new JsonObject();

                current.add(part, created);
                current = created;
            } else {
                current = next.getAsJsonObject();
            }
        }

        return current;
    }
}
