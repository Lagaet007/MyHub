package com.myhud.client;

import com.myhud.Config;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.ForgeConfigSpec;

/** ЛКМ - текст, ПКМ - броня, СКМ - полоска насыщения, R - сброс. */
public class MoveScreen extends Screen {
    public MoveScreen() {
        super(Component.literal("Перемещение"));
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        move(x, y, button);
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        move(x, y, button);
        return true;
    }

    private void move(double x, double y, int button) {
        if (button == 0) set(Config.TEXT_X, Config.TEXT_Y, x, y);
        else if (button == 1) set(Config.ARMOR_X, Config.ARMOR_Y, x, y);
        else if (button == 2) set(Config.BAR_X, Config.BAR_Y, x, y);
    }

    private void set(ForgeConfigSpec.DoubleValue cx, ForgeConfigSpec.DoubleValue cy, double x, double y) {
        cx.set(Math.max(0, Math.min(1, x / width)));
        cy.set(Math.max(0, Math.min(1, y / height)));
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_R) {
            Config.TEXT_X.set(0.01);
            Config.TEXT_Y.set(0.02);
            Config.ARMOR_X.set(0.85);
            Config.ARMOR_Y.set(0.45);
            Config.BAR_X.set(-1.0);
            Config.BAR_Y.set(-1.0);
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.drawCenteredString(font, "ЛКМ - текст, ПКМ - броня, колёсико (нажать) - насыщение",
                width / 2, height / 2 - 12, 0xFFFFFF);
        g.drawCenteredString(font, "R - сброс, Esc - сохранить", width / 2, height / 2, 0xAAAAAA);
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
