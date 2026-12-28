package dev.nova;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

final class HomeScreen extends Screen {
    HomeScreen() { super(Component.literal("NOVA Client")); }

    @Override
    protected void init() {
        button("Singleplayer", 0, () -> minecraft.setScreen(new SelectWorldScreen(this)));
        button("Multiplayer", 1, () -> minecraft.setScreen(new JoinMultiplayerScreen(this)));
        button("Settings", 2, () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));
        button("NOVA Mods", 3, () -> minecraft.setScreen(new MenuScreen()));
        button("Quit", 4, () -> minecraft.stop());
    }

    private void button(String label, int i, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run())
                .bounds(width / 2 - 90, height / 2 - 40 + i * 24, 180, 20).build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fillGradient(0, 0, width, height, 0xFF151A35, 0xFF07080F);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, "N O V A   C L I E N T", width / 2, height / 2 - 70, 0xFF7C9CFF);
        g.drawString(font, "NOVA 0.3.0  |  Minecraft 1.21.11", 6, height - 14, 0xFF8890A0);
        g.drawString(font, minecraft.getUser().getName(), 6, 6, 0xFFFFFFFF);
    }

    @Override
    public boolean shouldCloseOnEsc() { return false; }
}
