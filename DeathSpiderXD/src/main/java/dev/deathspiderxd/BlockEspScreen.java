package dev.deathspiderxd;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class BlockEspScreen extends Screen {
    private final Screen parent;
    private final List<Identifier> ids = BuiltInRegistries.BLOCK.keySet().stream()
            .sorted(Comparator.comparing(Identifier::toString)).toList();
    private final List<Identifier> filtered = new ArrayList<>();
    private String query = "";
    private int page;
    private int pageSize;

    public BlockEspScreen(Screen parent) {
        super(Component.literal("Block ESP"));
        this.parent = parent;
        filter();
    }

    @Override
    protected void init() {
        pageSize = Math.max(2, ((height - 124) / 18) * 2);
        EditBox search = new EditBox(font, width / 2 - 120, 30, 240, 18, Component.literal("Search"));
        search.setValue(query);
        search.setResponder(value -> {
            query = value.toLowerCase(Locale.ROOT);
            page = 0;
            filter();
        });
        addRenderableWidget(search);
        addRenderableWidget(Button.builder(Component.literal("Select All"), b -> {
            filtered.forEach(id -> Client.ESP_BLOCKS.add(id.toString()));
            save();
        }).bounds(width / 2 - 158, height - 50, 76, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Clear All"), b -> {
            Client.ESP_BLOCKS.clear();
            save();
        }).bounds(width / 2 - 78, height - 50, 76, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Radius " + Client.blockEspRadius), b -> {
            Client.blockEspRadius = Client.blockEspRadius >= 512 ? 1 : Math.min(512, Client.blockEspRadius + 16);
            Client.save();
            rebuildWidgets();
        }).bounds(width / 2 + 2, height - 50, 88, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(width / 2 + 94, height - 50, 64, 20).build());
    }

    private void filter() {
        filtered.clear();
        for (Identifier id : ids) {
            String blockName = BuiltInRegistries.BLOCK.get(id).orElseThrow().value().getName().getString().toLowerCase(Locale.ROOT);
            if (query.isEmpty() || id.toString().toLowerCase(Locale.ROOT).contains(query)
                    || blockName.contains(query)) filtered.add(id);
        }
        page = Math.min(page, maxPage());
    }

    private int maxPage() {
        return Math.max(0, (filtered.size() - 1) / pageSize);
    }

    private void save() {
        Client.saveBlocks();
        Client.save();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, "DeathSpiderXD | Block ESP", width / 2, 10, Client.CYAN);
        int first = page * pageSize;
        for (int i = first; i < Math.min(filtered.size(), first + pageSize); i++) {
            int item = i - first;
            int column = item / ((pageSize + 1) / 2);
            int row = item % ((pageSize + 1) / 2);
            int x = width / 2 - 158 + column * 158;
            int y = 55 + row * 18;
            Identifier id = filtered.get(i);
            boolean selected = Client.ESP_BLOCKS.contains(id.toString());
            graphics.fill(x, y, x + 154, y + 17, 0xFF101319);
            if (selected) graphics.fill(x, y, x + 2, y + 17, Client.blockEspColor);
            String label = (selected ? "[x] " : "[ ] ") + id;
            graphics.drawString(font, font.plainSubstrByWidth(label, 148), x + 4, y + 4,
                    selected ? Client.CYAN : 0xFFCCCCCC);
        }
        graphics.drawCenteredString(font, (page + 1) + " / " + (maxPage() + 1), width / 2, height - 21,
                0xFFAAAAAA);
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubled) {
        if (super.mouseClicked(event, doubled)) return true;
        int first = page * pageSize;
        for (int i = first; i < Math.min(filtered.size(), first + pageSize); i++) {
            int item = i - first;
            int column = item / ((pageSize + 1) / 2);
            int row = item % ((pageSize + 1) / 2);
            int x = width / 2 - 158 + column * 158;
            int y = 55 + row * 18;
            if (event.x() >= x && event.x() < x + 154 && event.y() >= y && event.y() < y + 17) {
                String id = filtered.get(i).toString();
                if (!Client.ESP_BLOCKS.remove(id)) Client.ESP_BLOCKS.add(id);
                save();
                return true;
            }
        }
        return false;
    }

    @Override
    public void onClose() {
        save();
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
