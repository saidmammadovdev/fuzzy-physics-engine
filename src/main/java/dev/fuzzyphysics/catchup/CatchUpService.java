package dev.fuzzyphysics.catchup;

import dev.fuzzyphysics.config.FuzzyConfig;
import dev.fuzzyphysics.metrics.CatchUpReport;
import dev.fuzzyphysics.metrics.EngineMetrics;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockState;
import org.bukkit.block.Furnace;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.List;

/**
 * Chunk bağlananda vəziyyəti möhürləyir, açılanda keçən vaxtı bir dəfəyə hesablayır.
 *
 * <p>Sobanın içindəkilər PDC-yə köçürülmür: onları chunk özü saxlayır. İkinci nüsxə saxlamaq
 * dublikat mənbəyi olardı, ona görə PDC-də yalnız vaxt və mövqelər var.
 */
public final class CatchUpService {

    private static final long MILLIS_PER_TICK = 50;

    private final FuzzyConfig config;
    private final EngineMetrics metrics;
    private final PdcSerializer pdc;
    private final FurnaceCatchUp furnaces = new FurnaceCatchUp();
    private final CropCatchUp crops = new CropCatchUp();
    private final AnimalCatchUp animals;

    /** Eyni anda yüzlərlə chunk açılanda MSPT sıçramasın deyə iş tick büdcəsi ilə görülür. */
    private final Deque<Runnable> queue = new ArrayDeque<>();

    public CatchUpService(Plugin plugin, FuzzyConfig config, EngineMetrics metrics) {
        this.config = config;
        this.metrics = metrics;
        this.pdc = new PdcSerializer(plugin);
        this.animals = new AnimalCatchUp(config.maxEggsPerChicken());
    }

    /** Plugin-dən əvvəl yüklənmiş chunk-lar üçün ChunkLoadEvent gəlmir, onları özümüz götürürük. */
    public void start(Collection<World> worlds) {
        for (World world : worlds) {
            for (Chunk chunk : world.getLoadedChunks()) onLoaded(chunk);
            onEntitiesLoaded(world.getEntities(), world.getName());
        }
    }

    /** Server dayananda ChunkUnloadEvent gəlmir, amma dünya bizdən sonra yazılır. */
    public void stop(Collection<World> worlds) {
        while (!queue.isEmpty()) queue.poll().run();
        for (World world : worlds) {
            for (Chunk chunk : world.getLoadedChunks()) onUnloaded(chunk);
            onEntitiesUnloaded(world.getEntities());
        }
    }

    public void tick() {
        if (queue.isEmpty()) return;
        long deadline = System.nanoTime() + config.budgetNanos();
        do {
            queue.poll().run();
        } while (!queue.isEmpty() && System.nanoTime() < deadline);
    }

    // ---------------------------------------------------------------- bloklar

    void onUnloaded(Chunk chunk) {
        ChunkRecord previous = pdc.read(chunk);
        // Növbədə gözləyərkən bağlanan chunk: möhür hələ istifadə olunmayıb, köhnə vaxt qüvvədə qalır.
        if (previous != null && previous.sealed()) return;

        ChunkRecord record = new ChunkRecord(System.currentTimeMillis(), true, findFurnaces(chunk), crops.find(chunk));
        if (record.hasWork()) pdc.write(chunk, record);
    }

    void onLoaded(Chunk chunk) {
        ChunkRecord record = pdc.read(chunk);
        if (record == null || !record.sealed()) return;
        long loadedAt = System.currentTimeMillis();
        World world = chunk.getWorld();
        int x = chunk.getX(), z = chunk.getZ();
        queue.add(() -> {
            if (world.isChunkLoaded(x, z)) process(world.getChunkAt(x, z), loadedAt);
        });
    }

    private void process(Chunk chunk, long loadedAt) {
        ChunkRecord record = pdc.read(chunk);
        if (record == null || !record.sealed()) return;
        // Əvvəl möhür açılır, sonra məhsul yaranır: arada xəta olsa belə, eyni Δt təkrar verilmir.
        pdc.write(chunk, ChunkRecord.consumed(System.currentTimeMillis()));

        long ticks = elapsedTicks(record.timestamp(), loadedAt);
        if (ticks == 0) return;
        CatchUpReport report = new CatchUpReport(ticks / 20, 0, 0, 0, 0, 0);
        for (int packed : record.furnaces()) {
            report = report.plus(furnaces.apply(
                    chunk.getBlock(BlockIndex.x(packed), BlockIndex.y(packed), BlockIndex.z(packed)), ticks));
        }
        int stages = 0;
        for (int packed : record.crops()) {
            stages += crops.apply(
                    chunk.getBlock(BlockIndex.x(packed), BlockIndex.y(packed), BlockIndex.z(packed)), ticks);
        }
        metrics.recordCatchUp(report.plus(new CatchUpReport(0, 0, 0, stages, 0, 0)),
                chunk.getWorld().getName() + " chunk " + chunk.getX() + "," + chunk.getZ());
    }

    private static int[] findFurnaces(Chunk chunk) {
        List<Integer> found = new ArrayList<>();
        for (BlockState state : chunk.getTileEntities(b -> isFurnace(b.getType()), false)) {
            if (state instanceof Furnace furnace && FurnaceCatchUp.isActive(furnace)) {
                found.add(BlockIndex.pack(state.getX(), state.getY(), state.getZ()));
            }
        }
        return found.stream().mapToInt(Integer::intValue).toArray();
    }

    private static boolean isFurnace(Material type) {
        return type == Material.FURNACE || type == Material.BLAST_FURNACE || type == Material.SMOKER;
    }

    // ---------------------------------------------------------------- heyvanlar

    void onEntitiesUnloaded(Collection<Entity> entities) {
        long now = System.currentTimeMillis();
        for (Entity entity : entities) {
            if (entity instanceof Animals animal && AnimalCatchUp.needsCatchUp(animal)) pdc.sealAnimal(animal, now);
        }
    }

    void onEntitiesLoaded(Collection<Entity> entities, String place) {
        List<Animals> herd = new ArrayList<>();
        for (Entity entity : entities) if (entity instanceof Animals animal) herd.add(animal);
        if (herd.isEmpty()) return;
        long loadedAt = System.currentTimeMillis();
        queue.add(() -> processAnimals(herd, loadedAt, place));
    }

    private void processAnimals(List<Animals> herd, long loadedAt, String place) {
        CatchUpReport report = CatchUpReport.EMPTY;
        for (Animals animal : herd) {
            if (!animal.isValid()) continue;
            Long sealedAt = pdc.consumeAnimal(animal);
            long ticks = sealedAt == null ? 0 : elapsedTicks(sealedAt, loadedAt);
            if (ticks > 0) {
                report = report.plus(new CatchUpReport(ticks / 20, 0, 0, 0, 0, 0)).plus(animals.apply(animal, ticks));
            }
        }
        if (report.elapsedSeconds() > 0) metrics.recordCatchUp(report, place);
    }

    /** Minimumdan qısa və ya mənfi (sistem saatı geri çəkilib) fasilə 0 verir. */
    private long elapsedTicks(long from, long to) {
        long millis = to - from;
        if (millis <= 0 || millis < config.minOfflineMillis()) return 0;
        return Math.min(millis, config.maxOfflineMillis()) / MILLIS_PER_TICK;
    }

}
