package com.myhud;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.ArrayList;
import java.util.List;

/** Настройки хранятся в config/myhud-client.toml */
public class Config {
    public static final ForgeConfigSpec SPEC;

    public record Toggle(String name, ForgeConfigSpec.BooleanValue value) {}

    public static final List<Toggle> TOGGLES = new ArrayList<>();

    public static final ForgeConfigSpec.BooleanValue HUD, SPEED, LIGHT, ARMOR, SATURATION_BAR,
            HUNGER_TIME, REGEN, COORDS, BIOME, FPS_PING, TIME, EFFECTS, ARROWS, DEATH_POINT,
            WARNINGS, KMH;

    public static final ForgeConfigSpec.IntValue SCALE, BACKGROUND, COLOR;
    public static final ForgeConfigSpec.DoubleValue TEXT_X, TEXT_Y, ARMOR_X, ARMOR_Y, BAR_X, BAR_Y;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        HUD = b.define("hud", true);
        SPEED = toggle(b, "speed", "Скорость", true);
        KMH = toggle(b, "kmh", "Скорость в км/ч", false);
        LIGHT = toggle(b, "light", "Свет", true);
        ARMOR = toggle(b, "armor", "Прочность брони", true);
        SATURATION_BAR = toggle(b, "saturationBar", "Полоска насыщения", true);
        HUNGER_TIME = toggle(b, "hungerTime", "Таймер голода", true);
        REGEN = toggle(b, "regen", "Регенерация", true);
        COORDS = toggle(b, "coords", "Координаты", true);
        BIOME = toggle(b, "biome", "Биом", true);
        FPS_PING = toggle(b, "fpsPing", "FPS и пинг", true);
        TIME = toggle(b, "time", "Время", true);
        EFFECTS = toggle(b, "effects", "Таймеры эффектов", true);
        ARROWS = toggle(b, "arrows", "Счётчик стрел", true);
        DEATH_POINT = toggle(b, "deathPoint", "Точка смерти", true);
        WARNINGS = toggle(b, "warnings", "Сигнал о поломке", true);

        SCALE = b.comment("Размер в процентах").defineInRange("scale", 100, 50, 200);
        BACKGROUND = b.comment("Непрозрачность фона, %").defineInRange("background", 40, 0, 100);
        COLOR = b.comment("Номер цвета текста").defineInRange("color", 0, 0, 5);

        // Позиции: доля от размера экрана. -1 у полоски = над шкалой голода
        TEXT_X = b.defineInRange("textX", 0.01, 0.0, 1.0);
        TEXT_Y = b.defineInRange("textY", 0.02, 0.0, 1.0);
        ARMOR_X = b.defineInRange("armorX", 0.85, 0.0, 1.0);
        ARMOR_Y = b.defineInRange("armorY", 0.45, 0.0, 1.0);
        BAR_X = b.defineInRange("barX", -1.0, -1.0, 1.0);
        BAR_Y = b.defineInRange("barY", -1.0, -1.0, 1.0);
        SPEC = b.build();
    }

    private static ForgeConfigSpec.BooleanValue toggle(ForgeConfigSpec.Builder b, String key,
                                                       String name, boolean def) {
        ForgeConfigSpec.BooleanValue v = b.comment(name).define(key, def);
        TOGGLES.add(new Toggle(name, v));
        return v;
    }
}
