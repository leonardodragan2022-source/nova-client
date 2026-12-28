package dev.nova;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag to move, scroll to resize, right-click to reset size. */
final class HudEditor extends Screen {
    private Config.Mod dragging;
    private double grabX, grabY;

    HudEditor() { super(Component.literal("Edit HUD")); }

    private Config.Mod at(double x, double y) {
        Config.Mod found = null;
        for (var e : NovaClient.config.mods.entrySet()) {
            Config.Mod m = e.getValue();
            if (m.on && !e.getKey().equals("Crosshair dot")
                    && x >= m.x - 2 * m.scale && x <= m.x + (m.w + 2) * m.scale
                    && y >= m.y - 2 * m.scale && y <= m.y + (m.h + 2) * m.scale) found = m;
        }
        return found;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {}

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Config.Mod hover = dragging != null ? dragging : at(mouseX, mouseY);
        for (var e : NovaClient.config.mods.entrySet()) {
            Config.Mod m = e.getValue();
            if (!m.on || e.getKey().equals("Crosshair dot")) continue;
            int x1 = (int) (m.x - 3 * m.scale), y1 = (int) (m.y - 3 * m.scale);
            int x2 = (int) (m.x + (m.w + 3) * m.scale), y2 = (int) (m.y + (m.h + 3) * m.scale);
            int c = m == hover ? 0xFF7C9CFF : 0x55FFFFFF;
            g.fill(x1, y1, x2, y1 + 1, c);
            g.fill(x1, y2 - 1, x2, y2, c);
            g.fill(x1, y1, x1 + 1, y2, c);
            g.fill(x2 - 1, y1, x2, y2, c);
        }
        g.drawCenteredString(font, "Drag to move  |  Scroll to resize  |  Esc to save", width / 2, height / 2 - 20, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        Config.Mod m = at(event.x(), event.y());
        if (m == null) return false;
        if (event.button() == 1) m.scale = 1f;
        else {
            dragging = m;
            grabX = event.x() - m.x;
            grabY = event.y() - m.y;
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging == null) return false;
        dragging.x = (int) Math.clamp(event.x() - grabX, 2.0, width - 10.0);
        dragging.y = (int) Math.clamp(event.y() - grabY, 2.0, height - 10.0);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        Config.Mod m = at(x, y);
        if (m != null) m.scale = (float) Math.clamp(m.scale + scrollY * 0.1, 0.5, 3.0);
        return true;
    }

    @Override
    public void onClose() { minecraft.setScreen(new MenuScreen()); }

    @Override
    public void removed() { NovaClient.config.save(); }

    @Override
    public boolean isPauseScreen() { return false; }
}
