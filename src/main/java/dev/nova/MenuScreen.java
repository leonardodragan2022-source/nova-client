package dev.nova;

import java.util.List;
import java.util.Map;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Click a row to toggle, right-click to change color, drag HUD items to move them. */
final class MenuScreen extends Screen {
    private static final int[] COLORS = {0xFFFFFFFF, 0xFF7C9CFF, 0xFF6EE7B7, 0xFFFBBF24, 0xFFF472B6};
    private EditBox search;
    private Config.Mod dragging;
    private int left, top;

    MenuScreen() { super(Component.literal("NOVA Client")); }

    @Override
    protected void init() {
        left = width / 2 - 150;
        top = Math.max(4, height / 2 - 100);
        search = new EditBox(font, left + 10, top + 22, 280, 16, Component.literal("Search"));
        search.setHint(Component.literal("Search..."));
        addRenderableWidget(search);
        button("Apply FPS preset", 138, this::applyPreset);
        button("Restore video settings", 158, this::restore);
        button("Run 60s benchmark", 178, () -> { onClose(); NovaClient.benchmark.begin(); });
        toggle("Toggle sprint", 138, minecraft.options.toggleSprint());
        toggle("Toggle sneak", 158, minecraft.options.toggleCrouch());
    }

    private void button(String label, int dy, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run())
                .bounds(left + 10, top + dy, 138, 18).build());
    }

    private void toggle(String label, int dy, OptionInstance<Boolean> option) {
        addRenderableWidget(Button.builder(Component.literal(label + ": " + (option.get() ? "ON" : "OFF")), b -> {
            option.set(!option.get());
            minecraft.options.save();
            b.setMessage(Component.literal(label + ": " + (option.get() ? "ON" : "OFF")));
        }).bounds(left + 152, top + dy, 138, 18).build());
    }

    private List<Map.Entry<String, Config.Mod>> visible() {
        String q = search.getValue().toLowerCase();
        return NovaClient.config.mods.entrySet().stream()
                .filter(e -> e.getKey().toLowerCase().contains(q)).toList();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(left, top, left + 300, top + 202, 0xE6121420);
        g.fill(left, top, left + 300, top + 2, 0xFF7C9CFF);
        g.drawString(font, "NOVA CLIENT", left + 10, top + 9, 0xFFFFFFFF);
        int i = 0;
        for (var e : visible()) {
            int x = left + i % 2 * 150, y = top + 46 + i++ / 2 * 17;
            g.drawString(font, e.getKey(), x + 12, y, e.getValue().color);
            g.drawString(font, e.getValue().on ? "ON" : "OFF", x + 125, y, e.getValue().on ? 0xFF6EE7B7 : 0xFF8890A0);
        }
        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double x = event.x(), y = event.y();
        int i = 0;
        for (var e : visible()) {
            int cx = left + i % 2 * 150, cy = top + 42 + i++ / 2 * 17;
            if (x >= cx && x < cx + 150 && y >= cy && y < cy + 17) {
                Config.Mod m = e.getValue();
                if (event.button() == 1) m.color = nextColor(m.color);
                else m.on = !m.on;
                return true;
            }
        }
        if (super.mouseClicked(event, doubleClick)) return true;
        for (var e : NovaClient.config.mods.entrySet()) {
            Config.Mod m = e.getValue();
            if (m.on && x >= m.x - 2 && x < m.x + 90 && y >= m.y - 2 && y < m.y + 10) {
                dragging = m;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        for (var m : NovaClient.config.mods.values()) {
            if (m.on && x >= m.x - 2 && x < m.x + 90 * m.scale && y >= m.y - 2 && y < m.y + 12 * m.scale) {
                m.scale = (float) Math.clamp(m.scale + scrollY * 0.1, 0.5, 3.0);
                return true;
            }
        }
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }

    private static int nextColor(int current) {
        for (int i = 0; i < COLORS.length; i++) if (COLORS[i] == current) return COLORS[(i + 1) % COLORS.length];
        return COLORS[0];
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(event, dx, dy);
        dragging.x = (int) Math.clamp(event.x(), 2, width - 20);
        dragging.y = (int) Math.clamp(event.y(), 2, height - 10);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return super.mouseReleased(event);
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
