package dev.deathspiderxd;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ModuleSettingsScreen extends Screen {
    private final Screen parent;
    private final Module module;

    public ModuleSettingsScreen(Screen parent, Module module) {
        super(Component.literal(module.title + " Settings"));
        this.parent = parent;
        this.module = module;
    }

    @Override
    protected void init() {
        int x = width / 2 - 105;
        int y = 42;
        addRenderableWidget(Button.builder(Component.literal("Module: " + (module.enabled ? "ON" : "OFF")), b -> {
            Client.toggle(module);
            rebuildWidgets();
        }).bounds(x, y, 210, 20).build());
        y += 28;

        if (module == Module.KILL_AURA) {
            addRenderableWidget(Button.builder(Component.literal("Range: " + Client.killAuraRange + " blocks"), b -> {
                Client.killAuraRange = Client.killAuraRange >= 6.0 ? 1.0 : Math.min(6.0, Client.killAuraRange + 0.5);
                Client.save();
                rebuildWidgets();
            }).bounds(x, y, 210, 20).build());
            y += 24;
            addRenderableWidget(Button.builder(Component.literal("Attack interval: " + Client.killAuraInterval + " ticks"), b -> {
                Client.killAuraInterval = Client.killAuraInterval >= 40 ? 1 : Client.killAuraInterval + 1;
                Client.save();
                rebuildWidgets();
            }).bounds(x, y, 210, 20).build());
            y += 24;
            addRenderableWidget(Button.builder(Component.literal("Hostile targets only: " + Client.targetHostilesOnly), b -> {
                Client.targetHostilesOnly = !Client.targetHostilesOnly;
                Client.save();
                rebuildWidgets();
            }).bounds(x, y, 210, 20).build());
            y += 24;
            addRenderableWidget(Button.builder(Component.literal("Prefer low health: " + Client.preferLowHealth), b -> {
                Client.preferLowHealth = !Client.preferLowHealth;
                Client.save();
                rebuildWidgets();
            }).bounds(x, y, 210, 20).build());
            y += 24;
        } else if (module == Module.AIM_ASSIST) {
            addRenderableWidget(Button.builder(Component.literal("Range: " + Client.aimRange + " blocks"), b -> {
                Client.aimRange = Client.aimRange >= 32.0 ? 1.0 : Math.min(32.0, Client.aimRange + 1.0);
                Client.save();
                rebuildWidgets();
            }).bounds(x, y, 210, 20).build());
            y += 24;
            addRenderableWidget(Button.builder(Component.literal("Sensitivity: " + Client.aimSensitivity), b -> {
                Client.aimSensitivity = Client.aimSensitivity >= 1.0 ? 0.1
                        : Math.min(1.0, Math.round((Client.aimSensitivity + 0.1) * 10) / 10.0);
                Client.save();
                rebuildWidgets();
            }).bounds(x, y, 210, 20).build());
            y += 24;
            addRenderableWidget(Button.builder(Component.literal("Smoothness: " + Client.aimSmoothness), b -> {
                Client.aimSmoothness = Client.aimSmoothness >= 0.5 ? 0.02
                        : Math.min(0.5, Math.round((Client.aimSmoothness + 0.02) * 100) / 100.0);
                Client.save();
                rebuildWidgets();
            }).bounds(x, y, 210, 20).build());
            y += 24;
        } else if (module == Module.XRAY) {
            addRenderableWidget(Button.builder(Component.literal("Configure blocks and range"), b ->
                    minecraft.setScreen(new XrayScreen(this))).bounds(x, y, 210, 20).build());
            y += 24;
        } else if (module == Module.BLOCK_ESP) {
            addRenderableWidget(Button.builder(Component.literal("Configure selected blocks"), b ->
                    minecraft.setScreen(new BlockEspScreen(this))).bounds(x, y, 210, 20).build());
            y += 24;
            addRenderableWidget(Button.builder(Component.literal("Radius: " + Client.blockEspRadius + " blocks"), b -> {
                Client.blockEspRadius = Client.blockEspRadius >= 512 ? 1 : Math.min(512, Client.blockEspRadius + 16);
                Client.save();
                rebuildWidgets();
            }).bounds(x, y, 210, 20).build());
            y += 24;
            addRenderableWidget(Button.builder(Component.literal("Distance: " + Client.blockEspDistance + " blocks"), b -> {
                Client.blockEspDistance = Client.blockEspDistance >= 512 ? 1 : Math.min(512, Client.blockEspDistance + 16);
                Client.save();
                rebuildWidgets();
            }).bounds(x, y, 210, 20).build());
            y += 24;
        } else if (module == Module.PLAYER_ESP) {
            addRenderableWidget(Button.builder(Component.literal("Configure players"), b ->
                    minecraft.setScreen(new PlayerEspScreen(this))).bounds(x, y, 210, 20).build());
            y += 24;
            addRenderableWidget(Button.builder(Component.literal("Distance: " + Client.playerEspDistance + " blocks"), b -> {
                Client.playerEspDistance = Client.playerEspDistance >= 512 ? 16 : Math.min(512, Client.playerEspDistance + 16);
                Client.save();
                rebuildWidgets();
            }).bounds(x, y, 210, 20).build());
            y += 24;
        } else {
            y += 24;
        }

        addRenderableWidget(Button.builder(Component.literal("Reset Module"), b -> {
            Client.reset(module);
            rebuildWidgets();
        }).bounds(x, Math.min(y, height - 52), 102, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(x + 108, Math.min(y, height - 52), 102, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, "DeathSpiderXD | " + module.title, width / 2, 14, Client.CYAN);
        if (module != Module.KILL_AURA && module != Module.AIM_ASSIST && module != Module.XRAY
                && module != Module.BLOCK_ESP && module != Module.PLAYER_ESP)
            graphics.drawCenteredString(font, "This module has no additional configurable values.", width / 2, 75,
                    0xFFAAAAAA);
        if (module.localOnly && !Client.isLocal())
            graphics.drawCenteredString(font, "This module is restricted to unpublished single-player worlds.",
                    width / 2, height - 18, 0xFFFFAA55);
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
