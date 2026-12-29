package com.myhud.client;

import com.myhud.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.Vec3;

/** Всё, что считается раз в тик (20 раз в секунду). */
public class HudData {
    private static final int WINDOW = 1200; // среднее за 60 секунд

    public static double speed, verticalSpeed;
    public static int food;
    public static float saturation, exhaustion;
    public static boolean exact;          // true в одиночной игре
    public static boolean naturalRegen = true;
    public static String deathPoint;

    private static final double[] spent = new double[WINDOW];
    private static int index, samples;
    private static double spentSum, lastReserve = Double.NaN;
    private static Vec3 lastPos;
    private static LocalPlayer lastPlayer;
    private static int warnCooldown;

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) {
            reset();
            lastPlayer = null;
            deathPoint = null;
            return;
        }
        if (mc.isPaused()) return;
        if (p != lastPlayer) { // возрождение или смена измерения
            reset();
            lastPlayer = p;
        }

        Vec3 pos = p.position();
        if (lastPos != null) {
            Vec3 d = pos.subtract(lastPos);
            double h = Math.sqrt(d.x * d.x + d.z * d.z) * 20;
            if (h < 500) { // телепортацию не считаем
                speed = speed * 0.7 + h * 0.3;
                verticalSpeed = verticalSpeed * 0.7 + d.y * 20 * 0.3;
            }
        }
        lastPos = pos;

        readFood(mc, p);
        trackHunger(p);

        if (p.isDeadOrDying()) {
            BlockPos b = p.blockPosition();
            deathPoint = b.getX() + " " + b.getY() + " " + b.getZ() + " ("
                    + mc.level.dimension().location().getPath() + ")";
        }
        warnLowDurability(p);
    }

    private static void readFood(Minecraft mc, LocalPlayer p) {
        MinecraftServer server = mc.getSingleplayerServer();
        ServerPlayer sp = server == null ? null : server.getPlayerList().getPlayer(p.getUUID());
        exact = sp != null;
        FoodData data = exact ? sp.getFoodData() : p.getFoodData();
        food = data.getFoodLevel();
        saturation = data.getSaturationLevel();
        if (exact) {
            CompoundTag tag = new CompoundTag();
            data.addAdditionalSaveData(tag);
            exhaustion = tag.getFloat("foodExhaustionLevel");
            naturalRegen = server.getGameRules().getBoolean(GameRules.RULE_NATURAL_REGENERATION);
        } else {
            exhaustion = 0; // сервер не присылает это значение
            naturalRegen = true;
        }
    }

    private static void trackHunger(LocalPlayer p) {
        // "запас" в единицах истощения: уменьшается по мере траты сил
        double reserve = (food + saturation) * 4.0 - exhaustion;
        double used = Double.isNaN(lastReserve) ? 0 : lastReserve - reserve;
        lastReserve = reserve;
        if (used < 0 || used > 8 || p.isCreative() || p.isSpectator()) used = 0;
        spentSum += used - spent[index];
        spent[index] = used;
        index = (index + 1) % WINDOW;
        if (samples < WINDOW) samples++;
    }

    /** Секунд до потери points единиц голода при текущем темпе; -1 = неизвестно. */
    public static double secondsUntilFoodLoss(int points) {
        double perSecond = samples == 0 ? 0 : spentSum / samples * 20;
        if (perSecond < 0.001 || points <= 0) return -1;
        double need = Math.ceil(saturation) * 4 + points * 4 - exhaustion;
        return Math.max(0, need) / perSecond;
    }

    /** Здоровья в секунду (без учёта того, ранен ли игрок). */
    public static double regenPerSecond(LocalPlayer p) {
        double hps = 0;
        if (naturalRegen) {
            if (saturation > 0 && food >= 20) hps = Math.min(saturation, 6f) / 6.0 * 2;
            else if (food >= 18) hps = 0.25;
        }
        MobEffectInstance regen = p.getEffect(MobEffects.REGENERATION);
        if (regen != null) {
            int interval = Math.max(1, 50 >> regen.getAmplifier());
            hps += 20.0 / interval;
        }
        return hps;
    }

    private static void warnLowDurability(LocalPlayer p) {
        if (warnCooldown > 0) warnCooldown--;
        if (!Config.WARNINGS.get() || warnCooldown > 0) return;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack s = p.getItemBySlot(slot);
            if (s.isDamageableItem()
                    && s.getMaxDamage() - s.getDamageValue() <= s.getMaxDamage() * 0.1) {
                p.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 0.6f, 0.7f);
                warnCooldown = 600; // не чаще раза в 30 секунд
                return;
            }
        }
    }

    private static void reset() {
        java.util.Arrays.fill(spent, 0);
        index = samples = 0;
        spentSum = 0;
        lastReserve = Double.NaN;
        lastPos = null;
        speed = verticalSpeed = 0;
    }
}
