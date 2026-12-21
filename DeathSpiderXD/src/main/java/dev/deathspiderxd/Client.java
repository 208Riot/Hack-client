package dev.deathspiderxd;

import com.mojang.blaze3d.platform.InputConstants;
import dev.deathspiderxd.mixin.GameModeAccessor;
import dev.deathspiderxd.mixin.MinecraftAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;
import java.util.Set;

public class Client implements ClientModInitializer {
    public static final int CYAN = 0xFF00FFFF;
    public static final Set<String> XRAY_BLOCKS = ConcurrentHashMap.newKeySet();
    private static volatile boolean localWorldAllowed;
    private final List<BlockPos> ores = new ArrayList<>();
    private int scanTimer;
    private static final Path DIR = FabricLoader.getInstance().getConfigDir();
    private final ArrayDeque<Long> clicks = new ArrayDeque<>();
    private boolean shiftDown, mouseDown, xrayApplied, flyApplied, walkApplied, brightApplied;
    private static String notice = "";
    private static long noticeUntil;

    public static boolean isLocal() {
        return localWorldAllowed;
    }

    @Override
    public void onInitializeClient() {
        load();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("deathspiderxd", "hud"),
                (g, delta) -> hud(g));
    }

    public static void toggle(Module m) {
        m.enabled = !m.enabled;
        notice = m.title + (m.enabled ? " ON" : " OFF")
                + (m.enabled && !m.active() ? " (single-player only)" : "");
        noticeUntil = System.currentTimeMillis() + 2000;
        save();
    }

    private void tick(Minecraft mc) {
        localWorldAllowed = mc.hasSingleplayerServer() && mc.getSingleplayerServer() != null
                && !mc.getSingleplayerServer().isPublished();
        boolean shift = InputConstants.isKeyDown(mc.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
        if (shift && !shiftDown && mc.screen == null) mc.setScreen(new ClickGui());
        shiftDown = shift;

        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null) {
            xrayApplied = false;
            flyApplied = brightApplied = false;
            return;
        }
        if (xrayApplied != Module.XRAY.active()) {
            xrayApplied = !xrayApplied;
            mc.levelRenderer.allChanged();
        }

        outlines(mc, p);

        boolean bright = Module.FULLBRIGHT.active() || Module.XRAY.active();
        if (bright && !p.hasEffect(MobEffects.NIGHT_VISION)) {
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, false, false));
            brightApplied = true;
        } else if (!bright && brightApplied) {
            p.removeEffect(MobEffects.NIGHT_VISION);
            brightApplied = false;
        }

        if (Module.FLY.active()) {
            p.getAbilities().mayfly = true;
            p.getAbilities().setFlyingSpeed(0.05f * Module.FLY.level);
            flyApplied = true;
        } else if (flyApplied) {
            boolean creative = p.isCreative() || p.isSpectator();
            p.getAbilities().mayfly = creative;
            if (!creative) p.getAbilities().flying = false;
            p.getAbilities().setFlyingSpeed(0.05f);
            flyApplied = false;
        }

        if (Module.AUTO_WALK.active() && mc.screen == null) {
            mc.options.keyUp.setDown(true);
            walkApplied = true;
        } else if (walkApplied) {
            mc.options.keyUp.setDown(false);
            walkApplied = false;
        }

        if (mc.screen != null) return;
        if (Module.AUTO_SPRINT.active() && mc.options.keyUp.isDown() && !p.isShiftKeyDown()) p.setSprinting(true);
        if (Module.FAST_PLACE.active()) ((MinecraftAccessor) mc).setRightClickDelay(0);
        if (Module.FAST_BREAK.active()) ((GameModeAccessor) mc.gameMode).setDestroyDelay(0);

        if (Module.AUTO_TOTEM.active() && !p.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
            for (int i = 9; i < 45; i++) {
                if (p.inventoryMenu.getSlot(i).getItem().is(Items.TOTEM_OF_UNDYING)) {
                    mc.gameMode.handleInventoryMouseClick(p.inventoryMenu.containerId, i, 40, ClickType.SWAP, p);
                    break;
                }
            }
        }

        if (Module.KILL_AURA.active() || Module.AIM_ASSIST.active()) combat(mc, p);
    }

    /** Cyan boxes around selected blocks within 16 blocks. Rescans once a second. */
    private void outlines(Minecraft mc, LocalPlayer p) {
        if (!Module.XRAY.active()) {
            ores.clear();
            scanTimer = 0;
            return;
        }
        if (scanTimer-- <= 0) {
            scanTimer = 20;
            ores.clear();
            BlockPos c = p.blockPosition();
            for (BlockPos pos : BlockPos.betweenClosed(c.offset(-16, -16, -16), c.offset(16, 16, 16))) {
                var block = mc.level.getBlockState(pos).getBlock();
                if (XRAY_BLOCKS.contains(BuiltInRegistries.BLOCK.getKey(block).toString())) ores.add(pos.immutable());
                if (ores.size() >= 256) break;
            }
        }
        int color = ((85 * Module.XRAY.level) << 24) | 0x00FFFF;
        try (var ignored = mc.collectPerTickGizmos()) {
            for (BlockPos pos : ores) Gizmos.cuboid(pos, GizmoStyle.stroke(color)).setAlwaysOnTop();
        }
    }

    public static void saveBlocks() {
        try { Files.write(DIR.resolve("deathspiderxd-xray.txt"), XRAY_BLOCKS.stream().sorted().toList()); }
        catch (IOException e) { System.err.println("DeathSpiderXD config: " + e); }
    }

    /** Hostile mobs only; never players. */
    private void combat(Minecraft mc, LocalPlayer p) {
        LivingEntity target = null;
        double best = 36;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Enemy && e instanceof LivingEntity l && l.isAlive() && p.hasLineOfSight(l)) {
                double d = p.distanceToSqr(l);
                if (d < best) { best = d; target = l; }
            }
        }
        if (target == null) return;
        if (Module.AIM_ASSIST.active()) {
            double dx = target.getX() - p.getX(), dz = target.getZ() - p.getZ();
            double dy = target.getEyeY() - p.getEyeY();
            float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90f;
            float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
            float speed = 0.08f * Module.AIM_ASSIST.level;
            float turn = ((yaw - p.getYRot()) % 360f + 540f) % 360f - 180f;
            p.setYRot(p.getYRot() + turn * speed);
            p.setXRot(p.getXRot() + (pitch - p.getXRot()) * speed);
        }
        double reach = 2.5 + 0.25 * Module.KILL_AURA.level;
        if (Module.KILL_AURA.active() && best <= reach * reach && p.getAttackStrengthScale(0) >= 1) {
            mc.gameMode.attack(p, target);
            p.swing(InteractionHand.MAIN_HAND);
        }
    }

    private void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.options.hideGui) return;
        int w = g.guiWidth(), h = g.guiHeight(), y = 4;
        g.drawString(mc.font, "DeathSpiderXD", 4, y, CYAN);
        if (Module.FPS.active()) g.drawString(mc.font, "FPS " + mc.getFps(), 4, y += 11, -1);
        if (Module.COORDS.active()) g.drawString(mc.font,
                "XYZ " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ(), 4, y += 11, -1);

        long now = System.currentTimeMillis();
        boolean down = GLFW.glfwGetMouseButton(mc.getWindow().handle(), 0) == GLFW.GLFW_PRESS;
        if (down && !mouseDown && mc.screen == null) clicks.add(now);
        mouseDown = down;
        while (!clicks.isEmpty() && now - clicks.peek() > 1000) clicks.poll();
        if (Module.CPS.active()) g.drawString(mc.font, "CPS " + clicks.size(), 4, y += 11, -1);

        if (Module.POTION_HUD.active()) {
            for (MobEffectInstance e : p.getActiveEffects()) {
                String time = e.isInfiniteDuration() ? "inf" : e.getDuration() / 20 + "s";
                g.drawString(mc.font, e.getEffect().value().getDisplayName().getString() + " " + time,
                        4, y += 11, CYAN);
            }
        }
        int ry = 4;
        for (Module m : Module.values()) {
            if (m.active()) { g.drawString(mc.font, m.title, w - mc.font.width(m.title) - 4, ry, CYAN); ry += 10; }
        }
        if (Module.KEYSTROKES.active()) {
            var o = mc.options;
            key(g, mc, "W", 26, h - 70, o.keyUp.isDown());
            key(g, mc, "A", 4, h - 48, o.keyLeft.isDown());
            key(g, mc, "S", 26, h - 48, o.keyDown.isDown());
            key(g, mc, "D", 48, h - 48, o.keyRight.isDown());
        }
        if (Module.ARMOR_HUD.active()) {
            int x = w / 2 + 10;
            for (EquipmentSlot s : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
                item(g, mc, p.getItemBySlot(s), x, h - 58);
                x += 18;
            }
        }
        if (Module.INVENTORY_HUD.active()) {
            int x0 = w - 166, y0 = h - 58;
            g.fill(x0 - 2, y0 - 2, w - 2, h - 2, 0xA0000000);
            for (int i = 9; i < 36; i++) item(g, mc, p.getInventory().getItem(i), x0 + (i % 9) * 18, y0 + (i / 9 - 1) * 18);
        }
        if (Module.TARGET_HUD.active() && mc.crosshairPickEntity instanceof LivingEntity t) {
            String s = t.getDisplayName().getString() + "  HP " + Math.round(t.getHealth()) + "/" + Math.round(t.getMaxHealth());
            g.drawCenteredString(mc.font, s, w / 2, h / 2 + 14, CYAN);
        }
        if (Module.CROSSHAIR.active()) {
            int cx = w / 2, cy = h / 2, n = 2 + Module.CROSSHAIR.level * 2;
            g.fill(cx - n, cy, cx + n + 1, cy + 1, CYAN);
            g.fill(cx, cy - n, cx + 1, cy + n + 1, CYAN);
        }
        if (Module.NOTIFICATIONS.active() && now < noticeUntil) g.drawCenteredString(mc.font, notice, w / 2, 8, CYAN);
    }

    private static void key(GuiGraphics g, Minecraft mc, String s, int x, int y, boolean down) {
        g.fill(x, y, x + 20, y + 20, down ? CYAN : 0xA0000000);
        g.drawString(mc.font, s, x + 7, y + 6, down ? 0xFF000000 : -1);
    }

    private static void item(GuiGraphics g, Minecraft mc, ItemStack s, int x, int y) {
        g.renderItem(s, x, y);
        g.renderItemDecorations(mc.font, s, x, y);
    }

    private static void load() {
        try {
            Path list = DIR.resolve("deathspiderxd-xray.txt");
            if (!Files.exists(list)) {
                StringBuilder sb = new StringBuilder();
                for (String ore : new String[]{"coal", "iron", "copper", "gold", "redstone", "lapis", "diamond", "emerald"}) {
                    sb.append("minecraft:").append(ore).append("_ore\n");
                    sb.append("minecraft:deepslate_").append(ore).append("_ore\n");
                }
                sb.append("minecraft:ancient_debris\nminecraft:nether_quartz_ore\nminecraft:nether_gold_ore\n");
                Files.writeString(list, sb.toString());
            }
            Files.readAllLines(list).forEach(s -> XRAY_BLOCKS.add(s.trim()));
            Path cfg = DIR.resolve("deathspiderxd.txt");
            if (Files.exists(cfg)) for (String line : Files.readAllLines(cfg)) {
                String[] a = line.split(" ");
                for (Module m : Module.values()) if (m.name().equals(a[0]) && a.length == 3) {
                    m.enabled = Boolean.parseBoolean(a[1]);
                    m.level = Math.clamp(Integer.parseInt(a[2]), 1, 3);
                }
            }
        } catch (IOException | NumberFormatException e) {
            System.err.println("DeathSpiderXD config: " + e);
        }
    }

    public static void save() {
        StringBuilder sb = new StringBuilder();
        for (Module m : Module.values()) sb.append(m.name()).append(' ').append(m.enabled).append(' ').append(m.level).append('\n');
        try { Files.writeString(DIR.resolve("deathspiderxd.txt"), sb); }
        catch (IOException e) { System.err.println("DeathSpiderXD config: " + e); }
    }
}
