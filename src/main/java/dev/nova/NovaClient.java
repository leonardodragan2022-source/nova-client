package dev.nova;

import com.mojang.blaze3d.platform.InputConstants;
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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class NovaClient implements ClientModInitializer {
    static Config config;
    static final Benchmark benchmark = new Benchmark();
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private final ArrayDeque<Long> clicks = new ArrayDeque<>();
    private boolean wasDown;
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
        if (mc.player == null) return;

        config.mods.forEach((name, m) -> {
            if (!m.on) return;
            String text = switch (name) {
                case "FPS" -> mc.getFps() + " FPS";
                case "CPS" -> clicks.size() + " CPS";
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
                default -> null;
            };
            g.pose().pushMatrix();
            g.pose().translate(m.x, m.y);
            g.pose().scale(m.scale, m.scale);
            if (name.equals("Armor")) armor(g, mc);
            else if (name.equals("Potions")) potions(g, mc, m.color);
            else if (text != null) line(g, mc, text, 0, m.color);
            g.pose().popMatrix();
        });
    }

    private static void line(GuiGraphics g, Minecraft mc, String text, int y, int color) {
        g.fill(-2, y - 2, mc.font.width(text) + 2, y + 10, 0x90000000);
        g.drawString(mc.font, text, 0, y, color);
    }

    private static void armor(GuiGraphics g, Minecraft mc) {
        int y = 0;
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            var stack = mc.player.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            g.renderItem(stack, 0, y);
            if (stack.isDamageableItem())
                g.drawString(mc.font, String.valueOf(stack.getMaxDamage() - stack.getDamageValue()), 20, y + 4, 0xFFFFFFFF);
            y += 18;
        }
    }

    private static void potions(GuiGraphics g, Minecraft mc, int color) {
        int y = 0;
        for (var effect : mc.player.getActiveEffects()) {
            String time = effect.isInfiniteDuration() ? "**" : effect.getDuration() / 20 + "s";
            line(g, mc, effect.getEffect().value().getDisplayName().getString() + " " + (effect.getAmplifier() + 1) + "  " + time, y, color);
            y += 12;
        }
    }

    private static String key(KeyMapping k, String label) {
        return k.isDown() ? "[" + label + "]" : " " + label + " ";
    }
}
