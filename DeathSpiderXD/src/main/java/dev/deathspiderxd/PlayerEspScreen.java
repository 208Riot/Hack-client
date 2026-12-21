package dev.deathspiderxd;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

public class PlayerEspScreen extends Screen {
    private final Screen parent;

    public PlayerEspScreen(Screen parent) {
        super(Component.literal("Player ESP"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = width / 2 - 105;
        addRenderableWidget(Button.builder(Component.literal("Distance: " + Client.playerEspDistance + " blocks"), b -> {
            Client.playerEspDistance = Client.playerEspDistance >= 512 ? 16 : Math.min(512, Client.playerEspDistance + 16);
            Client.save();
            rebuildWidgets();
        }).bounds(x, 36, 210, 20).build());
        addRenderableWidget(Button.builder(Component.literal("ESP Color"), b -> {
            Client.playerEspColor = (Client.playerEspColor == 0xFF00FFFF) ? 0xFFFFAA00 : 0xFF00FFFF;
            Client.save();
            rebuildWidgets();
        }).bounds(x, 60, 210, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Clear Hidden Players"), b -> {
            Client.HIDDEN_PLAYERS.clear();
            Client.saveBlocks();
            rebuildWidgets();
        }).bounds(x, height - 46, 210, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(x, height - 22, 210, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, "DeathSpiderXD | Player ESP", width / 2, 12, Client.CYAN);
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            graphics.drawCenteredString(font, "Join a world or server to list players.", width / 2, 100, 0xFFAAAAAA);
        } else {
            int y = 88;
            for (Player player : mc.level.players()) {
                if (player == mc.player) continue;
                if (y > height - 72) break;
                String uuid = player.getUUID().toString();
                boolean hidden = Client.HIDDEN_PLAYERS.contains(uuid);
                double distance = mc.player == null ? 0 : Math.sqrt(player.distanceToSqr(mc.player));
                String label = (hidden ? "[hidden] " : "[visible] ") + player.getDisplayName().getString()
                        + "  " + (int) distance + "m";
                boolean hover = mouseX >= width / 2 - 105 && mouseX <= width / 2 + 105
                        && mouseY >= y && mouseY < y + 18;
                graphics.fill(width / 2 - 105, y, width / 2 + 105, y + 17,
                        hover ? 0xFF12303A : 0xFF101319);
                graphics.drawString(font, label, width / 2 - 101, y + 4,
                        hidden ? 0xFFFFAA55 : Client.playerEspColor);
                y += 20;
            }
        }
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubled) {
        if (super.mouseClicked(event, doubled)) return true;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return false;
        int y = 88;
        for (Player player : mc.level.players()) {
            if (player == mc.player) continue;
            if (y > height - 72) break;
            if (event.x() >= width / 2 - 105 && event.x() <= width / 2 + 105
                    && event.y() >= y && event.y() < y + 17) {
                String uuid = player.getUUID().toString();
                if (!Client.HIDDEN_PLAYERS.remove(uuid)) Client.HIDDEN_PLAYERS.add(uuid);
                Client.saveBlocks();
                return true;
            }
            y += 20;
        }
        return false;
    }

    @Override
    public void onClose() {
        Client.save();
        Client.saveBlocks();
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
