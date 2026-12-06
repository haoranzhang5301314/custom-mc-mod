package com.haoran.custommcmod.config;

import com.haoran.custommcmod.CustomMcMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Simple user-editable balance settings stored in config/custommcmod.properties. */
public final class ModConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("custommcmod.properties");
    private static final Properties VALUES = new Properties();

    public static double bossHealth = 320.0;
    public static double bossMeleeDamage = 12.0;
    public static double phaseTwoPulseDamage = 8.0;
    public static double phaseThreePulseDamage = 12.0;
    public static int phaseTwoPulseCooldown = 160;
    public static int phaseThreePulseCooldown = 100;

    private ModConfig() {}

    public static boolean load() {
        try {
            Files.createDirectories(FILE.getParent());
            // Clear old in-memory keys so removed properties fall back to their defaults.
            VALUES.clear();
            if (Files.exists(FILE)) {
                try (Reader reader = Files.newBufferedReader(FILE)) {
                    VALUES.load(reader);
                }
            }
            bossHealth = number("boss_health", 320.0, 40.0, 2000.0);
            bossMeleeDamage = number("boss_melee_damage", 12.0, 1.0, 80.0);
            phaseTwoPulseDamage = number("phase_two_pulse_damage", 8.0, 0.0, 60.0);
            phaseThreePulseDamage = number("phase_three_pulse_damage", 12.0, 0.0, 80.0);
            phaseTwoPulseCooldown = integer("phase_two_pulse_cooldown", 160, 40, 1200);
            phaseThreePulseCooldown = integer("phase_three_pulse_cooldown", 100, 30, 1200);
            saveDefaults();
            return true;
        } catch (IOException exception) {
            CustomMcMod.LOGGER.error("无法读取狂徒魔酋长配置", exception);
            return false;
        }
    }

    private static double number(String key, double fallback, double min, double max) {
        try {
            return Math.max(min, Math.min(max, Double.parseDouble(VALUES.getProperty(key, Double.toString(fallback)))));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static int integer(String key, int fallback, int min, int max) {
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(VALUES.getProperty(key, Integer.toString(fallback)))));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static void saveDefaults() throws IOException {
        VALUES.setProperty("boss_health", Double.toString(bossHealth));
        VALUES.setProperty("boss_melee_damage", Double.toString(bossMeleeDamage));
        VALUES.setProperty("phase_two_pulse_damage", Double.toString(phaseTwoPulseDamage));
        VALUES.setProperty("phase_three_pulse_damage", Double.toString(phaseThreePulseDamage));
        VALUES.setProperty("phase_two_pulse_cooldown", Integer.toString(phaseTwoPulseCooldown));
        VALUES.setProperty("phase_three_pulse_cooldown", Integer.toString(phaseThreePulseCooldown));
        try (Writer writer = Files.newBufferedWriter(FILE)) {
            VALUES.store(writer, "Custom MC Mod - Mad Tyrant Chief balance");
        }
    }
}
