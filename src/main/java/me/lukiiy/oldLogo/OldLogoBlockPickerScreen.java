package me.lukiiy.oldLogo;

import net.minecraft.client.gui.ButtonElement;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.TextFieldElement;
import net.minecraft.client.gui.TooltipElement;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

public class OldLogoBlockPickerScreen extends Screen {
    private static final int SLOT = 18;

    private final Consumer<BlockIcons.Entry> onSelect;
    private final String selectedId;
    private final List<BlockIcons.Entry> filtered = new ArrayList<>();
    private TextFieldElement searchBox;
    private TooltipElement tooltipElement;
    private int scroll;
    private BlockIcons.Entry hovered;

    public OldLogoBlockPickerScreen(Screen parent, String selectedId, Consumer<BlockIcons.Entry> onSelect) {
        super(parent);
        this.selectedId = selectedId;
        this.onSelect = onSelect;
    }

    @Override
    public void init() {
        Keyboard.enableRepeatEvents(true);
        tooltipElement = new TooltipElement(mc);

        String previous = searchBox == null ? "" : searchBox.getText();
        searchBox = new TextFieldElement(this, fontRenderer, width / 2 - 100, 22, 200, 20, "", previous);
        searchBox.setMaxStringLength(64);
        searchBox.setFocused(true);
        searchBox.setPlaceholder(OldLogoLang.translate("oldlogo.picker.search"));
        searchBox.setText(previous);

        add(new ButtonElement(1, width / 2 - 100, height - 28, 200, 20, OldLogoLang.translate("oldlogo.picker.back")));
        applyFilter(previous);
    }

    @Override
    public void tick() {
        if (searchBox != null) searchBox.updateCursorCounter();
    }

    @Override
    public void updateEvents() {
        super.updateEvents();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            scroll -= Integer.signum(wheel);
            clampScroll();
        }
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        renderBackground();
        drawStringCenteredShadow(fontRenderer, OldLogoLang.translate("oldlogo.picker.title"), width / 2, 8, 0xFFFFFF);
        if (searchBox != null) searchBox.drawTextBox();

        int columns = columns();
        int gridLeft = gridLeft(columns);
        int top = 48;
        int bottom = height - 36;
        hovered = null;

        for (int i = 0; i < visibleCount(); i++) {
            int index = scroll * columns + i;
            if (index >= filtered.size()) break;

            BlockIcons.Entry entry = filtered.get(index);
            int col = i % columns;
            int row = i / columns;
            int x = gridLeft + col * SLOT;
            int y = top + row * SLOT;
            if (y + 16 > bottom) break;

            boolean selected = isSelected(entry);
            boolean hover = mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16;
            if (selected) drawRect(x - 1, y - 1, x + 17, y + 17, 0xFFFFFF55);
            else if (hover) drawRect(x - 1, y - 1, x + 17, y + 17, 0x80FFFFFF);

            if (entry.stack() != null) BlockIcons.render(mc, entry, x, y);
            else drawRect(x, y, x + 16, y + 16, 0xFF553333);

            if (hover) hovered = entry;
        }

        super.render(mouseX, mouseY, delta);

        if (hovered != null && tooltipElement != null) {
            String tooltip = hovered.name() + "\n" + hovered.namedId();
            tooltipElement.render(tooltip, mouseX, mouseY, width, height);
        }
    }

    @Override
    public void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (searchBox != null) searchBox.mouseClicked(mouseX, mouseY, mouseButton);
        if (mouseButton != 0) return;

        BlockIcons.Entry entry = entryAt(mouseX, mouseY);
        if (entry == null) return;

        onSelect.accept(entry);
        mc.displayScreen(parentScreen);
    }

    @Override
    protected void buttonClicked(ButtonElement button) {
        if (button.id == 1) mc.displayScreen(parentScreen);
    }

    @Override
    public void keyPressed(char character, int key, int mouseX, int mouseY) {
        if (searchBox != null) {
            searchBox.textboxKeyTyped(character, key);
            applyFilter(searchBox.getText());
        }

        if (key == Keyboard.KEY_ESCAPE) {
            mc.displayScreen(parentScreen);
            return;
        }

        if (key == Keyboard.KEY_BACK) return;

        super.keyPressed(character, key, mouseX, mouseY);
    }

    private boolean isSelected(BlockIcons.Entry entry) {
        if (selectedId == null || entry == null) return false;
        if (selectedId.equals(entry.namedId())) return true;

        BlockLookup.resolve(selectedId);
        return entry.block() != null && entry.block() == BlockLookup.resolve(selectedId);
    }

    @Override
    public void removed() {
        Keyboard.enableRepeatEvents(false);
        super.removed();
    }

    private void applyFilter(String query) {
        filtered.clear();
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        for (BlockIcons.Entry entry : BlockIcons.catalog()) {
            if (entry.matches(needle)) filtered.add(entry);
        }
        scroll = 0;
        clampScroll();
    }

    private BlockIcons.Entry entryAt(int mouseX, int mouseY) {
        int columns = columns();
        int gridLeft = gridLeft(columns);
        int top = 48;
        int bottom = height - 36;
        if (mouseY < top || mouseY >= bottom || mouseX < gridLeft) return null;

        int col = (mouseX - gridLeft) / SLOT;
        int row = (mouseY - top) / SLOT;
        if (col < 0 || col >= columns) return null;

        int index = (scroll + row) * columns + col;
        if (index < 0 || index >= filtered.size()) return null;
        return filtered.get(index);
    }

    private int columns() {
        return Math.max(1, (width - 24) / SLOT);
    }

    private int gridLeft(int columns) {
        return Math.max(8, (width - columns * SLOT) / 2);
    }

    private int visibleRows() {
        return Math.max(1, (height - 36 - 48) / SLOT);
    }

    private int visibleCount() {
        return visibleRows() * columns();
    }

    private void clampScroll() {
        int columns = columns();
        int rows = (filtered.size() + columns - 1) / columns;
        int maxScroll = Math.max(0, rows - visibleRows());
        if (scroll < 0) scroll = 0;
        if (scroll > maxScroll) scroll = maxScroll;
    }
}
