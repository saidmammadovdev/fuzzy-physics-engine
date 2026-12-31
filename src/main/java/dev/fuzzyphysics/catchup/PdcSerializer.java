package dev.fuzzyphysics.catchup;

import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataHolder;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/** Chunk və heyvan qeydlərini PersistentDataContainer-ə yazıb-oxuyur. */
final class PdcSerializer {

    private static final int[] NONE = {};

    private final NamespacedKey timestamp;
    private final NamespacedKey sealed;
    private final NamespacedKey furnaces;
    private final NamespacedKey crops;
    private final NamespacedKey animal;

    PdcSerializer(Plugin plugin) {
        timestamp = new NamespacedKey(plugin, "timestamp");
        sealed = new NamespacedKey(plugin, "sealed");
        furnaces = new NamespacedKey(plugin, "furnaces");
        crops = new NamespacedKey(plugin, "crops");
        animal = new NamespacedKey(plugin, "unloaded_at");
    }

    void write(PersistentDataHolder chunk, ChunkRecord record) {
        PersistentDataContainer pdc = chunk.getPersistentDataContainer();
        pdc.set(timestamp, PersistentDataType.LONG, record.timestamp());
        pdc.set(sealed, PersistentDataType.BOOLEAN, record.sealed());
        writeArray(pdc, furnaces, record.furnaces());
        writeArray(pdc, crops, record.crops());
    }

    /** @return qeyd yoxdursa {@code null} */
    ChunkRecord read(PersistentDataHolder chunk) {
        PersistentDataContainer pdc = chunk.getPersistentDataContainer();
        Long time = pdc.get(timestamp, PersistentDataType.LONG);
        if (time == null) return null;
        return new ChunkRecord(time,
                pdc.getOrDefault(sealed, PersistentDataType.BOOLEAN, false),
                pdc.getOrDefault(furnaces, PersistentDataType.INTEGER_ARRAY, NONE),
                pdc.getOrDefault(crops, PersistentDataType.INTEGER_ARRAY, NONE));
    }

    /** Mövcud möhür (növbədə gözləyərkən yenidən bağlanıb) qorunur, əks halda keçən vaxt itərdi. */
    void sealAnimal(PersistentDataHolder entity, long now) {
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        if (!pdc.has(animal, PersistentDataType.LONG)) pdc.set(animal, PersistentDataType.LONG, now);
    }

    /** Möhürü oxuyur və elə həmin anda silir. @return möhür yoxdursa {@code null} */
    Long consumeAnimal(PersistentDataHolder entity) {
        PersistentDataContainer pdc = entity.getPersistentDataContainer();
        Long time = pdc.get(animal, PersistentDataType.LONG);
        if (time != null) pdc.remove(animal);
        return time;
    }

    private static void writeArray(PersistentDataContainer pdc, NamespacedKey key, int[] values) {
        if (values.length == 0) pdc.remove(key);
        else pdc.set(key, PersistentDataType.INTEGER_ARRAY, values);
    }
}
