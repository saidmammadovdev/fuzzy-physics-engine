package dev.fuzzyphysics.catchup;

/** Bitki böyüməsi və toyuq yumurtlamasının qapalı düsturları. */
public final class GrowthMath {

    private static final double BLOCKS_PER_SECTION = 4096.0;
    /** Vanilla-da yumurtalar arası fasilə 6000..11999 tick arası təsadüfidir. */
    private static final long EGG_INTERVAL = 9_000;

    private GrowthMath() {}

    public record Eggs(int laid, int nextIn) {}

    /**
     * Gözlənilən böyümə mərhələsi: {@code λ = Δt · randomTickSpeed / 4096 · chance}.
     * Kəsr hissə {@code roll ∈ [0,1)} ilə yuvarlaqlaşdırılır ki, orta qiymət düzgün qalsın.
     */
    public static int stages(long elapsedTicks, int randomTickSpeed, double chance, int remaining, double roll) {
        double expected = elapsedTicks * (randomTickSpeed / BLOCKS_PER_SECTION) * chance;
        return (int) Math.min(remaining, Math.floor(expected + roll));
    }

    /** Vanilla: hər random tick-də böyümə şansı {@code 1 / (floor(25 / speed) + 1)}. */
    public static double cropChance(double growthSpeed) {
        return 1.0 / (Math.floor(25.0 / growthSpeed) + 1.0);
    }

    public static Eggs eggs(long elapsedTicks, int firstIn, int limit) {
        if (elapsedTicks < firstIn) return new Eggs(0, (int) (firstIn - elapsedTicks));
        long since = elapsedTicks - firstIn;
        long laid = 1 + since / EGG_INTERVAL;
        return new Eggs((int) Math.min(limit, laid), (int) (EGG_INTERVAL - since % EGG_INTERVAL));
    }

    /** Yaş 0-a doğru gedir: mənfi = bala, müsbət = cütləşmə fasiləsi. */
    public static int age(int age, long elapsedTicks) {
        return age < 0 ? (int) Math.min(0, age + elapsedTicks) : (int) Math.max(0, age - elapsedTicks);
    }
}
