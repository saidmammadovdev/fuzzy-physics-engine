package dev.fuzzyphysics.config;

import dev.fuzzyphysics.attention.AttentionCurve;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.EntityType;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Logger;

/** config.yml-in dəyişməz (immutable), yoxlanılmış görüntüsü. */
public record FuzzyConfig(
        boolean inertiaEnabled,
        boolean dormancyEnabled,
        boolean catchUpEnabled,
        AttentionCurve curve,
        int rescoreInterval,
        Set<EntityType> exemptTypes,
        long maxOfflineMillis,
        long minOfflineMillis,
        long budgetNanos,
        int maxEggsPerChicken,
        int autoCalibrateMinutes) {

    public static FuzzyConfig load(FileConfiguration yml, Logger log) {
        double sharp = Math.max(1.0, yml.getDouble("attention.sharp-radius", 32.0));
        double dormant = yml.getDouble("attention.dormant-radius", 80.0);
        if (dormant <= sharp) {
            dormant = sharp + 48.0;
            log.warning("dormant-radius sharp-radius-dan böyük olmalıdır; " + dormant + " istifadə olunur.");
        }
        double wake = Math.max(0.0, yml.getDouble("attention.wake-radius", 10.0));

        Set<EntityType> exempt = EnumSet.noneOf(EntityType.class);
        for (String name : yml.getStringList("dormancy.exempt-types")) {
            try {
                exempt.add(EntityType.valueOf(name.toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException e) {
                log.warning("Naməlum entity tipi: " + name);
            }
        }

        return new FuzzyConfig(
                yml.getBoolean("modules.inertia", true),
                yml.getBoolean("modules.dormancy", true),
                yml.getBoolean("modules.catchup", true),
                new AttentionCurve(sharp, dormant, wake),
                Math.clamp(yml.getInt("attention.rescore-interval-ticks", 10), 1, 100),
                exempt,
                (long) (Math.max(0.0, yml.getDouble("catchup.max-offline-hours", 24.0)) * 3_600_000L),
                (long) (Math.max(0.0, yml.getDouble("catchup.min-offline-seconds", 10.0)) * 1_000L),
                (long) (Math.max(0.1, yml.getDouble("catchup.budget-millis-per-tick", 2.0)) * 1_000_000L),
                Math.max(0, yml.getInt("catchup.max-eggs-per-chicken", 16)),
                Math.max(0, yml.getInt("metrics.auto-calibrate-minutes", 10)));
    }
}
