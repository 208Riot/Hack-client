package dev.deathspiderxd;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class XrayScreen extends Screen {
    private static final String[] ORES = {"coal_ore", "iron_ore", "copper_ore", "gold_ore", "redstone_ore",
            "lapis_ore", "diamond_ore", "emerald_ore", "ancient_debris", "nether_quartz_ore", "nether_gold_ore"};
    private final Screen parent;

    public XrayScreen(Screen parent) {
        super(Component.literal("X-Ray Blocks"));
        this.parent = parent;
    }

    private static List<String> ids(String ore) {
        List<String> ids = new ArrayList<>(List.of("minecraft:" + ore));
        if (ore.endsWith("_ore") && !ore.startsWith("nether_")) ids.add("minecraft:deepslate_" + ore);
        return ids;
    }

    @Override
    protected void init() {
        for (int i = 0; i < ORES.length; i++) {
            List<String> ids = ids(ORES[i]);
            boolean on = Client.XRAY_BLOCKS.contains(ids.get(0));
            addRenderableWidget(Button.builder(Component.literal((on ? "[x] " : "[ ] ") + ORES[i].replace('_', ' ')), b -> {
                if (on) ids.forEach(Client.XRAY_BLOCKS::remove);
                else Client.XRAY_BLOCKS.addAll(ids);
                rebuildWidgets();
            }).bounds(width / 2 - 154 + (i % 2) * 156, 30 + (i / 2) * 22, 152, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Outline strength " + Module.XRAY.level), b -> {
            Module.XRAY.level = Module.XRAY.level % 3 + 1;
            rebuildWidgets();
        }).bounds(width / 2 - 154, height - 26, 152, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(width / 2 + 2, height - 26, 152, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        g.drawCenteredString(font, "DeathSpiderXD | X-Ray Blocks", width / 2, 12, Client.CYAN);
    }

    @Override
    public void onClose() {
        Client.saveBlocks();
        Client.save();
        if (Module.XRAY.active()) minecraft.levelRenderer.allChanged();
        minecraft.setScreen(parent);
    }
}
