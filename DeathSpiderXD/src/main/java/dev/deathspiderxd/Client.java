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
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.player.Player;

public class Client implements ClientModInitializer {
    public static final int CYAN = 0xFF00FFFF;
    public static final Set<String> XRAY_BLOCKS = ConcurrentHashMap.newKeySet();
    public static final Set<String> ESP_BLOCKS = ConcurrentHashMap.newKeySet();
    public static final Set<String> HIDDEN_PLAYERS = ConcurrentHashMap.newKeySet();
    public static int blockEspRadius = 16;
    public static int blockEspDistance = 32;
    public static int blockEspColor = 0xFF00FFFF;
    public static int playerEspColor = 0xFF00FFFF;
    public static int playerEspDistance = 128;
    public static int guiKey = GLFW.GLFW_KEY_H;
    public static double killAuraRange = 3.5;
    public static int killAuraInterval = 10;
    public static boolean targetHostilesOnly = true;
    public static boolean preferLowHealth;
    public static double aimRange = 6.0;
    public static double aimSensitivity = 0.65;
    public static double aimSmoothness = 0.16;
    public static int xrayRadiusChunks = 1;
    public static int xrayColor = 0xFF00FFFF;
    private final List<BlockPos> ores = new ArrayList<>();
    private Iterator<BlockPos> scanPositions;
    private int scanChunkX = Integer.MIN_VALUE, scanChunkZ = Integer.MIN_VALUE, scanRadius = -1;
    private LivingEntity combatTarget;
    private long lastAuraAttackTick = Long.MIN_VALUE;
    private long lastTargetScanTick = Long.MIN_VALUE;
    private static final Path DIR = FabricLoader.getInstance().getConfigDir();
    private final ArrayDeque<Long> clicks = new ArrayDeque<>();
    private boolean guiDown, mouseDown, xrayApplied, flyApplied, walkApplied, brightApplied;
    private static String notice = "";
    private static long noticeUntil;

    public static boolean isLocal() {
        Minecraft mc = Minecraft.getInstance();
        return mc.hasSingleplayerServer() && mc.getSingleplayerServer() != null
                && !mc.getSingleplayerServer().isPublished();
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
        boolean keyDown = InputConstants.isKeyDown(mc.getWindow(), guiKey);
        if (keyDown && !guiDown && mc.screen == null) mc.setScreen(new ClickGui());
        guiDown = keyDown;

        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null) {
            flyApplied = brightApplied = false;
            combatTarget = null;
            lastAuraAttackTick = lastTargetScanTick = Long.MIN_VALUE;
            return;
        }
        if (xrayApplied != Module.XRAY.active()) {
            xrayApplied = !xrayApplied;
            mc.levelRenderer.allChanged();
        }

        outlines(mc, p);
        blockEsp(mc, p);
        playerEsp(mc, p);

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

    /** Scans a bounded number of positions per tick to avoid large-radius frame spikes. */
    private void outlines(Minecraft mc, LocalPlayer p) {
        if (!Module.XRAY.active()) {
            ores.clear();
            scanPositions = null;
            scanChunkX = scanChunkZ = Integer.MIN_VALUE;
            return;
        }
        int chunkX = p.getBlockX() >> 4, chunkZ = p.getBlockZ() >> 4;
        int radiusChunks = Math.clamp(xrayRadiusChunks, 1, 32);
        if (scanPositions == null || chunkX != scanChunkX || chunkZ != scanChunkZ || radiusChunks != scanRadius) {
            ores.clear();
            BlockPos c = p.blockPosition();
            int radius = radiusChunks * 16;
            scanChunkX = chunkX;
            scanChunkZ = chunkZ;
            scanRadius = radiusChunks;
            scanPositions = BlockPos.betweenClosed(
                    c.offset(-radius, -16, -radius), c.offset(radius, 16, radius)).iterator();
        }
        for (int i = 0; i < 2048 && scanPositions.hasNext(); i++) {
            BlockPos pos = scanPositions.next();
            var block = mc.level.getBlockState(pos).getBlock();
            if (XRAY_BLOCKS.contains(BuiltInRegistries.BLOCK.getKey(block).toString())) {
                if (ores.size() == 512) ores.remove(0);
                ores.add(pos.immutable());
            }
        }
        if (!scanPositions.hasNext()) {
            scanPositions = null;
        }
        try (var ignored = mc.collectPerTickGizmos()) {
            for (BlockPos pos : ores) Gizmos.cuboid(pos, GizmoStyle.stroke(xrayColor)).setAlwaysOnTop();
        }
    }

