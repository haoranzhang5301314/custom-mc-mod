package com.haoran.custommcmod.config;

import com.haoran.custommcmod.CustomMcMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * User-editable Boss balance settings stored in config/custommcmod.properties.
 * Every setting has a documented default and is clamped to a safe range on load.
 */
public final class ModConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("custommcmod.properties");
    private static final Properties VALUES = new Properties();

    public static double bossHealth = 320.0;
    public static double bossMeleeDamage = 12.0;
    public static double bossMovementSpeed = 0.28;
    public static double bossFollowRange = 48.0;
    public static double bossKnockbackResistance = 0.85;
    public static int bossExperienceReward = 80;
    public static double meleeGoalSpeed = 1.05;
    public static double lookAtPlayerRange = 24.0;

    public static double phaseTwoHealthThreshold = 0.66;
    public static double phaseThreeHealthThreshold = 0.33;
    public static double phaseTwoMeleeDamageMultiplier = 1.30;
    public static double phaseThreeMeleeDamageMultiplier = 1.65;
    public static double phaseTwoMovementSpeedMultiplier = 1.15;
    public static double phaseThreeMovementSpeedMultiplier = 1.30;
    public static double phaseTransitionHealPercent = 0.04;
    public static double phaseTransitionHealCap = 18.0;
    public static int phaseTransitionPulseDelayTicks = 30;

    public static double phaseTwoPulseRadius = 6.0;
    public static double phaseThreePulseRadius = 8.0;
    public static double phaseTwoPulseDamage = 8.0;
    public static double phaseThreePulseDamage = 12.0;
    public static int phaseTwoPulseCooldown = 160;
    public static int phaseThreePulseCooldown = 100;

    // M5 altar settings; cooldowns are measured in server ticks.
    public static boolean altarEnabled = true;
    public static int altarCooldownSeconds = 180;
    public static int altarInteractionThrottleTicks = 10;
    public static int altarBossCheckRadius = 64;
    public static int altarMaxNearbyBosses = 1;
    public static boolean altarRequireIngredients = true;
    public static int altarIngredientCount = 1;

    private ModConfig() {}

    /**
     * Loads values, applies numeric and cross-field validation, then writes a
     * documented canonical file so new and missing settings receive defaults.
     */
    public static boolean load() {
        try {
            Files.createDirectories(FILE.getParent());
            boolean createFile = !Files.exists(FILE);
            boolean malformedProperties = false;

            VALUES.clear();
            if (!createFile) {
                try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
                    try {
                        VALUES.load(reader);
                    } catch (IllegalArgumentException exception) {
                        CustomMcMod.LOGGER.error(
                                "配置文件包含非法 Unicode 转义，所有配置已回退为默认值", exception);
                        VALUES.clear();
                        malformedProperties = true;
                    }
                }
            }

            bossHealth = number("boss_health", 320.0, 40.0, 2000.0);
            bossMeleeDamage = number("boss_melee_damage", 12.0, 1.0, 80.0);
            bossMovementSpeed = number("boss_movement_speed", 0.28, 0.05, 1.0);
            bossFollowRange = number("boss_follow_range", 48.0, 8.0, 128.0);
            bossKnockbackResistance = number("boss_knockback_resistance", 0.85, 0.0, 1.0);
            bossExperienceReward = integer("boss_experience_reward", 80, 0, 1000);
            meleeGoalSpeed = number("melee_goal_speed", 1.05, 0.1, 3.0);
            lookAtPlayerRange = number("look_at_player_range", 24.0, 4.0, 64.0);

            phaseTwoHealthThreshold = number("phase_two_health_threshold", 0.66, 0.35, 0.95);
            phaseThreeHealthThreshold = number("phase_three_health_threshold", 0.33, 0.05, 0.65);
            if (phaseThreeHealthThreshold >= phaseTwoHealthThreshold) {
                double requested = phaseThreeHealthThreshold;
                phaseThreeHealthThreshold = phaseTwoHealthThreshold - 0.01;
                CustomMcMod.LOGGER.warn(
                        "配置 phase_three_health_threshold={} 与阶段二阈值冲突，已调整为 {}（必须低于阶段二阈值）",
                        requested, phaseThreeHealthThreshold);
            }

            phaseTwoMeleeDamageMultiplier = number("phase_two_melee_damage_multiplier", 1.30, 0.1, 5.0);
            phaseThreeMeleeDamageMultiplier = number("phase_three_melee_damage_multiplier", 1.65, 0.1, 5.0);
            phaseTwoMovementSpeedMultiplier = number("phase_two_movement_speed_multiplier", 1.15, 0.1, 5.0);
            phaseThreeMovementSpeedMultiplier = number("phase_three_movement_speed_multiplier", 1.30, 0.1, 5.0);
            phaseTransitionHealPercent = number("phase_transition_heal_percent", 0.04, 0.0, 0.25);
            phaseTransitionHealCap = number("phase_transition_heal_cap", 18.0, 0.0, 200.0);
            phaseTransitionPulseDelayTicks = integer("phase_transition_pulse_delay_ticks", 30, 0, 200);

            phaseTwoPulseRadius = number("phase_two_pulse_radius", 6.0, 1.0, 32.0);
            phaseThreePulseRadius = number("phase_three_pulse_radius", 8.0, 1.0, 32.0);
            phaseTwoPulseDamage = number("phase_two_pulse_damage", 8.0, 0.0, 60.0);
            phaseThreePulseDamage = number("phase_three_pulse_damage", 12.0, 0.0, 80.0);
            phaseTwoPulseCooldown = integer("phase_two_pulse_cooldown", 160, 20, 1200);
            phaseThreePulseCooldown = integer("phase_three_pulse_cooldown", 100, 20, 1200);

            altarEnabled = bool("altar_enabled", true);
            altarCooldownSeconds = integer("altar_cooldown_seconds", 180, 1, 86400);
            altarInteractionThrottleTicks = integer("altar_interaction_throttle_ticks", 10, 0, 100);
            altarBossCheckRadius = integer("altar_boss_check_radius", 64, 1, 128);
            altarMaxNearbyBosses = integer("altar_max_nearby_bosses", 1, 1, 16);
            altarRequireIngredients = bool("altar_require_ingredients", true);
            altarIngredientCount = integer("altar_ingredient_count", 1, 1, 64);

            writeConfigFile();
            if (createFile) {
                CustomMcMod.LOGGER.info("已生成狂徒魔酋长默认配置文件：{}", FILE);
            }
            if (malformedProperties) {
                CustomMcMod.LOGGER.warn("检测到配置文件格式错误，已使用默认值重写配置文件");
            } else {
                CustomMcMod.LOGGER.info("狂徒魔酋长配置已加载并完成范围校验");
            }
            return !malformedProperties;
        } catch (IOException exception) {
            CustomMcMod.LOGGER.error("无法读取或写入狂徒魔酋长配置文件", exception);
            return false;
        }
    }

    private static double number(String key, double fallback, double min, double max) {
        String raw = VALUES.getProperty(key);
        if (raw == null) {
            return fallback;
        }

        try {
            double parsed = Double.parseDouble(raw.trim());
            if (!Double.isFinite(parsed)) {
                CustomMcMod.LOGGER.warn("配置 {}={} 不是有限数值，已回退默认值 {}", key, raw, fallback);
                return fallback;
            }

            double clamped = Math.max(min, Math.min(max, parsed));
            if (Double.compare(parsed, clamped) != 0) {
                CustomMcMod.LOGGER.warn("配置 {}={} 超出范围 [{}, {}]，已钳制为 {}", key, raw, min, max, clamped);
            }
            return clamped;
        } catch (NumberFormatException exception) {
            CustomMcMod.LOGGER.warn("配置 {}={} 不是有效数值，已回退默认值 {}", key, raw, fallback);
            return fallback;
        }
    }

    private static boolean bool(String key, boolean fallback) {
        String raw = VALUES.getProperty(key);
        if (raw == null) {
            return fallback;
        }
        if ("true".equalsIgnoreCase(raw.trim())) {
            return true;
        }
        if ("false".equalsIgnoreCase(raw.trim())) {
            return false;
        }
        CustomMcMod.LOGGER.warn("配置 {}={} 不是有效布尔值，已回退默认值 {}", key, raw, fallback);
        return fallback;
    }

    private static int integer(String key, int fallback, int min, int max) {
        String raw = VALUES.getProperty(key);
        if (raw == null) {
            return fallback;
        }

        try {
            int parsed = Integer.parseInt(raw.trim());
            int clamped = Math.max(min, Math.min(max, parsed));
            if (parsed != clamped) {
                CustomMcMod.LOGGER.warn("配置 {}={} 超出范围 [{}, {}]，已钳制为 {}", key, raw, min, max, clamped);
            }
            return clamped;
        } catch (NumberFormatException exception) {
            CustomMcMod.LOGGER.warn("配置 {}={} 不是有效整数，已回退默认值 {}", key, raw, fallback);
            return fallback;
        }
    }

    /** Writes all supported settings and their ranges so the file is self-documenting. */
    private static void writeConfigFile() throws IOException {
        StringBuilder output = new StringBuilder(2400);
        output.append("# 自制MC模组 - 狂徒魔酋长配置\n")
                .append("# 修改数值后执行 /custommcmod reload；范围外的数值会自动钳制并写回文件。\n\n")
                .append("# Boss 基础属性\n");
        add(output, "Boss 最大生命值", "boss_health", bossHealth, "40..2000");
        add(output, "Boss 基础近战伤害", "boss_melee_damage", bossMeleeDamage, "1..80");
        add(output, "Boss 基础移动速度", "boss_movement_speed", bossMovementSpeed, "0.05..1.0");
        add(output, "Boss 仇恨追踪范围", "boss_follow_range", bossFollowRange, "8..128");
        add(output, "Boss 抗击退比例", "boss_knockback_resistance", bossKnockbackResistance, "0..1");
        add(output, "Boss 击败后经验值", "boss_experience_reward", bossExperienceReward, "0..1000");
        add(output, "近战寻路速度倍率", "melee_goal_speed", meleeGoalSpeed, "0.1..3.0");
        add(output, "注视玩家范围", "look_at_player_range", lookAtPlayerRange, "4..64");

        output.append("# 阶段控制与强化\n");
        add(output, "阶段二生命比例阈值", "phase_two_health_threshold", phaseTwoHealthThreshold, "0.35..0.95");
        add(output, "阶段三生命比例阈值（必须低于阶段二）", "phase_three_health_threshold", phaseThreeHealthThreshold, "0.05..0.65 且低于阶段二");
        add(output, "阶段二近战伤害倍率", "phase_two_melee_damage_multiplier", phaseTwoMeleeDamageMultiplier, "0.1..5.0");
        add(output, "阶段三近战伤害倍率", "phase_three_melee_damage_multiplier", phaseThreeMeleeDamageMultiplier, "0.1..5.0");
        add(output, "阶段二移动速度倍率", "phase_two_movement_speed_multiplier", phaseTwoMovementSpeedMultiplier, "0.1..5.0");
        add(output, "阶段三移动速度倍率", "phase_three_movement_speed_multiplier", phaseThreeMovementSpeedMultiplier, "0.1..5.0");
        add(output, "阶段转换回血比例", "phase_transition_heal_percent", phaseTransitionHealPercent, "0..0.25");
        add(output, "阶段转换单次回血上限", "phase_transition_heal_cap", phaseTransitionHealCap, "0..200");
        add(output, "阶段转换后脉冲初始等待 tick", "phase_transition_pulse_delay_ticks", phaseTransitionPulseDelayTicks, "0..200");

        output.append("# 阶段脉冲\n");
        add(output, "阶段二脉冲半径", "phase_two_pulse_radius", phaseTwoPulseRadius, "1..32");
        add(output, "阶段三脉冲半径", "phase_three_pulse_radius", phaseThreePulseRadius, "1..32");
        add(output, "阶段二脉冲伤害", "phase_two_pulse_damage", phaseTwoPulseDamage, "0..60");
        add(output, "阶段三脉冲伤害", "phase_three_pulse_damage", phaseThreePulseDamage, "0..80");
        add(output, "阶段二脉冲冷却 tick", "phase_two_pulse_cooldown", phaseTwoPulseCooldown, "20..1200");
        add(output, "阶段三脉冲冷却 tick", "phase_three_pulse_cooldown", phaseThreePulseCooldown, "20..1200");

        output.append("# M5 召唤祭坛\n");
        add(output, "是否启用召唤祭坛", "altar_enabled", altarEnabled, "true/false");
        add(output, "召唤冷却秒数", "altar_cooldown_seconds", altarCooldownSeconds, "1..86400");
        add(output, "祭坛交互防刷间隔 tick（0 表示关闭）", "altar_interaction_throttle_ticks", altarInteractionThrottleTicks, "0..100");
        add(output, "附近 Boss 检查半径（格）", "altar_boss_check_radius", altarBossCheckRadius, "1..128");
        add(output, "附近允许存活的 Boss 数量上限", "altar_max_nearby_bosses", altarMaxNearbyBosses, "1..16");
        add(output, "是否要求猩红仪式核心", "altar_require_ingredients", altarRequireIngredients, "true/false");
        add(output, "每次召唤消耗猩红仪式核心数量", "altar_ingredient_count", altarIngredientCount, "1..64");

        Files.writeString(FILE, output.toString(), StandardCharsets.UTF_8);
    }

    private static void add(StringBuilder output, String description, String key, Object value, String range) {
        output.append("# ").append(description).append("（范围：").append(range).append("）\n")
                .append(key).append('=').append(value).append("\n\n");
    }
}
