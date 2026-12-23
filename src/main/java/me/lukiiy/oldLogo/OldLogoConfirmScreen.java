package me.lukiiy.oldLogo;

import net.minecraft.client.gui.ButtonElement;
import net.minecraft.client.gui.Screen;
import org.lwjgl.input.Keyboard;

public class OldLogoConfirmScreen extends Screen {
    private final String title;
    private final String message;
    private final Runnable onConfirm;

    public OldLogoConfirmScreen(Screen parent, String title, String message, Runnable onConfirm) {
        super(parent);
        this.title = title;
        this.message = message;
        this.onConfirm = onConfirm;
    }

    @Override
    public void init() {
        int buttonWidth = Math.min(120, Math.max(80, width / 4));
        int y = height / 2 + 20;
        add(new ButtonElement(1, width / 2 - buttonWidth - 4, y, buttonWidth, 20, OldLogoLang.translate("oldlogo.confirm.yes")));
        add(new ButtonElement(2, width / 2 + 4, y, buttonWidth, 20, OldLogoLang.translate("oldlogo.confirm.no")));
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        renderBackground();
        drawStringCenteredShadow(fontRenderer, title, width / 2, height / 2 - 30, 0xFFFFFF);
        drawWrapped(message, width / 2, height / 2 - 10, Math.max(80, width - 40), 0xA0A0A0);
        super.render(mouseX, mouseY, delta);
    }

    @Override
    protected void buttonClicked(ButtonElement button) {
        if (button.id == 1) {
            onConfirm.run();
            return;
        }

        mc.displayScreen(parentScreen);
    }

    @Override
    public void keyPressed(char character, int key, int mouseX, int mouseY) {
        if (key == Keyboard.KEY_ESCAPE) {
            mc.displayScreen(parentScreen);
            return;
        }

        if (key == Keyboard.KEY_BACK) {
            mc.displayScreen(parentScreen);
            return;
        }

        super.keyPressed(character, key, mouseX, mouseY);
    }

    private void drawWrapped(String text, int centerX, int y, int maxWidth, int color) {
        if (text == null || text.isEmpty()) return;
        if (fontRenderer.stringWidth(text) <= maxWidth) {
            drawStringCenteredNoShadow(fontRenderer, text, centerX, y, color);
            return;
        }

        String remaining = text;
        int lineY = y;
        while (!remaining.isEmpty() && lineY < y + 30) {
            String line = remaining;
            while (line.length() > 1 && fontRenderer.stringWidth(line) > maxWidth) {
                int split = line.lastIndexOf(' ');
                if (split <= 0) break;
                line = line.substring(0, split);
            }
            drawStringCenteredNoShadow(fontRenderer, line, centerX, lineY, color);
            remaining = remaining.substring(line.length()).trim();
            lineY += 10;
        }
    }
}
