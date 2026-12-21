package dev.deathspiderxd;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class ClickGui extends Screen {
    private static final String[] CATEGORIES = {"Combat", "Render", "Movement", "Player", "Misc"};
    private String query = "";
    private long opened;

    public ClickGui() { super(Component.literal("DeathSpiderXD")); }

    @Override
    protected void init() {
        opened = System.currentTimeMillis();
        EditBox search = new EditBox(font, width / 2 - 70, 22, 140, 16, Component.literal("Search"));
        search.setValue(query);
        search.setResponder(s -> query = s.toLowerCase());
        addRenderableWidget(search);
        setInitialFocus(search);
        addRenderableWidget(Button.builder(Component.literal("Settings"), b -> minecraft.setScreen(new ClientSettingsScreen(this)))
                .bounds(width / 2 + 76, 20, 72, 18).build());
    }

    private int columnWidth() { return Math.min(100, (width - 12) / CATEGORIES.length); }

    private Module at(double mx, double my) {
        int cw = columnWidth(), left = (width - cw * CATEGORIES.length) / 2;
        for (int c = 0; c < CATEGORIES.length; c++) {
            int y = 60;
            for (Module m : Module.values()) {
                if (!m.category.equals(CATEGORIES[c]) || !m.title.toLowerCase().contains(query)) continue;
                int x = left + c * cw;
                if (mx >= x && mx < x + cw - 3 && my >= y && my < y + 15) return m;
                y += 16;
            }
        }
        return null;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, 0xD0000000);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        float t = Math.min(1f, (System.currentTimeMillis() - opened) / 180f);
        int slide = (int) ((1 - t) * (1 - t) * -20);
        g.drawCenteredString(font, "//\\( DeathSpiderXD )/\\\\", width / 2, 8 + slide, Client.CYAN);
        int cw = columnWidth(), left = (width - cw * CATEGORIES.length) / 2;
        for (int c = 0; c < CATEGORIES.length; c++) {
            int x = left + c * cw, y = 60;
            g.fill(x, 44 + slide, x + cw - 3, 58 + slide, 0xFF07343B);
            g.fill(x, 57 + slide, x + cw - 3, 58 + slide, Client.CYAN);
            g.drawString(font, CATEGORIES[c], x + 4, 47 + slide, -1);
            for (Module m : Module.values()) {
                if (!m.category.equals(CATEGORIES[c]) || !m.title.toLowerCase().contains(query)) continue;
                boolean hover = at(mx, my) == m;
                g.fill(x, y + slide, x + cw - 3, y + 15 + slide, hover ? 0xFF12303A : 0xFF0A0A0E);
                if (m.enabled) g.fill(x, y + slide, x + 2, y + 15 + slide, Client.CYAN);
                String name = font.plainSubstrByWidth(m.title, cw - 10);
                g.drawString(font, name, x + 5, y + 4 + slide, m.active() ? Client.CYAN
                        : m.enabled ? 0xFFFFAA55 : 0xFFAAAAAA);
                y += 16;
            }
        }
        Module h = at(mx, my);
        if (h != null) g.drawCenteredString(font, h.title + " | left-click: toggle | right-click: settings"
                + (h.localOnly ? " | single-player only" : ""), width / 2, height - 14, -1);
        else g.drawCenteredString(font, "Press " + (GLFW.glfwGetKeyName(Client.guiKey, 0) == null
                ? "Key " + Client.guiKey : GLFW.glfwGetKeyName(Client.guiKey, 0).toUpperCase()) + " to close",
                width / 2, height - 14, 0xFFAAAAAA);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        Module m = at(event.x(), event.y());
        if (m == null) return super.mouseClicked(event, doubled);
        if (event.button() == 1 && m == Module.XRAY) minecraft.setScreen(new XrayScreen(this));
        else if (event.button() == 1) minecraft.setScreen(new ModuleSettingsScreen(this, m));
        else Client.toggle(m);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == Client.guiKey) { onClose(); return true; }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
