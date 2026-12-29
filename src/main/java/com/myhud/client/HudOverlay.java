package com.myhud.client;

import com.myhud.Config;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HudOverlay {
    public static final int[] COLORS = {0xFFFFFF, 0xFFFF55, 0x55FF55, 0x55FFFF, 0xFF77CC, 0xFFAA00};
    public static final String[] COLOR_NAMES = {"белый", "жёлтый", "зелёный", "голубой", "розовый", "оранжевый"};

    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};

    public static void render(GuiGraphics g, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || !Config.HUD.get()
                || mc.options.hideGui || mc.options.renderDebug) return;

        float scale = Config.SCALE.get() / 100f;
        renderText(g, mc, p, width, height, scale);
        if (Config.ARMOR.get()) renderArmor(g, mc, p, width, height, scale);
        if (Config.SATURATION_BAR.get() && !p.isCreative() && !p.isSpectator()) {
            renderSaturation(g, p, width, height, scale);
        }
    }

    private static void renderText(GuiGraphics g, Minecraft mc, LocalPlayer p,
                                   int width, int height, float scale) {
        List<String> lines = lines(mc, p);
        if (lines.isEmpty()) return;
        int w = 0;
        for (String s : lines) w = Math.max(w, mc.font.width(s));
        int h = lines.size() * 10;

        int x = clamp((int) (Config.TEXT_X.get() * width), width - (int) (w * scale));
        int y = clamp((int) (Config.TEXT_Y.get() * height), height - (int) (h * scale));
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        background(g, -2, -2, w + 2, h);
        int color = COLORS[Config.COLOR.get()];
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(mc.font, lines.get(i), 0, i * 10, color);
        }
        g.pose().popPose();
    }

    private static List<String> lines(Minecraft mc, LocalPlayer p) {
        List<String> out = new ArrayList<>();
        Level level = mc.level;
        BlockPos pos = p.blockPosition();

        if (Config.SPEED.get()) {
            double k = Config.KMH.get() ? 3.6 : 1;
            String unit = Config.KMH.get() ? "км/ч" : "бл/с";
            out.add("Скорость: " + num(HudData.speed * k) + " " + unit
                    + " (верт. " + num(HudData.verticalSpeed * k) + ")");
        }
        if (Config.LIGHT.get()) {
            int block = level.getBrightness(LightLayer.BLOCK, pos);
            int sky = level.getBrightness(LightLayer.SKY, pos);
            String warn = block == 0 && level.dimension() == Level.OVERWORLD
                    && (sky < 8 || level.getDayTime() % 24000 > 13000) ? " §c! спавн мобов" : "";
            out.add("Свет: блоки " + block + ", небо " + sky + warn);
        }
        if (Config.HUNGER_TIME.get() && !p.isCreative() && !p.isSpectator()) {
            String mark = HudData.exact ? "" : "≈";
            double next = HudData.secondsUntilFoodLoss(1);
            double noSprint = HudData.secondsUntilFoodLoss(HudData.food - 6);
            out.add("Голод -1: " + (next < 0 ? "пока не тратится" : mark + time(next)));
            if (HudData.food <= 6) out.add("§cБег недоступен, поешьте");
            else if (noSprint >= 0) out.add("Без бега через: " + mark + time(noSprint));
        }
        if (Config.REGEN.get()) {
            double hps = HudData.regenPerSecond(p);
            float missing = p.getMaxHealth() - p.getHealth();
            String s = "Реген: " + String.format(Locale.ROOT, "%.2f", hps) + " HP/с";
            if (missing > 0 && hps > 0) s += " (≈" + time(missing / hps) + " до полного)";
            out.add(s);
        }
        if (Config.COORDS.get()) {
            String dir = switch (p.getDirection()) {
                case NORTH -> "север (-Z)";
                case SOUTH -> "юг (+Z)";
                case WEST -> "запад (-X)";
                case EAST -> "восток (+X)";
                default -> "";
            };
            out.add("XYZ: " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + ", " + dir);
            if (level.dimension() == Level.OVERWORLD) {
                out.add("В Незере: " + Math.floorDiv(pos.getX(), 8) + " " + Math.floorDiv(pos.getZ(), 8));
            } else if (level.dimension() == Level.NETHER) {
                out.add("В обычном мире: " + pos.getX() * 8 + " " + pos.getZ() * 8);
            }
        }
        if (Config.BIOME.get()) {
            level.getBiome(pos).unwrapKey().ifPresent(key -> out.add("Биом: " + Component
                    .translatable(Util.makeDescriptionId("biome", key.location())).getString()));
        }
        if (Config.FPS_PING.get()) {
            PlayerInfo info = mc.getConnection() == null ? null
                    : mc.getConnection().getPlayerInfo(p.getUUID());
            out.add("FPS: " + mc.getFps() + (info == null ? "" : ", пинг: " + info.getLatency() + " мс"));
        }
        if (Config.TIME.get()) {
            long t = level.getDayTime();
            long hours = (t / 1000 + 6) % 24;
            long minutes = (t % 1000) * 60 / 1000;
            LocalTime now = LocalTime.now();
            out.add(String.format(Locale.ROOT, "День %d, %02d:%02d | реальное %02d:%02d",
                    t / 24000 + 1, hours, minutes, now.getHour(), now.getMinute()));
        }
        if (Config.ARROWS.get()) {
            int arrows = 0;
            for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (s.is(ItemTags.ARROWS)) arrows += s.getCount();
            }
            if (arrows > 0) out.add("Стрелы: " + arrows);
        }
        if (Config.EFFECTS.get()) {
            for (MobEffectInstance e : p.getActiveEffects()) {
                String left = e.isInfiniteDuration() ? "∞" : time(e.getDuration() / 20.0);
                out.add(e.getEffect().getDisplayName().getString() + " "
                        + (e.getAmplifier() + 1) + ": " + left);
            }
        }
        if (Config.DEATH_POINT.get() && HudData.deathPoint != null) {
            out.add("Смерть: " + HudData.deathPoint);
        }
        return out;
    }

    private static void renderArmor(GuiGraphics g, Minecraft mc, LocalPlayer p,
                                    int width, int height, float scale) {
        List<ItemStack> items = new ArrayList<>();
        for (EquipmentSlot slot : SLOTS) {
            ItemStack s = p.getItemBySlot(slot);
            if (s.isDamageableItem()) items.add(s);
        }
        if (items.isEmpty()) return;

        int w = 80;
        int h = items.size() * 18;
        int x = clamp((int) (Config.ARMOR_X.get() * width), width - (int) (w * scale));
        int y = clamp((int) (Config.ARMOR_Y.get() * height), height - (int) (h * scale));
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        background(g, -2, -2, w, h);
        for (int i = 0; i < items.size(); i++) {
            ItemStack s = items.get(i);
            int left = s.getMaxDamage() - s.getDamageValue();
            float part = (float) left / s.getMaxDamage();
            int color = part > 0.5f ? 0x55FF55 : part > 0.2f ? 0xFFFF55 : 0xFF5555;
            g.renderItem(s, 0, i * 18);
            g.drawString(mc.font, left + " " + Math.round(part * 100) + "%", 20, i * 18 + 4, color);
        }
        g.pose().popPose();
    }

    private static void renderSaturation(GuiGraphics g, LocalPlayer p,
                                         int width, int height, float scale) {
        boolean attached = Config.BAR_X.get() < 0 || Config.BAR_Y.get() < 0;
        int x = attached ? width / 2 + 10 : clamp((int) (Config.BAR_X.get() * width), width - 81);
        int y = attached ? height - 43 : clamp((int) (Config.BAR_Y.get() * height), height - 3);
        float s = attached ? 1 : scale;

        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(s, s, 1);
        g.fill(0, 0, 81, 3, 0xAA000000);
        int filled = Math.round(81 * Math.min(HudData.saturation, 20) / 20);

        // предпросмотр: сколько даст еда в руке
        ItemStack hand = p.getMainHandItem().isEdible() ? p.getMainHandItem() : p.getOffhandItem();
        FoodProperties food = hand.isEdible() ? hand.getFoodProperties(p) : null;
        if (food != null) {
            int newFood = Math.min(HudData.food + food.getNutrition(), 20);
            float newSat = Math.min(HudData.saturation
                    + food.getNutrition() * food.getSaturationModifier() * 2, newFood);
            g.fill(0, 0, Math.round(81 * newSat / 20), 3, 0x80FFFFFF);
        }
        g.fill(0, 0, filled, 3, 0xFFFFC800);
        g.pose().popPose();
    }

    private static void background(GuiGraphics g, int x1, int y1, int x2, int y2) {
        int alpha = Config.BACKGROUND.get() * 255 / 100;
        if (alpha > 0) g.fill(x1, y1, x2, y2, alpha << 24);
    }

    private static int clamp(int v, int max) {
        return Math.max(0, Math.min(v, max));
    }

    private static String num(double v) {
        return String.format(Locale.ROOT, "%.1f", Math.abs(v) < 0.05 ? 0.0 : v);
    }

    private static String time(double seconds) {
        int s = (int) Math.ceil(seconds);
        return s >= 3600 ? "больше часа" : String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }
}