    public static void saveBlocks() {
        try {
            writeAtomically(DIR.resolve("deathspiderxd-xray.txt"), XRAY_BLOCKS.stream().sorted().toList());
            writeAtomically(DIR.resolve("deathspiderxd-blockesp.txt"), ESP_BLOCKS.stream().sorted().toList());
            writeAtomically(DIR.resolve("deathspiderxd-hiddenplayers.txt"), HIDDEN_PLAYERS.stream().sorted().toList());
        }
        catch (IOException e) { System.err.println("DeathSpiderXD config: " + e); }
    }

    private void blockEsp(Minecraft mc, LocalPlayer player) {
        if (!Module.BLOCK_ESP.active() || ESP_BLOCKS.isEmpty()) return;
        int radius = Math.clamp(blockEspRadius, 1, 512);
        BlockPos center = player.blockPosition();
        int count = 0;
        try (var ignored = mc.collectPerTickGizmos()) {
            for (BlockPos pos : BlockPos.betweenClosed(
                    center.offset(-radius, -radius, -radius), center.offset(radius, radius, radius))) {
                if (pos.distSqr(center) > blockEspDistance * blockEspDistance) continue;
                String id = BuiltInRegistries.BLOCK.getKey(mc.level.getBlockState(pos).getBlock()).toString();
                if (ESP_BLOCKS.contains(id)) {
                    Gizmos.cuboid(pos, GizmoStyle.stroke(blockEspColor)).setAlwaysOnTop();
                    if (++count >= 512) break;
                }
            }
        }
    }

    private void playerEsp(Minecraft mc, LocalPlayer player) {
        if (!Module.PLAYER_ESP.active()) return;
        try (var ignored = mc.collectPerTickGizmos()) {
            for (Player target : mc.level.players()) {
                if (target == player || HIDDEN_PLAYERS.contains(target.getUUID().toString())) continue;
                if (target.distanceToSqr(player) > playerEspDistance * playerEspDistance) continue;
                Gizmos.cuboid(target.blockPosition(), GizmoStyle.stroke(playerEspColor)).setAlwaysOnTop();
            }
        }
    }

    /** A stable, visibility-checked hostile-mob target; player entities are never selected. */
    private void combat(Minecraft mc, LocalPlayer p) {
        long tick = p.level().getGameTime();
        if (tick < lastAuraAttackTick) lastAuraAttackTick = Long.MIN_VALUE;
        double searchRange = Math.max(Module.AIM_ASSIST.active() ? aimRange : 0,
                Module.KILL_AURA.active() ? killAuraRange : 0);
        double rangeSquared = searchRange * searchRange;
        if (!isValidTarget(p, combatTarget, rangeSquared)) {
            combatTarget = null;
            if (lastTargetScanTick == Long.MIN_VALUE || tick - lastTargetScanTick >= 5) {
                combatTarget = findTarget(mc, p, rangeSquared);
                lastTargetScanTick = tick;
            }
        }
        LivingEntity target = combatTarget;
        if (target == null) return;
        if (Module.AIM_ASSIST.active()) {
            double dx = target.getX() - p.getX(), dz = target.getZ() - p.getZ();
            double dy = target.getEyeY() - p.getEyeY();
            float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90f;
            float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
            float turn = ((yaw - p.getYRot()) % 360f + 540f) % 360f - 180f;
            float factor = (float) Math.clamp(aimSensitivity * aimSmoothness, 0.01, 0.35);
            p.setYRot(p.getYRot() + Math.clamp(turn * factor, -4f, 4f));
            p.setXRot(Math.clamp(p.getXRot() + Math.clamp((pitch - p.getXRot()) * factor, -3f, 3f),
                    -90f, 90f));
        }
        double distanceSquared = p.distanceToSqr(target);
        long interval = Math.clamp(killAuraInterval, 1, 40);
        if (Module.KILL_AURA.active() && distanceSquared <= killAuraRange * killAuraRange
                && tick - lastAuraAttackTick >= interval && p.getAttackStrengthScale(0) >= 1) {
            mc.gameMode.attack(p, target);
            p.swing(InteractionHand.MAIN_HAND);
            lastAuraAttackTick = tick;
        }
    }

