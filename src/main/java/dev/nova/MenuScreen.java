package dev.nova;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class MenuScreen extends Screen {
    private static final int[] COLORS = {0xFFFFFFFF, 0xFF7C9CFF, 0xFF6EE7B7, 0xFFFBBF24, 0xFFF472B6};
    private static final String[] TABS = {"MODS", "SETTINGS", "COSMETICS"};
    private static final String[] CAPES = {"none", "nebula", "circuit", "ember"};
    private static final int W = 380, H = 230;
    private static String tab = "MODS";
    private String filter = "All", selected;
    private int scroll, left, top;
    private EditBox search;
    private final List<Hit> hits = new ArrayList<>();

    private record Hit(int x, int y, int w, int h, Runnable action) {}

    MenuScreen() { super(Component.literal("Watch?")); }

    static MenuScreen open(String name) {
        tab = name;
        return new MenuScreen();
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        search = new EditBox(font, left + 262, top + 35, 108, 12, Component.literal("Search"));
        search.setHint(Component.literal("Search..."));
        search.setResponder(text -> scroll = 0);
        addRenderableWidget(search);
    }

    private void button(GuiGraphics g, int mx, int my, int x, int y, int w, int h, String label, int color, Runnable action) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
        g.fill(x, y, x + w, y + h, color);
        if (hover) g.fill(x, y, x + w, y + h, 0x30FFFFFF);
        g.drawCenteredString(font, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
        hits.add(new Hit(x, y, w, h, action));
    }

    private static Item icon(String name) {
        return switch (name) {
            case "FPS", "Frame time", "Memory", "Ping" -> Items.REDSTONE;
            case "Clock", "Date", "Session", "Stopwatch", "Day" -> Items.CLOCK;
            case "Coordinates", "Server" -> Items.MAP;
            case "Direction", "Rotation" -> Items.COMPASS;
            case "Armor" -> Items.IRON_CHESTPLATE;
            case "Potions" -> Items.POTION;
            case "Arrows" -> Items.ARROW;
            case "Totems" -> Items.TOTEM_OF_UNDYING;
            case "Target", "Held item" -> Items.DIAMOND_SWORD;
            case "Saturation" -> Items.BREAD;
            case "Speed" -> Items.FEATHER;
            case "Crosshair dot" -> Items.SPYGLASS;
            default -> Items.LEVER;
        };
    }

    private List<String> names() {
        String q = search.getValue().toLowerCase();
        List<String> out = new ArrayList<>();
        for (String[] group : Config.GROUPS)
            for (int j = 1; j < group.length; j++)
                if ((filter.equals("All") || filter.equals(group[0])) && group[j].toLowerCase().contains(q)) out.add(group[j]);
        return out;
    }

    private void mods(GuiGraphics g, int mx, int my) {
        String[] filters = {"All", "HUD", "PvP", "World"};
        for (int i = 0; i < 4; i++) {
            String name = filters[i];
            button(g, mx, my, left + 10 + i * 40, top + 32, 36, 14, name, filter.equals(name) ? 0xFF3B7BE0 : 0xFF252B3D, () -> {
                filter = name;
                scroll = 0;
            });
        }
        List<String> names = names();
        scroll = Math.clamp(scroll, 0, Math.max(0, (names.size() + 3) / 4 - 2));
        for (int i = scroll * 4; i < Math.min(names.size(), scroll * 4 + 8); i++) {
            String name = names.get(i);
            Config.Mod m = NovaClient.config.mods.get(name);
            int n = i - scroll * 4, x = left + 10 + n % 4 * 91, y = top + 52 + n / 4 * 77;
            g.fill(x, y, x + 87, y + 73, 0xFF1C2133);
            g.renderItem(new ItemStack(icon(name)), x + 35, y + 6);
            g.drawCenteredString(font, name, x + 43, y + 28, 0xFFFFFFFF);
            button(g, mx, my, x + 3, y + 42, 81, 12, "OPTIONS", 0xFF333A52, () -> selected = name);
            button(g, mx, my, x + 3, y + 56, 81, 14, m.on ? "ENABLED" : "DISABLED", m.on ? 0xFF2E9E5B : 0xFFA8324A, () -> m.on = !m.on);
        }
    }

    private void options(GuiGraphics g, int mx, int my) {
        Config.Mod m = NovaClient.config.mods.get(selected);
        int x = left + 100, dark = 0xFF252B3D;
        g.drawCenteredString(font, selected + "  (size " + Math.round(m.scale * 100) + "%)", left + W / 2, top + 36, m.color);
        button(g, mx, my, x, top + 54, 180, 18, "Change color", dark, () -> m.color = nextColor(m.color));
        button(g, mx, my, x, top + 76, 88, 18, "Smaller", dark, () -> m.scale = Math.max(0.5f, m.scale - 0.1f));
        button(g, mx, my, x + 92, top + 76, 88, 18, "Bigger", dark, () -> m.scale = Math.min(3f, m.scale + 0.1f));
        button(g, mx, my, x, top + 98, 180, 18, "Background: " + (m.background ? "ON" : "OFF"), dark, () -> m.background = !m.background);
        button(g, mx, my, x, top + 120, 180, 18, "Text shadow: " + (m.shadow ? "ON" : "OFF"), dark, () -> m.shadow = !m.shadow);
        button(g, mx, my, x, top + 142, 180, 18, "Reset", dark, () -> {
            m.color = 0xFFFFFFFF;
            m.scale = 1f;
            m.background = m.shadow = true;
        });
        button(g, mx, my, x, top + 172, 180, 18, "Back", 0xFF3B7BE0, () -> selected = null);
    }

    private void cosmetics(GuiGraphics g, int mx, int my) {
        for (int i = 0; i < CAPES.length; i++) {
            String cape = CAPES[i];
            int x = left + 14 + i * 90;
            g.fill(x, top + 40, x + 82, top + 180, 0xFF1C2133);
            if (!cape.equals("none")) {
                Identifier texture = Identifier.fromNamespaceAndPath("novaclient", "textures/cape/" + cape + ".png");
                g.blit(RenderPipelines.GUI_TEXTURED, texture, x + 16, top + 50, 1f, 1f, 50, 80, 10, 16, 64, 32);
            }
            g.drawCenteredString(font, cape.toUpperCase(), x + 41, top + 142, 0xFFFFFFFF);
            boolean on = NovaClient.config.cape.equals(cape);
            button(g, mx, my, x + 4, top + 158, 74, 16, on ? "EQUIPPED" : "EQUIP", on ? 0xFF2E9E5B : 0xFF333A52,
                    () -> NovaClient.config.cape = cape);
        }
    }

    private void settings(GuiGraphics g, int mx, int my) {
        Options o = minecraft.options;
        int x = left + 100, dark = 0xFF252B3D;
        option(g, mx, my, top + 44, "Toggle sprint", o.toggleSprint());
        option(g, mx, my, top + 66, "Toggle sneak", o.toggleCrouch());
        button(g, mx, my, x, top + 96, 180, 18, "Apply FPS preset", dark, this::applyPreset);
        button(g, mx, my, x, top + 118, 180, 18, "Restore video settings", dark, this::restore);
        button(g, mx, my, x, top + 140, 180, 18, "Run 60s benchmark", dark, () -> {
            minecraft.setScreen(null);
            NovaClient.benchmark.begin();
        });
    }

    private void option(GuiGraphics g, int mx, int my, int y, String label, OptionInstance<Boolean> option) {
        button(g, mx, my, left + 100, y, 180, 18, label + (option.get() ? ": ON" : ": OFF"), 0xFF252B3D, () -> {
            option.set(!option.get());
            minecraft.options.save();
        });
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        if (minecraft.level == null) renderPanorama(g, delta);
        g.fill(0, 0, width, height, 0x90000000);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        hits.clear();
        search.visible = tab.equals("MODS") && selected == null;
        g.fill(left, top, left + W, top + H, 0xF0101320);
        g.fill(left, top, left + W, top + 2, 0xFF3B7BE0);
        g.blit(RenderPipelines.GUI_TEXTURED, HomeScreen.LOGO, left + 8, top + 5, 0f, 0f, 18, 18, 18, 18);
        g.drawString(font, "WATCH?", left + 30, top + 10, 0xFFFFFFFF);
        for (int i = 0; i < 3; i++) {
            String name = TABS[i];
            button(g, mouseX, mouseY, left + 100 + i * 76, top + 7, 72, 16, name, tab.equals(name) ? 0xFF3B7BE0 : 0xFF252B3D, () -> {
                tab = name;
                selected = null;
            });
        }
        button(g, mouseX, mouseY, left + W - 22, top + 7, 16, 16, "X", 0xFF252B3D, this::onClose);
        if (tab.equals("SETTINGS")) settings(g, mouseX, mouseY);
        else if (tab.equals("COSMETICS")) cosmetics(g, mouseX, mouseY);
        else if (selected != null) options(g, mouseX, mouseY);
        else mods(g, mouseX, mouseY);
        if (minecraft.level != null)
            button(g, mouseX, mouseY, left + 10, top + H - 22, 76, 16, "EDIT HUD", 0xFF3B7BE0, () -> minecraft.setScreen(new HudEditor()));
        super.render(g, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (Hit h : hits) {
            if (event.x() >= h.x && event.x() < h.x + h.w && event.y() >= h.y && event.y() < h.y + h.h) {
                h.action.run();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        scroll -= (int) Math.signum(scrollY);
        return true;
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
