package me.lukiiy.oldLogo;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

public final class LogoEditorSession {
    public static final char EMPTY = ' ';
    public static final int MAX_NEW_WIDTH = 64;
    public static final int MAX_NEW_HEIGHT = 32;
    public static final int MIN_SIZE = 1;

    private static final String CHAR_POOL;

    static {
        StringBuilder pool = new StringBuilder();
        pool.append(ConfigSession.DEFAULT_MATERIAL_CHAR);
        for (char c = 'A'; c <= 'Z'; c++) pool.append(c);
        for (char c = 'a'; c <= 'z'; c++) pool.append(c);
        for (char c = '0'; c <= '9'; c++) pool.append(c);
        for (char c = '!'; c <= '~'; c++) {
            if (c != EMPTY && pool.indexOf(String.valueOf(c)) < 0) pool.append(c);
        }
        CHAR_POOL = pool.toString();
    }

    private final Config config;
    private char[][] cells;
    private int width;
    private int height;
    private String[] originalLines = new String[0];
    private final LinkedHashMap<Character, String> palette = new LinkedHashMap<>();
    private char brush = ConfigSession.DEFAULT_MATERIAL_CHAR;
    private final Deque<Snapshot> undo = new ArrayDeque<>();
    private final Deque<Snapshot> redo = new ArrayDeque<>();
    private Snapshot strokeStart;
    private boolean dirty;

    public enum ApplyResult {
        SUCCESS,
        INVALID,
        SAVE_FAILED
    }

    private LogoEditorSession(Config config) {
        this.config = config;
        loadFromConfig();
    }

    public static LogoEditorSession open(Config config) {
        return new LogoEditorSession(config);
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public char brush() {
        return brush;
    }

    public boolean dirty() {
        return dirty;
    }

    public char cell(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) return EMPTY;
        return cells[y][x];
    }

    public Map<Character, String> palette() {
        return Map.copyOf(palette);
    }

    public List<Character> paletteOrder() {
        return new ArrayList<>(palette.keySet());
    }

    public String material(char character) {
        return palette.get(character);
    }

    public boolean canUndo() {
        return !undo.isEmpty();
    }

    public boolean canRedo() {
        return !redo.isEmpty();
    }

    public void selectBrush(char character) {
        if (palette.containsKey(character)) brush = character;
    }

    public void beginStroke() {
        if (strokeStart == null) strokeStart = snapshot();
    }

    public boolean paint(int x, int y) {
        return setCell(x, y, brush);
    }

    public boolean erase(int x, int y) {
        return setCell(x, y, EMPTY);
    }

    public void endStroke() {
        if (strokeStart == null) return;

        if (!sameCells(strokeStart, snapshot())) {
            undo.push(strokeStart);
            redo.clear();
            dirty = true;
        }

        strokeStart = null;
    }

    public boolean resize(int newWidth, int newHeight) {
        newWidth = Math.max(MIN_SIZE, newWidth);
        newHeight = Math.max(MIN_SIZE, newHeight);
        if (newWidth == width && newHeight == height) return false;
        if (!isAllowedSize(newWidth, newHeight)) return false;

        pushUndo();
        char[][] next = emptyGrid(newWidth, newHeight);
        int copyWidth = Math.min(width, newWidth);
        int copyHeight = Math.min(height, newHeight);

        for (int y = 0; y < copyHeight; y++) {
            System.arraycopy(cells[y], 0, next[y], 0, copyWidth);
        }

        cells = next;
        width = newWidth;
        height = newHeight;
        dirty = true;
        return true;
    }

