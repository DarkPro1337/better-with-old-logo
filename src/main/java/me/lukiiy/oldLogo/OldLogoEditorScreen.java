package me.lukiiy.oldLogo;

import net.minecraft.client.gui.ButtonElement;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.TextFieldElement;
import net.minecraft.client.gui.TooltipElement;
import net.minecraft.core.block.Block;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class OldLogoEditorScreen extends Screen {
    private static final int ID_UNDO = 1;
    private static final int ID_REDO = 2;
    private static final int ID_CLEAR = 3;
    private static final int ID_RESTORE = 4;
    private static final int ID_ADD = 5;
    private static final int ID_REPLACE = 6;
    private static final int ID_REMOVE = 7;
    private static final int ID_DONE = 8;
    private static final int ID_CANCEL = 9;
    private static final int ID_ZOOM_IN = 10;
    private static final int ID_ZOOM_OUT = 11;
    private static final int ID_FIT = 12;

    private final LogoEditorSession session;
    private final Map<Character, BlockIcons.Entry> entryCache = new HashMap<>();
    private TextFieldElement widthField;
    private TextFieldElement heightField;
    private TooltipElement tooltipElement;
    private int cellSize = 12;
    private int canvasScrollX;
    private int canvasScrollY;
    private int paletteScroll;
    private boolean painting;
    private boolean erasing;
    private boolean fitted;
    private String status = "";
    private BlockIcons.Entry hoveredPalette;
    private BlockIcons.Entry hoveredCell;
    private int lastMouseX;
    private int lastMouseY;
    private int cachedPaletteGeneration = Integer.MIN_VALUE;

    public OldLogoEditorScreen(Screen parent) {
        this(parent, openSession());
    }

    public OldLogoEditorScreen(Screen parent, LogoEditorSession session) {
        super(parent);
        this.session = session;
    }

    public LogoEditorSession session() {
        return session;
    }

    @Override
    public void init() {
        Keyboard.enableRepeatEvents(true);
        tooltipElement = new TooltipElement(mc);

        int fieldWidth = 28;
        int labelY = 18;
        int widthLabelX = 6;
        int widthFieldX = widthLabelX + fontRenderer.stringWidth(OldLogoLang.translate("oldlogo.editor.width")) + 4;
        int heightLabelX = widthFieldX + fieldWidth + 8;
        int heightFieldX = heightLabelX + fontRenderer.stringWidth(OldLogoLang.translate("oldlogo.editor.height")) + 4;

        widthField = new TextFieldElement(this, fontRenderer, widthFieldX, labelY, fieldWidth, 16, "", Integer.toString(session.width()));
        heightField = new TextFieldElement(this, fontRenderer, heightFieldX, labelY, fieldWidth, 16, "", Integer.toString(session.height()));
        widthField.setMaxStringLength(3);
        heightField.setMaxStringLength(3);

        int zoomX = heightFieldX + fieldWidth + 6;
        add(new ButtonElement(ID_ZOOM_OUT, zoomX, labelY, 16, 16, "-"));
        add(new ButtonElement(ID_ZOOM_IN, zoomX + 18, labelY, 16, 16, "+"));
        int fitWidth = Math.max(28, fontRenderer.stringWidth(OldLogoLang.translate("oldlogo.editor.fit")) + 10);
        add(new ButtonElement(ID_FIT, zoomX + 36, labelY, fitWidth, 16, OldLogoLang.translate("oldlogo.editor.fit")));

        layoutFooterButtons();
        layoutPaletteButtons();

        if (!fitted) {
            fitCanvas();
            fitted = true;
        }
        clampScroll();
    }

    @Override
    public void tick() {
        if (widthField != null) widthField.updateCursorCounter();
        if (heightField != null) heightField.updateCursorCounter();
    }

    @Override
    public void updateEvents() {
        super.updateEvents();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            if (lastMouseX >= paletteX()) {
                paletteScroll -= Integer.signum(wheel);
            } else if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT) || Keyboard.isKeyDown(Keyboard.KEY_RSHIFT)) {
                canvasScrollX -= Integer.signum(wheel) * Math.max(8, cellSize);
            } else {
                canvasScrollY -= Integer.signum(wheel) * Math.max(8, cellSize);
            }
            clampScroll();
        }

        handleDrag();
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        renderBackground();
        drawStringCenteredShadow(fontRenderer, OldLogoLang.translate("oldlogo.editor.title"), width / 2, 6, 0xFFFFFF);

        int widthLabelX = 6;
        drawStringNoShadow(fontRenderer, OldLogoLang.translate("oldlogo.editor.width"), widthLabelX, 22, 0xA0A0A0);
        int heightLabelX = widthField.xPosition + widthField.width + 8;
        drawStringNoShadow(fontRenderer, OldLogoLang.translate("oldlogo.editor.height"), heightLabelX, 22, 0xA0A0A0);
        if (widthField != null) widthField.drawTextBox();
        if (heightField != null) heightField.drawTextBox();

        drawCanvas(mouseX, mouseY);
        drawPalette(mouseX, mouseY);

        if (!status.isEmpty()) {
            drawStringNoShadow(fontRenderer, trim(status, canvasRight() - canvasLeft()), canvasLeft(), canvasBottom() + 2, 0xFF5555);
        }

        super.render(mouseX, mouseY, delta);

        BlockIcons.Entry tooltip = hoveredPalette != null ? hoveredPalette : hoveredCell;
        if (tooltip != null && tooltipElement != null) {
            tooltipElement.render(tooltip.name() + "\n" + tooltip.namedId(), mouseX, mouseY, width, height);
        }
    }

    @Override
    public void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (widthField != null) widthField.mouseClicked(mouseX, mouseY, mouseButton);
        if (heightField != null) heightField.mouseClicked(mouseX, mouseY, mouseButton);

        if (applySizeFromFields()) {
            refreshSizeFields();
        }
        if (mc.currentScreen != this) return;

        Character paletteChar = paletteCharAt(mouseX, mouseY);
        if (paletteChar != null && mouseButton == 0) {
            session.selectBrush(paletteChar);
            return;
        }

        int[] cell = cellAt(mouseX, mouseY);
        if (cell == null) return;

        session.beginStroke();
        if (mouseButton == 0) {
            painting = true;
            session.paint(cell[0], cell[1]);
        } else if (mouseButton == 1) {
            erasing = true;
            session.erase(cell[0], cell[1]);
        }
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY, int mouseButton) {
        super.mouseReleased(mouseX, mouseY, mouseButton);
        painting = false;
        erasing = false;
        session.endStroke();
    }

    @Override
    protected void buttonClicked(ButtonElement button) {
        switch (button.id) {
            case ID_UNDO -> session.undo();
            case ID_REDO -> session.redo();
            case ID_CLEAR -> confirm(OldLogoLang.translate("oldlogo.editor.clear.title"), OldLogoLang.translate("oldlogo.editor.clear.message"), () -> {
                session.clearCanvas();
                mc.displayScreen(this);
            });
            case ID_RESTORE -> confirm(OldLogoLang.translate("oldlogo.editor.restore.title"), OldLogoLang.translate("oldlogo.editor.restore.message"), () -> {
                session.restoreDefaultLayout();
                refreshSizeFields();
                fitted = false;
                mc.displayScreen(this);
            });
            case ID_ADD -> openPicker(entry -> session.addMaterial(entry.namedId()));
            case ID_REPLACE -> openPicker(entry -> session.replaceMaterial(session.brush(), entry.namedId()));
            case ID_REMOVE -> removeSelectedMaterial();
            case ID_DONE -> saveAndClose();
            case ID_CANCEL -> closeWithoutSaving();
            case ID_ZOOM_IN -> cellSize = Math.min(24, cellSize + 2);
            case ID_ZOOM_OUT -> cellSize = Math.max(6, cellSize - 2);
            case ID_FIT -> fitCanvas();
            default -> {
            }
        }
        clampScroll();
        refreshEntryCache();
    }

    @Override
    public void keyPressed(char character, int key, int mouseX, int mouseY) {
        boolean fieldFocused = (widthField != null && widthField.isFocused) || (heightField != null && heightField.isFocused);
        if (widthField != null) widthField.textboxKeyTyped(character, key);
        if (heightField != null) heightField.textboxKeyTyped(character, key);

        if (key == Keyboard.KEY_RETURN) {
            applySizeFromFields();
            refreshSizeFields();
            return;
        }

        if (key == Keyboard.KEY_ESCAPE) {
            closeWithoutSaving();
            return;
        }

        if ((Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL)) && key == Keyboard.KEY_Z) {
            session.undo();
            return;
        }
        if ((Keyboard.isKeyDown(Keyboard.KEY_LCONTROL) || Keyboard.isKeyDown(Keyboard.KEY_RCONTROL)) && key == Keyboard.KEY_Y) {
            session.redo();
            return;
        }

        if (key == Keyboard.KEY_BACK) return;

        super.keyPressed(character, key, mouseX, mouseY);
    }

    @Override
    public void removed() {
        painting = false;
        erasing = false;
        session.endStroke();
        Keyboard.enableRepeatEvents(false);
        super.removed();
    }

    private void layoutFooterButtons() {
        int gap = 4;
        int toolY = height - 46;
        int actionY = height - 24;
        int toolWidth = Math.max(52, Math.min(78, (width - 8 - gap * 3) / 4));

        add(new ButtonElement(ID_UNDO, 4, toolY, toolWidth, 20, OldLogoLang.translate("oldlogo.editor.undo")));
        add(new ButtonElement(ID_REDO, 4 + (toolWidth + gap), toolY, toolWidth, 20, OldLogoLang.translate("oldlogo.editor.redo")));
        add(new ButtonElement(ID_CLEAR, 4 + (toolWidth + gap) * 2, toolY, toolWidth, 20, OldLogoLang.translate("oldlogo.editor.clear")));
        add(new ButtonElement(ID_RESTORE, 4 + (toolWidth + gap) * 3, toolY, toolWidth, 20, OldLogoLang.translate("oldlogo.editor.restore")));

        int actionWidth = Math.max(64, Math.min(100, (width - 12) / 2));
        add(new ButtonElement(ID_DONE, width - actionWidth * 2 - 8, actionY, actionWidth, 20, OldLogoLang.translate("oldlogo.editor.done")));
        add(new ButtonElement(ID_CANCEL, width - actionWidth - 4, actionY, actionWidth, 20, OldLogoLang.translate("oldlogo.editor.cancel")));
    }

    private void layoutPaletteButtons() {
        int paletteX = paletteX();
        int buttonHeight = 14;
        int bottom = footerTop() - 2;
        add(new ButtonElement(ID_REMOVE, paletteX, bottom - buttonHeight, paletteWidth(), buttonHeight, OldLogoLang.translate("oldlogo.editor.palette.remove")));
        add(new ButtonElement(ID_REPLACE, paletteX, bottom - buttonHeight * 2 - 2, paletteWidth(), buttonHeight, OldLogoLang.translate("oldlogo.editor.palette.replace")));
        add(new ButtonElement(ID_ADD, paletteX, bottom - buttonHeight * 3 - 4, paletteWidth(), buttonHeight, OldLogoLang.translate("oldlogo.editor.palette.add")));
    }

    private void handleDrag() {
        if (!painting && !erasing) return;
        if (!Mouse.isButtonDown(painting ? 0 : 1)) {
            painting = false;
            erasing = false;
            session.endStroke();
            return;
        }

        int[] cell = cellAt(lastMouseX, lastMouseY);
        if (cell == null) return;

        if (painting) session.paint(cell[0], cell[1]);
        else session.erase(cell[0], cell[1]);
    }

    private void drawCanvas(int mouseX, int mouseY) {
        hoveredCell = null;
        int left = canvasLeft();
        int top = canvasTop();
        int right = canvasRight();
        int bottom = canvasBottom();
        drawRect(left - 1, top - 1, right + 1, bottom + 1, 0xFF202020);

        enableCanvasScissor(left, top, right, bottom);
        try {
            for (int y = 0; y < session.height(); y++) {
                for (int x = 0; x < session.width(); x++) {
                    int drawX = left + x * cellSize - canvasScrollX;
                    int drawY = top + y * cellSize - canvasScrollY;
                    if (drawX + cellSize < left || drawY + cellSize < top || drawX > right || drawY > bottom) continue;

                    char character = session.cell(x, y);
                    drawRect(drawX, drawY, drawX + cellSize - 1, drawY + cellSize - 1, 0xFF3A3A3A);
                    if (character == LogoEditorSession.EMPTY) continue;

                    BlockIcons.Entry entry = entryFor(character);
                    int iconSize = Math.max(4, cellSize - 2);
                    if (entry != null && entry.stack() != null) {
                        BlockIcons.render(mc, entry, drawX + (cellSize - iconSize) / 2, drawY + (cellSize - iconSize) / 2, iconSize);
                    } else {
                        drawRect(drawX + 1, drawY + 1, drawX + cellSize - 2, drawY + cellSize - 2, 0xFFAA3333);
                    }
                }
            }

            int[] hover = cellAt(mouseX, mouseY);
            if (hover != null) {
                int drawX = left + hover[0] * cellSize - canvasScrollX;
                int drawY = top + hover[1] * cellSize - canvasScrollY;
                drawRect(drawX, drawY, drawX + cellSize - 1, drawY + 1, 0xFFFFFF55);
                drawRect(drawX, drawY + cellSize - 2, drawX + cellSize - 1, drawY + cellSize - 1, 0xFFFFFF55);
                char character = session.cell(hover[0], hover[1]);
                if (character != LogoEditorSession.EMPTY) hoveredCell = entryFor(character);
            }
        } finally {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        }
    }

    private void drawPalette(int mouseX, int mouseY) {
        hoveredPalette = null;
        refreshEntryCache();
        int x = paletteX();
        int y = canvasTop();
        int w = paletteWidth();
        drawStringNoShadow(fontRenderer, OldLogoLang.translate("oldlogo.editor.palette"), x, y - 10, 0xA0A0A0);

        List<Character> order = session.paletteOrder();
        int rowHeight = 18;
        int visible = paletteVisibleRows();
        if (paletteScroll > Math.max(0, order.size() - visible)) paletteScroll = Math.max(0, order.size() - visible);
        if (paletteScroll < 0) paletteScroll = 0;

        for (int i = 0; i < visible; i++) {
            int index = paletteScroll + i;
            if (index >= order.size()) break;

            char character = order.get(index);
            int rowY = y + i * rowHeight;
            boolean selected = character == session.brush();
            boolean hover = mouseX >= x && mouseX < x + w && mouseY >= rowY && mouseY < rowY + rowHeight - 1;
            drawRect(x, rowY, x + w, rowY + rowHeight - 1, selected ? 0xFF4C6A9A : hover ? 0xFF3A3A3A : 0xFF2A2A2A);

            BlockIcons.Entry entry = entryFor(character);
            if (entry != null && entry.stack() != null) BlockIcons.render(mc, entry, x + 1, rowY + 1);
            else drawRect(x + 2, rowY + 2, x + 15, rowY + 15, 0xFFAA3333);

            String label = entry == null ? "?" : entry.name();
            drawStringNoShadow(fontRenderer, trim(label, w - 20), x + 18, rowY + 5, selected ? 0xFFFFFF : 0xE0E0E0);
            if (hover) hoveredPalette = entry;
        }
    }

    private BlockIcons.Entry entryFor(char character) {
        return entryCache.computeIfAbsent(character, key -> {
            String identifier = session.material(key);
            Block<?> block = BlockLookup.resolve(identifier);
            if (block == null) return BlockIcons.unresolved(identifier);
            BlockIcons.Entry entry = BlockIcons.entry(block);
            return entry == null ? BlockIcons.unresolved(identifier) : entry;
        });
    }

    private void refreshEntryCache() {
        int generation = session.paletteOrder().hashCode() + session.palette().hashCode();
        if (generation == cachedPaletteGeneration) return;
        entryCache.clear();
        cachedPaletteGeneration = generation;
    }

    private void openPicker(java.util.function.Consumer<BlockIcons.Entry> consumer) {
        String selected = session.material(session.brush());
        mc.displayScreen(new OldLogoBlockPickerScreen(this, selected, consumer));
    }

    private void removeSelectedMaterial() {
        char brush = session.brush();
        if (session.paletteOrder().size() <= 1) {
            status = OldLogoLang.translate("oldlogo.editor.palette.last");
            return;
        }

        if (!session.isMaterialUsed(brush)) {
            session.removeMaterial(brush, null);
            refreshEntryCache();
            return;
        }

        confirm(OldLogoLang.translate("oldlogo.editor.palette.remove.title"), OldLogoLang.translate("oldlogo.editor.palette.remove.message"), () -> {
            session.removeMaterial(brush, LogoEditorSession.EMPTY);
            mc.displayScreen(this);
        });
    }

    private void saveAndClose() {
        applySizeFromFields();
        if (mc.currentScreen != this) return;

        LogoEditorSession.ApplyResult result = session.apply(identifier -> true);
        if (result == LogoEditorSession.ApplyResult.SUCCESS) {
            OldLogo.reloadKeys();
            BlockLookup.invalidate();
            BlockIcons.invalidate();
            OldLogo.bumpGeneration();
            closeWithoutSaving();
            return;
        }

        status = result == LogoEditorSession.ApplyResult.SAVE_FAILED
                ? OldLogoLang.translate("oldlogo.editor.saveFailed")
                : OldLogoLang.translate("oldlogo.editor.invalid");
    }

    private void closeWithoutSaving() {
        mc.displayScreen(parentScreen);
    }

    private void confirm(String title, String message, Runnable action) {
        mc.displayScreen(new OldLogoConfirmScreen(this, title, message, action));
    }

    private boolean applySizeFromFields() {
        int newWidth = parseSize(widthField, session.width());
        int newHeight = parseSize(heightField, session.height());
        if (newWidth == session.width() && newHeight == session.height()) return false;
        if (!session.isAllowedSize(newWidth, newHeight)) {
            status = OldLogoLang.translate("oldlogo.editor.size.limit");
            return false;
        }

        if (session.wouldLoseCells(newWidth, newHeight)) {
            confirm(OldLogoLang.translate("oldlogo.editor.resize.title"), OldLogoLang.translate("oldlogo.editor.resize.message"), () -> {
                session.resize(newWidth, newHeight);
                mc.displayScreen(this);
            });
            return false;
        }

        session.resize(newWidth, newHeight);
        status = "";
        return true;
    }

    private void refreshSizeFields() {
        if (widthField != null) widthField.setText(Integer.toString(session.width()));
        if (heightField != null) heightField.setText(Integer.toString(session.height()));
    }

    private void fitCanvas() {
        int availableWidth = Math.max(16, canvasRight() - canvasLeft());
        int availableHeight = Math.max(16, canvasBottom() - canvasTop());
        int fit = Math.min(availableWidth / Math.max(1, session.width()), availableHeight / Math.max(1, session.height()));
        cellSize = Math.max(6, Math.min(24, fit));
        canvasScrollX = 0;
        canvasScrollY = 0;
    }

    private void clampScroll() {
        int maxX = Math.max(0, session.width() * cellSize - (canvasRight() - canvasLeft()));
        int maxY = Math.max(0, session.height() * cellSize - (canvasBottom() - canvasTop()));
        canvasScrollX = Math.max(0, Math.min(canvasScrollX, maxX));
        canvasScrollY = Math.max(0, Math.min(canvasScrollY, maxY));
    }

    private int[] cellAt(int mouseX, int mouseY) {
        int left = canvasLeft();
        int top = canvasTop();
        if (mouseX < left || mouseY < top || mouseX >= canvasRight() || mouseY >= canvasBottom()) return null;

        int x = (mouseX - left + canvasScrollX) / cellSize;
        int y = (mouseY - top + canvasScrollY) / cellSize;
        if (x < 0 || y < 0 || x >= session.width() || y >= session.height()) return null;
        return new int[]{x, y};
    }

    private Character paletteCharAt(int mouseX, int mouseY) {
        int x = paletteX();
        int y = canvasTop();
        int w = paletteWidth();
        if (mouseX < x || mouseX >= x + w || mouseY < y) return null;

        int rowHeight = 18;
        int visible = paletteVisibleRows();
        if (mouseY >= y + visible * rowHeight) return null;

        int index = paletteScroll + (mouseY - y) / rowHeight;
        List<Character> order = session.paletteOrder();
        if (index < 0 || index >= order.size()) return null;
        return order.get(index);
    }

    private void enableCanvasScissor(int left, int top, int right, int bottom) {
        if (mc == null || mc.resolution == null) return;

        int scale = Math.max(1, mc.resolution.getScale());
        int fbHeight = mc.resolution.getHeightScreenCoords();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(left * scale, fbHeight - bottom * scale, Math.max(0, right - left) * scale, Math.max(0, bottom - top) * scale);
    }

    private int canvasLeft() {
        return 6;
    }

    private int canvasTop() {
        return 40;
    }

    private int canvasRight() {
        return paletteX() - 6;
    }

    private int canvasBottom() {
        return footerTop() - 12;
    }

    private int footerTop() {
        return height - 48;
    }

    private int paletteX() {
        return Math.max(width / 2 + 12, width - Math.min(148, Math.max(108, width / 3)));
    }

    private int paletteWidth() {
        return Math.max(72, width - paletteX() - 4);
    }

    private int paletteVisibleRows() {
        int listBottom = footerTop() - 52;
        return Math.max(1, (listBottom - canvasTop()) / 18);
    }

    private String trim(String text, int maxWidth) {
        if (text == null) return "";
        if (fontRenderer.stringWidth(text) <= maxWidth) return text;
        String value = text;
        while (value.length() > 1 && fontRenderer.stringWidth(value + "...") > maxWidth) {
            value = value.substring(0, value.length() - 1);
        }
        return value + "...";
    }

    private static int parseSize(TextFieldElement field, int fallback) {
        if (field == null) return fallback;
        try {
            return Integer.parseInt(field.getText().trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private static LogoEditorSession openSession() {
        OldLogo.ensureConfig();
        OldLogo.CONFIG.load();
        OldLogo.reloadKeys();
        return LogoEditorSession.open(OldLogo.CONFIG);
    }
}
