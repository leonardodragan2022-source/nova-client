package dev.nova;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Click a card to toggle it, right-click to change its color. */
final class MenuScreen extends Screen {
    private static final int[] COLORS = {0xFFFFFFFF, 0xFF7C9CFF, 0xFF6EE7B7, 0xFFFBBF24, 0xFFF472B6};
    private static final String[] TABS = {"HUD", "PvP", "World", "Settings"};
    private static final int W = 380, H = 220;
    private static String tab = "HUD";
    private EditBox search;
    private int left, top;
    private long opened;
    private final List<Hit> hits = new ArrayList<>();

    private record Hit(int x, int y, int w, int h, Runnable primary, Runnable secondary) {}

    MenuScreen() { super(Component.literal("NOVA Client")); }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        opened = System.currentTimeMillis();
        search = new EditBox(font, left + 268, top + 12, 100, 12, Component.literal("Search"));
        search.setHint(Component.literal("Search..."));
        search.setBordered(false);
        addRenderableWidget(search);
    }

    private static void panel(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + 1, color);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, color);
        g.fill(x, y + 2, x + w, y + h - 2, color);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
    }

    private void button(GuiGraphics g, int mx, int my, int x, int y, int w, String label, boolean active, Runnable click, Runnable rightClick) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + 20;
        panel(g, x, y, w, 20, active ? 0xFF35468F : hover ? 0xFF2A2F45 : 0xFF1C2031);
        g.drawCenteredString(font, label, x + w / 2, y + 6, 0xFFFFFFFF);
        hits.add(new Hit(x, y, w, 20, click, rightClick));
    }

    private void cards(GuiGraphics g, int mx, int my) {
        String q = search.getValue().toLowerCase();
        int i = 0;
        for (String[] group : Config.GROUPS) {
            for (int j = 1; j < group.length && i < 21; j++) {
                String name = group[j];
                if (q.isEmpty() ? !group[0].equals(tab) : !name.toLowerCase().contains(q)) continue;
                Config.Mod m = NovaClient.config.mods.get(name);
                int x = left + 92 + i % 3 * 94, y = top + 36 + i++ / 3 * 24;
                button(g, mx, my, x, y, 90, name, m.on, () -> m.on = !m.on, () -> m.color = nextColor(m.color));
                g.fill(x + 3, y + 8, x + 6, y + 11, m.color);
            }
        }
    }

    private void settings(GuiGraphics g, int mx, int my) {
        Options o = minecraft.options;
        int x = left + 92;
        option(g, mx, my, x, top + 36, "Toggle sprint", o.toggleSprint());
        option(g, mx, my, x + 142, top + 36, "Toggle sneak", o.toggleCrouch());
        button(g, mx, my, x, top + 60, 136, "Apply FPS preset", false, this::applyPreset, null);
        button(g, mx, my, x + 142, top + 60, 136, "Restore video", false, this::restore, null);
        button(g, mx, my, x, top + 84, 278, "Run 60s benchmark", false, () -> {
            minecraft.setScreen(null);
            NovaClient.benchmark.begin();
        }, null);
    }

    private void option(GuiGraphics g, int mx, int my, int x, int y, String label, OptionInstance<Boolean> option) {
        button(g, mx, my, x, y, 136, label, option.get(), () -> {
            option.set(!option.get());
            minecraft.options.save();
        }, null);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x88000000);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        hits.clear();
        float t = Math.min(1f, (System.currentTimeMillis() - opened) / 180f);
        g.pose().pushMatrix();
        g.pose().translate(0, (1 - t) * (1 - t) * 24);
        panel(g, left, top, W, H, 0xF2101320);
        panel(g, left + 262, top + 6, 112, 20, 0xFF1C2031);
        g.drawString(font, "NOVA CLIENT", left + 12, top + 12, 0xFF7C9CFF);
        for (int i = 0; i < TABS.length; i++) {
            String name = TABS[i];
            button(g, mouseX, mouseY, left + 8, top + 36 + i * 24, 76, name, name.equals(tab), () -> {
                tab = name;
                search.setValue("");
            }, null);
        }
        if (tab.equals("Settings") && search.getValue().isEmpty()) settings(g, mouseX, mouseY);
        else cards(g, mouseX, mouseY);
        if (minecraft.level != null)
            button(g, mouseX, mouseY, left + 8, top + H - 28, 76, "Edit HUD", false, () -> minecraft.setScreen(new HudEditor()), null);
        super.render(g, mouseX, mouseY, delta);
        g.pose().popMatrix();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (Hit h : hits) {
            if (event.x() >= h.x && event.x() < h.x + h.w && event.y() >= h.y && event.y() < h.y + h.h) {
                Runnable action = event.button() == 1 ? h.secondary : h.primary;
                if (action != null) action.run();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private static int nextColor(int current) {
        for (int i = 0; i < COLORS.length; i++) if (COLORS[i] == current) return COLORS[(i + 1) % COLORS.length];
        return COLORS[0];
    }

    private void applyPreset() {
        Options o = minecraft.options;
        if (NovaClient.config.previousVideo == null) {
            Config.Video v = new Config.Video();
            v.render = o.renderDistance().get();
            v.simulation = o.simulationDistance().get();
            v.fpsLimit = o.framerateLimit().get();
            v.blend = o.biomeBlendRadius().get();
            v.entityDistance = o.entityDistanceScaling().get();
            v.vsync = o.enableVsync().get();
            v.shadows = o.entityShadows().get();
            NovaClient.config.previousVideo = v;
        }
        o.renderDistance().set(8);
        o.simulationDistance().set(5);
        o.framerateLimit().set(260); // unlimited
        o.biomeBlendRadius().set(0);
        o.entityDistanceScaling().set(0.75);
        o.enableVsync().set(false);
        o.entityShadows().set(false);
        o.save();
        NovaClient.config.save();
    }

    private void restore() {
        Config.Video v = NovaClient.config.previousVideo;
        if (v == null) return;
        Options o = minecraft.options;
        o.renderDistance().set(v.render);
        o.simulationDistance().set(v.simulation);
        o.framerateLimit().set(v.fpsLimit);
        o.biomeBlendRadius().set(v.blend);
        o.entityDistanceScaling().set(v.entityDistance);
        o.enableVsync().set(v.vsync);
        o.entityShadows().set(v.shadows);
        o.save();
        NovaClient.config.previousVideo = null;
        NovaClient.config.save();
    }

    @Override
    public void onClose() { minecraft.setScreen(minecraft.level == null ? new HomeScreen() : null); }

    @Override
    public void removed() { NovaClient.config.save(); }

    @Override
    public boolean isPauseScreen() { return false; }
}
