package com.myhud.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.myhud.Config;
import com.myhud.MyHud;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

public class ClientEvents {
    static final KeyMapping SETTINGS = new KeyMapping("key.myhud.settings",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.categories.myhud");
    static final KeyMapping TOGGLE = new KeyMapping("key.myhud.toggle",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.categories.myhud");

    @Mod.EventBusSubscriber(modid = MyHud.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class ModBus {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            event.register(SETTINGS);
            event.register(TOGGLE);
        }

        @SubscribeEvent
        public static void overlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("hud",
                    (gui, graphics, partialTick, width, height) -> HudOverlay.render(graphics, width, height));
        }
    }

    @Mod.EventBusSubscriber(modid = MyHud.ID, value = Dist.CLIENT)
    public static class ForgeBus {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            HudData.tick();
            while (SETTINGS.consumeClick()) {
                Minecraft.getInstance().setScreen(new SettingsScreen());
            }
            while (TOGGLE.consumeClick()) {
                Config.HUD.set(!Config.HUD.get());
                Config.SPEC.save();
            }
        }
    }
}
