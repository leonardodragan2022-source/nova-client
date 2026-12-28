package dev.nova;

import com.mojang.blaze3d.platform.InputConstants;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class NovaClient implements ClientModInitializer {
    static Config config;
    static final Benchmark benchmark = new Benchmark();
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private final ArrayDeque<Long> clicks = new ArrayDeque<>();
    private boolean wasDown, wasRight;
    private final ArrayDeque<Long> rightClicks = new ArrayDeque<>();
    private final long sessionStart = System.currentTimeMillis();
    private Integer normalFov;
    static long stopwatchStart, stopwatchTotal;

    @Override
    public void onInitializeClient() {
        config = Config.load();
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("novaclient", "main"));
        KeyMapping open = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.novaclient.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        KeyMapping zoom = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.novaclient.zoom", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, category));
        KeyMapping watch = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.novaclient.stopwatch", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, category));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.screen != null && mc.screen.getClass() == TitleScreen.class) mc.setScreen(new HomeScreen());
            if (zoom.isDown() && normalFov == null) {
                normalFov = mc.options.fov().get();
                mc.options.fov().set(30);
            } else if (!zoom.isDown() && normalFov != null) {
                mc.options.fov().set(normalFov);
                normalFov = null;
            }
            while (watch.consumeClick()) {
                if (stopwatchStart == 0) stopwatchStart = System.currentTimeMillis();
                else {
                    stopwatchTotal += System.currentTimeMillis() - stopwatchStart;
                    stopwatchStart = 0;
                }
            }
            while (open.consumeClick()) mc.setScreen(new MenuScreen());
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("novaclient", "hud"), (g, delta) -> render(g));
    }

    private void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        benchmark.frame(mc);
        long now = System.currentTimeMillis();
        boolean down = mc.mouseHandler.isLeftPressed();
        if (down && !wasDown && mc.screen == null) clicks.add(now);
        wasDown = down;
        while (!clicks.isEmpty() && now - clicks.peekFirst() > 1000) clicks.removeFirst();
        boolean right = mc.mouseHandler.isRightPressed();
        if (right && !wasRight && mc.screen == null) rightClicks.add(now);
        wasRight = right;
        while (!rightClicks.isEmpty() && now - rightClicks.peekFirst() > 1000) rightClicks.removeFirst();
        if (mc.player == null) return;

        config.mods.forEach((name, m) -> {
            if (!m.on) return;
            if (name.equals("Crosshair dot")) {
                int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
                g.fill(cx - 1, cy - 1, cx + 1, cy + 1, m.color);
                return;
            }
            String text = switch (name) {
                case "FPS" -> mc.getFps() + " FPS";
                case "CPS" -> clicks.size() + " | " + rightClicks.size() + " CPS";
                case "Coordinates" -> String.format("XYZ %.0f %.0f %.0f", mc.player.getX(), mc.player.getY(), mc.player.getZ());
                case "Keystrokes" -> key(mc.options.keyUp, "W") + key(mc.options.keyLeft, "A")
                        + key(mc.options.keyDown, "S") + key(mc.options.keyRight, "D") + key(mc.options.keyJump, "SPACE");
                case "Clock" -> LocalTime.now().format(TIME);
                case "Ping" -> {
                    var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
                    yield info == null ? null : info.getLatency() + " ms";
                }
                case "Direction" -> "Facing " + mc.player.getDirection().getName();
                case "Stopwatch" -> {
                    long ms = stopwatchTotal + (stopwatchStart == 0 ? 0 : now - stopwatchStart);
                    yield String.format("%02d:%02d.%d", ms / 60000, ms / 1000 % 60, ms / 100 % 10);
                }
                case "Frame time" -> String.format("%.1f ms", 1000.0 / Math.max(1, mc.getFps()));
                case "Date" -> LocalDate.now().toString();
                case "Session" -> "Session " + (now - sessionStart) / 60000 + " min";
                case "Memory" -> "RAM " + (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1048576 + " MB";
                case "Server" -> mc.getCurrentServer() == null ? "Singleplayer" : mc.getCurrentServer().ip;
                case "Arrows" -> "Arrows " + count(mc, Items.ARROW);
                case "Totems" -> "Totems " + count(mc, Items.TOTEM_OF_UNDYING);
                case "Held item" -> {
                    var held = mc.player.getMainHandItem();
                    if (held.isEmpty()) yield null;
                    yield held.getHoverName().getString() + (held.isDamageableItem()
                            ? " " + (held.getMaxDamage() - held.getDamageValue()) : " x" + held.getCount());
                }
                case "Target" -> {
                    if (!(mc.hitResult instanceof EntityHitResult hit)) yield null;
                    String info = hit.getEntity().getName().getString();
                    if (hit.getEntity() instanceof LivingEntity living) info += String.format(" %.1f HP", living.getHealth());
                    yield info + String.format(" %.1f m", hit.getLocation().distanceTo(mc.player.getEyePosition()));
                }
                case "Saturation" -> String.format("Saturation %.1f", mc.player.getFoodData().getSaturationLevel());
                case "Rotation" -> String.format("Yaw %.0f Pitch %.0f", Mth.wrapDegrees(mc.player.getYRot()), mc.player.getXRot());
                case "Speed" -> String.format("%.1f blocks/s", mc.player.getDeltaMovement().horizontalDistance() * 20);
                case "Day" -> "Day " + mc.level.getDayTime() / 24000;
                default -> null;
            };
            boolean editing = mc.screen instanceof HudEditor;
            g.pose().pushMatrix();
            g.pose().translate(m.x, m.y);
            g.pose().scale(m.scale, m.scale);
            m.w = 0;
            m.h = 8;
            if (name.equals("Armor")) armor(g, mc, m);
            else if (name.equals("Potions")) potions(g, mc, m);
            else if (text != null) {
                line(g, mc, text, 0, m);
                m.w = mc.font.width(text);
            }
            if (m.w == 0 && editing) {
                line(g, mc, name, 0, m);
                m.w = mc.font.width(name);
            }
            g.pose().popMatrix();
        });
    }

    private static int count(Minecraft mc, Item item) {
        int total = 0;
        var inventory = mc.player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++)
            if (inventory.getItem(i).is(item)) total += inventory.getItem(i).getCount();
        return total;
    }

    private static void line(GuiGraphics g, Minecraft mc, String text, int y, Config.Mod m) {
        if (m.background) g.fill(-2, y - 2, mc.font.width(text) + 2, y + 10, 0x90000000);
        g.drawString(mc.font, text, 0, y, m.color, m.shadow);
    }

    public static String cape() { return config == null ? "none" : config.cape; }

    private static void armor(GuiGraphics g, Minecraft mc, Config.Mod m) {
        int y = 0;
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            var stack = mc.player.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            g.renderItem(stack, 0, y);
            if (stack.isDamageableItem())
                g.drawString(mc.font, String.valueOf(stack.getMaxDamage() - stack.getDamageValue()), 20, y + 4, 0xFFFFFFFF);
            y += 18;
            m.w = 40;
            m.h = y - 2;
        }
    }

    private static void potions(GuiGraphics g, Minecraft mc, Config.Mod m) {
        int y = 0;
        for (var effect : mc.player.getActiveEffects()) {
            String time = effect.isInfiniteDuration() ? "**" : effect.getDuration() / 20 + "s";
            String label = effect.getEffect().value().getDisplayName().getString() + " " + (effect.getAmplifier() + 1) + "  " + time;
            line(g, mc, label, y, m);
            m.w = Math.max(m.w, mc.font.width(label));
            m.h = y + 8;
            y += 12;
        }
    }

    private static String key(KeyMapping k, String label) {
        return k.isDown() ? "[" + label + "]" : " " + label + " ";
    }
}
