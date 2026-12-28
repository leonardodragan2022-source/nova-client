package dev.nova;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

final class HomeScreen extends Screen {
    static final Identifier LOGO = Identifier.fromNamespaceAndPath("novaclient", "textures/logo.png");
    private record Hit(int x, int y, int w, int h, Runnable action) {}
    private final List<Hit> hits = new ArrayList<>();

    HomeScreen() { super(Component.literal("Watch?")); }

    private void button(GuiGraphics g, int mx, int my, int x, int y, int w, String label, Runnable action) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + 16;
        g.fill(x, y, x + w, y + 16, hover ? 0x70FFFFFF : 0x30FFFFFF);
        g.fill(x, y + 15, x + w, y + 16, hover ? 0xFF8FD8FF : 0x40FFFFFF);
        g.drawCenteredString(font, label, x + w / 2, y + 4, 0xFFFFFFFF);
        hits.add(new Hit(x, y, w, 16, action));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        renderPanorama(g, delta);
        renderBlurredBackground(g);
        g.fill(0, 0, width, height, 0x60050810);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        hits.clear();
        int cx = width / 2, cy = height / 2;
        g.blit(RenderPipelines.GUI_TEXTURED, LOGO, cx - 24, cy - 76, 0f, 0f, 48, 48, 48, 48);
        g.drawCenteredString(font, "W A T C H ?", cx, cy - 22, 0xFFFFFFFF);
        button(g, mouseX, mouseY, cx - 70, cy - 4, 140, "SINGLEPLAYER", () -> minecraft.setScreen(new SelectWorldScreen(this)));
        button(g, mouseX, mouseY, cx - 70, cy + 15, 140, "MULTIPLAYER", () -> minecraft.setScreen(new JoinMultiplayerScreen(this)));
        button(g, mouseX, mouseY, cx - 114, height - 28, 72, "MODS", () -> minecraft.setScreen(MenuScreen.open("MODS")));
        button(g, mouseX, mouseY, cx - 36, height - 28, 72, "COSMETICS", () -> minecraft.setScreen(MenuScreen.open("COSMETICS")));
        button(g, mouseX, mouseY, cx + 42, height - 28, 72, "OPTIONS", () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));
        button(g, mouseX, mouseY, width - 22, 6, 16, "X", () -> minecraft.stop());
        g.drawString(font, minecraft.getUser().getName(), 8, 10, 0xFFFFFFFF);
        g.drawString(font, "Watch? 0.4.0 (1.21.11)", 6, height - 12, 0xFF8890A0);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (Hit h : hits) {
            if (event.x() >= h.x && event.x() < h.x + h.w && event.y() >= h.y && event.y() < h.y + h.h) {
                h.action.run();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
