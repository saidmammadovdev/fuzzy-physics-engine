package dev.fuzzyphysics.metrics;

/** Bir catch-up əməliyyatının nəticəsi. Toplamaq üçün {@link #plus} istifadə olunur. */
public record CatchUpReport(long elapsedSeconds, int smelted, int fuelUsed, int cropStages, int eggs, int animalsAged) {

    public static final CatchUpReport EMPTY = new CatchUpReport(0, 0, 0, 0, 0, 0);

    public CatchUpReport plus(CatchUpReport o) {
        return new CatchUpReport(Math.max(elapsedSeconds, o.elapsedSeconds), smelted + o.smelted,
                fuelUsed + o.fuelUsed, cropStages + o.cropStages, eggs + o.eggs, animalsAged + o.animalsAged);
    }

    public boolean producedNothing() {
        return smelted + fuelUsed + cropStages + eggs + animalsAged == 0;
    }
}
