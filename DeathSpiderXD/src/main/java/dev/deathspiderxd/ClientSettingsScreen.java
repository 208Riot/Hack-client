package dev.deathspiderxd;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;

public class ClientSettingsScreen extends Screen {
    private final Screen parent;
    private EditBox profileName;
    private String savedProfileName = "";
    private String status = "";
    private boolean waitingForKey;

    public ClientSettingsScreen(Screen parent) {
        super(Component.literal("DeathSpiderXD Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = width / 2 - 105;
        addRenderableWidget(Button.builder(Component.literal(keyLabel()), b -> {
            waitingForKey = true;
            status = "Press a key to bind the ClickGUI (Esc cancels).";
            rebuildWidgets();
        }).bounds(x, 38, 210, 20).build());

        profileName = new EditBox(font, x, 72, 210, 20, Component.literal("Profile name"));
        profileName.setMaxLength(32);
        profileName.setHint(Component.literal("Profile name"));
        profileName.setValue(savedProfileName);
        profileName.setResponder(value -> savedProfileName = value);
        addRenderableWidget(profileName);
        addRenderableWidget(Button.builder(Component.literal("Save Profile"), b -> saveProfile())
                .bounds(x, 98, 102, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Load Profile"), b -> loadProfile())
                .bounds(x + 108, 98, 102, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Reset All Settings"), b -> {
            Client.resetAll();
            status = "Settings reset.";
        }).bounds(x, 128, 210, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(x, 158, 210, 20).build());
    }

    private static String keyLabel() {
        String key = GLFW.glfwGetKeyName(Client.guiKey, 0);
        return "ClickGUI key: " + (key == null ? "Key " + Client.guiKey : key.toUpperCase());
    }

    private void saveProfile() {
        try {
            Client.saveProfile(profileName.getValue().trim());
            status = "Profile saved.";
        } catch (IOException | IllegalArgumentException e) {
            status = e.getMessage() == null ? "Could not save profile." : e.getMessage();
        }
    }

    private void loadProfile() {
        try {
            Client.loadProfile(profileName.getValue().trim());
            status = "Profile loaded.";
        } catch (IOException | IllegalArgumentException e) {
            status = e.getMessage() == null ? "Could not load profile." : e.getMessage();
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (waitingForKey) {
            if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
                waitingForKey = false;
                status = "";
            } else if (event.key() > GLFW.GLFW_KEY_UNKNOWN) {
                Client.guiKey = event.key();
                Client.save();
                waitingForKey = false;
                status = "ClickGUI key updated.";
            }
            rebuildWidgets();
            profileName.setValue(savedProfileName);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, "DeathSpiderXD | Configuration", width / 2, 14, Client.CYAN);
        if (!status.isEmpty()) graphics.drawCenteredString(font, status, width / 2, height - 24, 0xFFAAAAAA);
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
