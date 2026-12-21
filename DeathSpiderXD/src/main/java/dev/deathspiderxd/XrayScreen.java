package dev.deathspiderxd;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class XrayScreen extends Screen {
    private static final int COLUMNS = 2;
    private static final int ROW_HEIGHT = 18;
    private static final int[] COLORS = {0xFF00FFFF, 0xFFFFAA00, 0xFFFF5555, 0xFF55FF55, 0xFFFFFFFF};
    private static final String[] COLOR_NAMES = {"Cyan", "Amber", "Red", "Green", "White"};
    private final Screen parent;
    private final List<Identifier> blockIds = BuiltInRegistries.BLOCK.keySet().stream()
            .sorted(Comparator.comparing(Identifier::toString)).toList();
    private final List<Identifier> filtered = new ArrayList<>();
    private String query = "";
    private int page;
    private int pageSize;
    private EditBox search;

    public XrayScreen(Screen parent) {
        super(Component.literal("X-Ray Blocks"));
        this.parent = parent;
        filter();
    }

    @Override
    protected void init() {
        pageSize = Math.max(2, ((height - 124) / ROW_HEIGHT) * COLUMNS);
        search = new EditBox(font, width / 2 - 120, 30, 240, 18, Component.literal("Search blocks"));
        search.setMaxLength(100);
        search.setValue(query);
        search.setHint(Component.literal("Search by block name or id"));
        search.setResponder(value -> {
            query = value.toLowerCase(Locale.ROOT);
            page = 0;
            filter();
        });
        addRenderableWidget(search);
        addRenderableWidget(Button.builder(Component.literal("Select All"), b -> {
            filtered.stream().map(Identifier::toString).forEach(Client.XRAY_BLOCKS::add);
            saveSelection();
        }).bounds(width / 2 - 158, height - 50, 76, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Clear All"), b -> {
            Client.XRAY_BLOCKS.clear();
            saveSelection();
        }).bounds(width / 2 - 78, height - 50, 76, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Radius: " + Client.xrayRadiusChunks + " chunks"), b -> {
            Client.xrayRadiusChunks = Client.xrayRadiusChunks >= 32 ? 1 : Client.xrayRadiusChunks * 2;
            Client.save();
            rebuildWidgets();
        }).bounds(width / 2 + 2, height - 50, 90, 20).build());
        addRenderableWidget(Button.builder(Component.literal(colorLabel()), b -> {
            int current = 0;
            for (int i = 0; i < COLORS.length; i++) if (COLORS[i] == Client.xrayColor) current = i;
            Client.xrayColor = COLORS[(current + 1) % COLORS.length];
            Client.save();
            rebuildWidgets();
        }).bounds(width / 2 + 96, height - 50, 70, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(width / 2 + 170, height - 50, 44, 20).build());
        addRenderableWidget(Button.builder(Component.literal("<"), b -> page = Math.max(0, page - 1))
                .bounds(width / 2 - 42, height - 25, 30, 18).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> page = Math.min(maxPage(), page + 1))
                .bounds(width / 2 + 12, height - 25, 30, 18).build());
    }

    private void filter() {
        filtered.clear();
        for (Identifier id : blockIds) {
            Block block = BuiltInRegistries.BLOCK.get(id).orElseThrow().value();
            if (query.isEmpty() || id.toString().toLowerCase(Locale.ROOT).contains(query)
                    || block.getName().getString().toLowerCase(Locale.ROOT).contains(query))
                filtered.add(id);
        }
        page = Math.min(page, maxPage());
    }

    private int maxPage() {
        return pageSize <= 0 ? 0 : Math.max(0, (filtered.size() - 1) / pageSize);
    }

    private static String colorLabel() {
        for (int i = 0; i < COLORS.length; i++)
            if (COLORS[i] == Client.xrayColor) return "Color: " + COLOR_NAMES[i];
        return "Color: Custom";
    }

    private void saveSelection() {
        Client.saveBlocks();
        Client.save();
        if (minecraft.levelRenderer != null && Module.XRAY.active()) minecraft.levelRenderer.allChanged();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, "DeathSpiderXD | X-Ray Block Selection", width / 2, 10, Client.CYAN);
        graphics.drawString(font, "Selected: " + Client.XRAY_BLOCKS.size(), 8, 34, 0xFFAAAAAA);
        int first = page * pageSize;
        for (int i = first; i < Math.min(filtered.size(), first + pageSize); i++) {
            int item = i - first;
            int column = item / ((pageSize + 1) / COLUMNS);
            int row = item % ((pageSize + 1) / COLUMNS);
            int x = width / 2 - 158 + column * 158;
            int y = 55 + row * ROW_HEIGHT;
            Identifier id = filtered.get(i);
            String key = id.toString();
            boolean selected = Client.XRAY_BLOCKS.contains(key);
            boolean hover = mouseX >= x && mouseX < x + 154 && mouseY >= y && mouseY < y + ROW_HEIGHT - 1;
            graphics.fill(x, y, x + 154, y + ROW_HEIGHT - 1, hover ? 0xFF12303A : 0xFF101319);
            if (selected) graphics.fill(x, y, x + 2, y + ROW_HEIGHT - 1, Client.CYAN);
            Block block = BuiltInRegistries.BLOCK.get(id).orElseThrow().value();
            String label = (selected ? "[x] " : "[ ] ") + block.getName().getString() + "  " + key;
            graphics.drawString(font, font.plainSubstrByWidth(label, 148), x + 4, y + 4,
                    selected ? Client.CYAN : 0xFFCCCCCC);
        }
        graphics.drawCenteredString(font, (page + 1) + " / " + (maxPage() + 1) + "  |  " + filtered.size() + " blocks",
                width / 2, height - 21, 0xFFAAAAAA);
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubled) {
        if (super.mouseClicked(event, doubled)) return true;
        int first = page * pageSize;
        for (int i = first; i < Math.min(filtered.size(), first + pageSize); i++) {
            int item = i - first;
            int column = item / ((pageSize + 1) / COLUMNS);
            int row = item % ((pageSize + 1) / COLUMNS);
            int x = width / 2 - 158 + column * 158;
            int y = 55 + row * ROW_HEIGHT;
            if (event.x() >= x && event.x() < x + 154 && event.y() >= y && event.y() < y + ROW_HEIGHT - 1) {
                String key = filtered.get(i).toString();
                if (!Client.XRAY_BLOCKS.remove(key)) Client.XRAY_BLOCKS.add(key);
                saveSelection();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        saveSelection();
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
