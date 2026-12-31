package dev.fuzzyphysics.attention;

/** Diqqət balına uyğun simulyasiya zonası. */
public enum Zone {
    SHARP, FUZZY, DORMANT;

    public static Zone of(double w) {
        if (w >= 1.0) return SHARP;
        return w > 0.0 ? FUZZY : DORMANT;
    }
}