    public boolean wouldLoseCells(int newWidth, int newHeight) {
        if (newWidth >= width && newHeight >= height) return false;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if ((x >= newWidth || y >= newHeight) && cells[y][x] != EMPTY) return true;
            }
        }

        return false;
    }

    public boolean isAllowedSize(int newWidth, int newHeight) {
        int maxWidth = Math.max(MAX_NEW_WIDTH, width);
        int maxHeight = Math.max(MAX_NEW_HEIGHT, height);
        return newWidth >= MIN_SIZE && newHeight >= MIN_SIZE && newWidth <= maxWidth && newHeight <= maxHeight;
    }

    public void clearCanvas() {
        pushUndo();
        cells = emptyGrid(width, height);
        dirty = true;
    }

    public void restoreDefaultLayout() {
        pushUndo();
        originalLines = ConfigSession.DEFAULT_LOGO.clone();
        loadLines(originalLines);
        if (!palette.containsKey(ConfigSession.DEFAULT_MATERIAL_CHAR)) {
            palette.put(ConfigSession.DEFAULT_MATERIAL_CHAR, ConfigSession.DEFAULT_MATERIAL);
        }
        brush = ConfigSession.DEFAULT_MATERIAL_CHAR;
        dirty = true;
    }

    public Character addMaterial(String identifier) {
        if (identifier == null || identifier.isBlank()) return null;

        Character assigned = nextFreeCharacter();
        if (assigned == null) return null;

        pushUndo();
        palette.put(assigned, identifier.trim());
        brush = assigned;
        dirty = true;
        return assigned;
    }

    public boolean replaceMaterial(char character, String identifier) {
        if (!palette.containsKey(character) || identifier == null || identifier.isBlank()) return false;
        if (identifier.trim().equals(palette.get(character))) return false;

        pushUndo();
        palette.put(character, identifier.trim());
        dirty = true;
        return true;
    }

    public boolean isMaterialUsed(char character) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (cells[y][x] == character) return true;
            }
        }
        return false;
    }

    public boolean removeMaterial(char character, Character replacement) {
        if (!palette.containsKey(character) || palette.size() <= 1) return false;
        if (isMaterialUsed(character) && (replacement == null || replacement == character || (!palette.containsKey(replacement) && replacement != EMPTY))) {
            return false;
        }

        pushUndo();
        if (isMaterialUsed(character)) {
            char fill = replacement == null ? EMPTY : replacement;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    if (cells[y][x] == character) cells[y][x] = fill;
                }
            }
        }

        palette.remove(character);
        if (brush == character) brush = palette.keySet().iterator().next();
        dirty = true;
        return true;
    }

    public boolean undo() {
        if (undo.isEmpty()) return false;

        redo.push(snapshot());
        restore(undo.pop());
        dirty = true;
        return true;
    }

    public boolean redo() {
        if (redo.isEmpty()) return false;

        undo.push(snapshot());
        restore(redo.pop());
        dirty = true;
        return true;
    }

    public String[] lines() {
        String[] lines = new String[height];
        for (int y = 0; y < height; y++) {
            lines[y] = new String(cells[y]);
        }
        return lines;
    }

    public boolean isValid(Predicate<String> knownBlock) {
        if (width < MIN_SIZE || height < MIN_SIZE) return false;
        if (palette.isEmpty()) return false;

        Set<Character> seen = new LinkedHashSet<>();
        for (Map.Entry<Character, String> entry : palette.entrySet()) {
            char character = entry.getKey();
            String identifier = entry.getValue();
            if (character == EMPTY || !seen.add(character)) return false;
            if (identifier == null || identifier.isBlank()) return false;
        }

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                char character = cells[y][x];
                if (character != EMPTY && !palette.containsKey(character)) return false;
            }
        }

        return true;
    }

    public ApplyResult apply(Predicate<String> knownBlock) {
        if (!isValid(knownBlock)) return ApplyResult.INVALID;

        config.setWithoutSave("logo.lines", serializeLines());
        config.setWithoutSave("blocks.map", serializeMap());

        if (!config.save()) {
            config.load();
            return ApplyResult.SAVE_FAILED;
        }

        dirty = false;
        return ApplyResult.SUCCESS;
    }

    Character nextFreeCharacter() {
        for (int i = 0; i < CHAR_POOL.length(); i++) {
            char candidate = CHAR_POOL.charAt(i);
            if (candidate != EMPTY && !palette.containsKey(candidate)) return candidate;
        }
        return null;
    }

    private boolean setCell(int x, int y, char value) {
        if (x < 0 || y < 0 || x >= width || y >= height) return false;
        if (value != EMPTY && !palette.containsKey(value)) return false;
        if (cells[y][x] == value) return false;

        cells[y][x] = value;
        dirty = true;
        return true;
    }

    private void loadFromConfig() {
        palette.clear();
        palette.putAll(readMap());
        if (palette.isEmpty()) palette.put(ConfigSession.DEFAULT_MATERIAL_CHAR, ConfigSession.DEFAULT_MATERIAL);

        String[] lines = readLines();
        originalLines = lines == null ? new String[0] : lines.clone();
        loadLines(lines);
        brush = palette.containsKey(ConfigSession.DEFAULT_MATERIAL_CHAR)
                ? ConfigSession.DEFAULT_MATERIAL_CHAR
                : palette.keySet().iterator().next();
        dirty = false;
        undo.clear();
        redo.clear();
    }

    private void loadLines(String[] lines) {
        int loadedWidth = Math.max(MIN_SIZE, LogoLayout.width(lines));
        int loadedHeight = Math.max(MIN_SIZE, LogoLayout.height(lines));
        width = loadedWidth;
        height = loadedHeight;
        cells = emptyGrid(width, height);

        if (lines == null) return;

        for (int y = 0; y < lines.length; y++) {
            String row = lines[y] == null ? "" : lines[y];
            for (int x = 0; x < row.length(); x++) {
                cells[y][x] = row.charAt(x);
            }
        }
    }

    private String[] readLines() {
        var raw = config.get("logo.lines");
        if (raw == null || !raw.isJsonArray()) return ConfigSession.DEFAULT_LOGO.clone();

        JsonArray array = raw.getAsJsonArray();
        String[] lines = new String[array.size()];
        for (int i = 0; i < array.size(); i++) {
            lines[i] = array.get(i) == null || array.get(i).isJsonNull() ? "" : array.get(i).getAsString();
        }
        return lines;
    }

    private Map<Character, String> readMap() {
        Map<Character, String> map = new LinkedHashMap<>();
        var raw = config.get("blocks.map");
        if (raw == null || !raw.isJsonObject()) {
            map.put(ConfigSession.DEFAULT_MATERIAL_CHAR, ConfigSession.DEFAULT_MATERIAL);
            return map;
        }

        JsonObject obj = raw.getAsJsonObject();
        for (Map.Entry<String, com.google.gson.JsonElement> entry : obj.entrySet()) {
            String key = entry.getKey();
            var value = entry.getValue();
            if (key.length() != 1 || key.charAt(0) == EMPTY || value == null || !value.isJsonPrimitive()) continue;

            var primitive = value.getAsJsonPrimitive();
            if (primitive.isNumber()) map.put(key.charAt(0), Integer.toString(primitive.getAsInt()));
            else if (primitive.isString()) map.put(key.charAt(0), primitive.getAsString());
        }

        if (!map.containsKey(ConfigSession.DEFAULT_MATERIAL_CHAR)) {
            map.put(ConfigSession.DEFAULT_MATERIAL_CHAR, ConfigSession.DEFAULT_MATERIAL);
        }
        return map;
    }

    private JsonArray serializeLines() {
        JsonArray array = new JsonArray();
        for (int y = 0; y < height; y++) {
            array.add(serializeRow(y));
        }
        return array;
    }

    private String serializeRow(int y) {
        if (y < originalLines.length && rowMatchesOriginal(y, originalLines[y])) {
            return originalLines[y] == null ? "" : originalLines[y];
        }

        int lastOccupied = -1;
        for (int x = 0; x < width; x++) {
            if (cells[y][x] != EMPTY) lastOccupied = x;
        }
        if (lastOccupied < 0) return "";
        return new String(cells[y], 0, lastOccupied + 1);
    }

    private boolean rowMatchesOriginal(int y, String original) {
        String row = original == null ? "" : original;
        for (int x = 0; x < width; x++) {
            char expected = x < row.length() ? row.charAt(x) : EMPTY;
            if (cells[y][x] != expected) return false;
        }
        return row.length() <= width;
    }

    private JsonObject serializeMap() {
        JsonObject obj = new JsonObject();
        for (Map.Entry<Character, String> entry : palette.entrySet()) {
            String value = entry.getValue();
            if (value != null && value.matches("-?\\d+")) obj.addProperty(String.valueOf(entry.getKey()), Integer.parseInt(value));
            else obj.addProperty(String.valueOf(entry.getKey()), value);
        }
        return obj;
    }

    private void pushUndo() {
        undo.push(snapshot());
        redo.clear();
    }

    private Snapshot snapshot() {
        char[][] copy = new char[height][width];
        for (int y = 0; y < height; y++) System.arraycopy(cells[y], 0, copy[y], 0, width);
        return new Snapshot(width, height, copy, new LinkedHashMap<>(palette), brush, originalLines.clone());
    }

    private void restore(Snapshot snapshot) {
        width = snapshot.width;
        height = snapshot.height;
        cells = snapshot.cells;
        palette.clear();
        palette.putAll(snapshot.palette);
        brush = snapshot.brush;
        originalLines = snapshot.originalLines.clone();
    }

    private static boolean sameCells(Snapshot left, Snapshot right) {
        if (left.width != right.width || left.height != right.height) return false;
        if (!left.palette.equals(right.palette)) return false;
        for (int y = 0; y < left.height; y++) {
            for (int x = 0; x < left.width; x++) {
                if (left.cells[y][x] != right.cells[y][x]) return false;
            }
        }
        return true;
    }

    private static char[][] emptyGrid(int width, int height) {
        char[][] grid = new char[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) grid[y][x] = EMPTY;
        }
        return grid;
    }

    private record Snapshot(int width, int height, char[][] cells, LinkedHashMap<Character, String> palette, char brush, String[] originalLines) {
    }
}
