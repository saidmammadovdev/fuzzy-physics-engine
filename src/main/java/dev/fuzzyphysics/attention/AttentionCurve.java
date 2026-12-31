package dev.fuzzyphysics.attention;

/**
 * Məsafədən {@code w ∈ [0, 1]} balına keçid funksiyası. Bukkit-dən asılı deyil.
 *
 * <pre>
 *   d ≤ sharp            → 1.0
 *   sharp &lt; d &lt; dormant  → 0.9-dan 0.2-yə smoothstep ilə yumşaq azalma
 *   d ≥ dormant          → 0.0
 * </pre>
 */
public record AttentionCurve(double sharpRadius, double dormantRadius, double wakeRadius) {

    private static final double FUZZY_MAX = 0.9;
    private static final double FUZZY_MIN = 0.2;

    public double score(double distance) {
        if (distance <= sharpRadius) return 1.0;
        if (distance >= dormantRadius) return 0.0;
        double t = (distance - sharpRadius) / (dormantRadius - sharpRadius);
        double smooth = t * t * (3.0 - 2.0 * t);
        return FUZZY_MAX - (FUZZY_MAX - FUZZY_MIN) * smooth;
    }

    /** Obyekt neçə tick-dən bir tam hesablanır: {@code max(1, round((1 - w) * 10))}. */
    public static int skipTicks(double w) {
        return (int) Math.max(1L, Math.round((1.0 - w) * 10.0));
    }

    /** Proqnozun dərhal kəsilib tam fizikaya qayıtmalı olduğu məsafə. */
    public double fullPhysicsRadius() {
        return Math.max(sharpRadius, wakeRadius);
    }
}