    private boolean isValidTarget(LocalPlayer player, LivingEntity target, double rangeSquared) {
        return target != null && target.isAlive() && target.level() == player.level()
                && (!(target instanceof net.minecraft.world.entity.player.Player))
                && (!targetHostilesOnly || target instanceof Enemy)
                && player.distanceToSqr(target) <= rangeSquared && player.hasLineOfSight(target);
    }

    private LivingEntity findTarget(Minecraft mc, LocalPlayer player, double rangeSquared) {
        LivingEntity bestTarget = null;
        double bestDistance = Double.MAX_VALUE;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity candidate) || !isValidTarget(player, candidate, rangeSquared)) continue;
            double distance = player.distanceToSqr(candidate);
            boolean better = preferLowHealth && bestTarget != null
                    ? candidate.getHealth() < bestTarget.getHealth()
                    : distance < bestDistance;
            if (better) {
                bestTarget = candidate;
                bestDistance = distance;
            }
        }
        return bestTarget;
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
        if (Module.PLAYER_ESP.active()) {
            for (Player target : mc.level.players()) {
                if (target == p || HIDDEN_PLAYERS.contains(target.getUUID().toString())) continue;
                double distance = Math.sqrt(p.distanceToSqr(target));
                if (distance <= playerEspDistance)
                    g.drawString(mc.font, target.getDisplayName().getString() + "  " + (int) distance + "m",
                            4, y += 11, playerEspColor);
            }
        }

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
                writeAtomically(list, defaultBlocks().stream().sorted().toList());
            }
            Files.readAllLines(list).stream().map(String::trim).filter(s -> !s.isEmpty()).forEach(XRAY_BLOCKS::add);
            Path espList = DIR.resolve("deathspiderxd-blockesp.txt");
            if (Files.exists(espList))
                Files.readAllLines(espList).stream().map(String::trim).filter(s -> !s.isEmpty()).forEach(ESP_BLOCKS::add);
            Path hiddenList = DIR.resolve("deathspiderxd-hiddenplayers.txt");
            if (Files.exists(hiddenList))
                Files.readAllLines(hiddenList).stream().map(String::trim).filter(s -> !s.isEmpty()).forEach(HIDDEN_PLAYERS::add);
            Path cfg = DIR.resolve("deathspiderxd.txt");
            if (Files.exists(cfg)) readConfig(cfg);
        } catch (IOException e) {
            System.err.println("DeathSpiderXD config: " + e);
        }
    }

    public static void save() {
        List<String> lines = new ArrayList<>();
        for (Module m : Module.values()) {
            lines.add("module." + m.name() + ".enabled=" + m.enabled);
            lines.add("module." + m.name() + ".level=" + m.level);
        }
        lines.add("guiKey=" + guiKey);
        lines.add("killAuraRange=" + killAuraRange);
        lines.add("killAuraInterval=" + killAuraInterval);
        lines.add("targetHostilesOnly=" + targetHostilesOnly);
        lines.add("preferLowHealth=" + preferLowHealth);
        lines.add("aimRange=" + aimRange);
        lines.add("aimSensitivity=" + aimSensitivity);
        lines.add("aimSmoothness=" + aimSmoothness);
        lines.add("xrayRadiusChunks=" + xrayRadiusChunks);
        lines.add("xrayColor=" + Integer.toUnsignedString(xrayColor));
        lines.add("blockEspRadius=" + blockEspRadius);
        lines.add("blockEspDistance=" + blockEspDistance);
        lines.add("blockEspColor=" + Integer.toUnsignedString(blockEspColor));
        lines.add("playerEspColor=" + Integer.toUnsignedString(playerEspColor));
        lines.add("playerEspDistance=" + playerEspDistance);
        for (String id : ESP_BLOCKS) lines.add("espBlock=" + id);
        for (String uuid : HIDDEN_PLAYERS) lines.add("hiddenPlayer=" + uuid);
        try { writeAtomically(DIR.resolve("deathspiderxd.txt"), lines); }
        catch (IOException e) { System.err.println("DeathSpiderXD config: " + e); }
    }

    public static void reset(Module module) {
        module.enabled = false;
        module.level = 2;
        if (module == Module.KILL_AURA) {
            killAuraRange = 3.5;
            killAuraInterval = 10;
            targetHostilesOnly = true;
            preferLowHealth = false;
        } else if (module == Module.AIM_ASSIST) {
            aimRange = 6.0;
            aimSensitivity = 0.65;
            aimSmoothness = 0.16;
        } else if (module == Module.XRAY) {
            xrayRadiusChunks = 1;
            xrayColor = 0xFF00FFFF;
            XRAY_BLOCKS.clear();
            XRAY_BLOCKS.addAll(defaultBlocks());
            saveBlocks();
        } else if (module == Module.BLOCK_ESP) {
            blockEspRadius = 16;
            blockEspDistance = 32;
            blockEspColor = 0xFF00FFFF;
            ESP_BLOCKS.clear();
        } else if (module == Module.PLAYER_ESP) {
            playerEspColor = 0xFF00FFFF;
            playerEspDistance = 128;
            HIDDEN_PLAYERS.clear();
        }
        save();
    }

    public static void resetAll() {
        resetValuesToDefaults();
        XRAY_BLOCKS.clear();
        XRAY_BLOCKS.addAll(defaultBlocks());
        saveBlocks();
        save();
    }

    private static void resetValuesToDefaults() {
        for (Module module : Module.values()) {
            module.enabled = false;
            module.level = 2;
        }
        guiKey = GLFW.GLFW_KEY_H;
        killAuraRange = 3.5;
        killAuraInterval = 10;
        targetHostilesOnly = true;
        preferLowHealth = false;
        aimRange = 6.0;
        aimSensitivity = 0.65;
        aimSmoothness = 0.16;
        xrayRadiusChunks = 1;
        xrayColor = 0xFF00FFFF;
        blockEspRadius = 16;
        blockEspDistance = 32;
        blockEspColor = 0xFF00FFFF;
        playerEspColor = 0xFF00FFFF;
        playerEspDistance = 128;
        ESP_BLOCKS.clear();
        HIDDEN_PLAYERS.clear();
    }

    public static void saveProfile(String name) throws IOException {
        Path profile = profilePath(name);
        save();
        writeAtomically(profile, Files.readAllLines(DIR.resolve("deathspiderxd.txt")));
        Path blocks = DIR.resolve("deathspiderxd-xray.txt");
        if (Files.exists(blocks))
            writeAtomically(profile.resolveSibling(profile.getFileName() + ".blocks"), Files.readAllLines(blocks));
    }

    public static void loadProfile(String name) throws IOException {
        Path profile = profilePath(name);
        if (!Files.isRegularFile(profile)) throw new IOException("Profile not found");
        resetValuesToDefaults();
        XRAY_BLOCKS.clear();
        XRAY_BLOCKS.addAll(defaultBlocks());
        ESP_BLOCKS.clear();
        HIDDEN_PLAYERS.clear();
        readConfig(profile);
        Path blocks = profile.resolveSibling(profile.getFileName() + ".blocks");
        if (Files.exists(blocks)) {
            XRAY_BLOCKS.clear();
            Files.readAllLines(blocks).stream().map(String::trim).filter(s -> !s.isEmpty()).forEach(XRAY_BLOCKS::add);
        }
        saveBlocks();
        save();
    }

    private static Path profilePath(String name) {
        if (name == null || !name.matches("[A-Za-z0-9_-]{1,32}"))
            throw new IllegalArgumentException("Profile names may contain only letters, numbers, _ and -");
        return DIR.resolve("deathspiderxd-profiles").resolve(name + ".txt");
    }

    private static void readConfig(Path path) throws IOException {
        for (String line : Files.readAllLines(path)) {
            String[] entry = line.split("=", 2);
            if (entry.length == 1) {
                String[] legacy = line.trim().split("\\s+");
                if (legacy.length == 3) {
                    try {
                        Module module = Module.valueOf(legacy[0]);
                        module.enabled = parseBoolean(legacy[1]);
                        module.level = Math.clamp(Integer.parseInt(legacy[2]), 1, 3);
                    } catch (IllegalArgumentException ignored) {
                        System.err.println("DeathSpiderXD config: ignoring invalid setting: " + line);
                    }
                }
                continue;
            }
            String key = entry[0].trim(), value = entry[1].trim();
            try {
                if (key.startsWith("module.") && key.endsWith(".enabled")) {
                    Module.valueOf(key.substring(7, key.length() - 8)).enabled = parseBoolean(value);
                } else if (key.startsWith("module.") && key.endsWith(".level")) {
                    Module.valueOf(key.substring(7, key.length() - 6)).level = Math.clamp(Integer.parseInt(value), 1, 3);
                } else switch (key) {
                    case "guiKey" -> guiKey = Math.clamp(Integer.parseInt(value), 1, GLFW.GLFW_KEY_LAST);
                    case "killAuraRange" -> killAuraRange = boundedDouble(value, 1.0, 6.0);
                    case "killAuraInterval" -> killAuraInterval = Math.clamp(Integer.parseInt(value), 1, 40);
                    case "targetHostilesOnly" -> targetHostilesOnly = parseBoolean(value);
                    case "preferLowHealth" -> preferLowHealth = parseBoolean(value);
                    case "aimRange" -> aimRange = boundedDouble(value, 1.0, 32.0);
                    case "aimSensitivity" -> aimSensitivity = boundedDouble(value, 0.1, 1.0);
                    case "aimSmoothness" -> aimSmoothness = boundedDouble(value, 0.02, 0.5);
                    case "xrayRadiusChunks" -> xrayRadiusChunks = Math.clamp(Integer.parseInt(value), 1, 32);
                    case "xrayColor" -> xrayColor = (int) Long.parseUnsignedLong(value);
                    case "blockEspRadius" -> blockEspRadius = Math.clamp(Integer.parseInt(value), 1, 512);
                    case "blockEspDistance" -> blockEspDistance = Math.clamp(Integer.parseInt(value), 1, 512);
                    case "blockEspColor" -> blockEspColor = (int) Long.parseUnsignedLong(value);
                    case "playerEspColor" -> playerEspColor = (int) Long.parseUnsignedLong(value);
                    case "playerEspDistance" -> playerEspDistance = Math.clamp(Integer.parseInt(value), 1, 512);
                    case "espBlock" -> ESP_BLOCKS.add(value);
                    case "hiddenPlayer" -> HIDDEN_PLAYERS.add(value);
                    default -> { }
                }
            } catch (IllegalArgumentException ignored) {
                System.err.println("DeathSpiderXD config: ignoring invalid setting: " + line);
            }
        }
    }

    private static void writeAtomically(Path destination, List<String> lines) throws IOException {
        Files.createDirectories(destination.getParent());
        Path temporary = Files.createTempFile(destination.getParent(), "deathspiderxd-", ".tmp");
        try {
            Files.write(temporary, lines);
            try {
                Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static Set<String> defaultBlocks() {
        Set<String> blocks = ConcurrentHashMap.newKeySet();
        for (String ore : new String[]{"coal", "iron", "copper", "gold", "redstone", "lapis", "diamond", "emerald"}) {
            blocks.add("minecraft:" + ore + "_ore");
            blocks.add("minecraft:deepslate_" + ore + "_ore");
        }
        blocks.add("minecraft:ancient_debris");
        blocks.add("minecraft:nether_quartz_ore");
        blocks.add("minecraft:nether_gold_ore");
        return blocks;
    }

    private static double boundedDouble(String value, double min, double max) {
        double parsed = Double.parseDouble(value);
        if (!Double.isFinite(parsed)) throw new IllegalArgumentException("Expected a finite number");
        return Math.clamp(parsed, min, max);
    }

    private static boolean parseBoolean(String value) {
        if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false"))
            throw new IllegalArgumentException("Expected true or false");
        return Boolean.parseBoolean(value);
    }
}
