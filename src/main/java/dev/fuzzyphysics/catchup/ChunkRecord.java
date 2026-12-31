package dev.fuzzyphysics.catchup;

/**
 * Chunk-ın PDC-də saxlanılan qeydi.
 *
 * @param timestamp son yenilənmə vaxtı ({@code System.currentTimeMillis()})
 * @param sealed    {@code true} yalnız chunk bağlananda yazılır. Catch-up onu dərhal {@code false} edir,
 *                  ona görə eyni vaxt aralığı ikinci dəfə hesablana bilməz (dublikat qoruması).
 * @param furnaces  aktiv sobaların {@link BlockIndex} mövqeləri
 * @param crops     yetişməmiş bitkilərin {@link BlockIndex} mövqeləri
 */
public record ChunkRecord(long timestamp, boolean sealed, int[] furnaces, int[] crops) {

    private static final int[] NONE = {};

    static ChunkRecord consumed(long now) {
        return new ChunkRecord(now, false, NONE, NONE);
    }

    boolean hasWork() {
        return furnaces.length + crops.length > 0;
    }
}
