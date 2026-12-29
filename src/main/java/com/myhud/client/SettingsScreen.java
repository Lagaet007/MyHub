package com.myhud.client;

import com.myhud.Config;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SettingsScreen extends Screen {
    public SettingsScreen() {
        super(Component.literal("Настройки My HUD"));
    }

    @Override
    protected void init() {
        int left = width / 2 - 154;
        int i = 0;
        for (Config.Toggle t : Config.TOGGLES) {
            addRenderableWidget(Button.builder(label(t), b -> {
                t.value().set(!t.value().get());
                b.setMessage(label(t));
            }).bounds(left + (i % 2) * 158, 24 + (i / 2) * 18, 150, 16).build());
            i++;
        }
        int y = 24 + ((i + 1) / 2) * 18 + 4;
        cycle(left, y, () -> "Размер: " + Config.SCALE.get() + "%",
                () -> Config.SCALE.set(Config.SCALE.get() >= 200 ? 50 : Config.SCALE.get() + 25));
        cycle(left + 105, y, () -> "Фон: " + Config.BACKGROUND.get() + "%",
                () -> Config.BACKGROUND.set(Config.BACKGROUND.get() >= 100 ? 0
                        : Math.min(100, Config.BACKGROUND.get() + 20)));
        cycle(left + 210, y, () -> "Цвет: " + HudOverlay.COLOR_NAMES[Config.COLOR.get()],
                () -> Config.COLOR.set((Config.COLOR.get() + 1) % HudOverlay.COLORS.length));

        addRenderableWidget(Button.builder(Component.literal("Переместить"),
                        b -> minecraft.setScreen(new MoveScreen()))
                .bounds(left, y + 20, 150, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Готово"), b -> onClose())
                .bounds(left + 158, y + 20, 150, 18).build());
    }

    private void cycle(int x, int y, java.util.function.Supplier<String> text, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text.get()), b -> {
            action.run();
            b.setMessage(Component.literal(text.get()));
        }).bounds(x, y, 98, 16).build());
    }

    private static Component label(Config.Toggle t) {
        return Component.literal(t.name() + ": " + (t.value().get() ? "§aвкл" : "§cвыкл"));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, 10, 0xFFFFFF);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void removed() {
        Config.SPEC.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
