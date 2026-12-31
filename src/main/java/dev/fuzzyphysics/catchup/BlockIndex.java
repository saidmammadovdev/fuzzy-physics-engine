package dev.fuzzyphysics.catchup;

/** Chunk daxili blok mövqeyini bir int-ə sıxır: {@code y << 8 | z << 4 | x}. */
public final class BlockIndex {

    private BlockIndex() {}

    public static int pack(int x, int y, int z) {
        return y << 8 | (z & 15) << 4 | (x & 15);
    }

    public static int x(int packed) { return packed & 15; }
    public static int y(int packed) { return packed >> 8; }
    public static int z(int packed) { return packed >> 4 & 15; }
}
