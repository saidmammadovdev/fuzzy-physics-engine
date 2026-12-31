package dev.fuzzyphysics.catchup;

import org.bukkit.Chunk;
import org.bukkit.ChunkSnapshot;
import org.bukkit.GameRule;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Farmland;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.IntStream;

/** Bitkiləri chunk bağlananda tapır, açılanda isə keçən vaxta uyğun böyüdür. */
final class CropCatchUp {

    private static final Set<Material> CROPS = EnumSet.of(Material.WHEAT, Material.CARROTS, Material.POTATOES,
            Material.BEETROOTS, Material.MELON_STEM, Material.PUMPKIN_STEM, Material.NETHER_WART);
    private static final double NETHER_WART_CHANCE = 0.1;
    private static final double BEETROOT_FACTOR = 2.0 / 3.0;
    private static final int MIN_LIGHT = 9;

    /** Ucuz ilkin yoxlama üçün: hər bitkinin bütün yetişməmiş halları. */
    private final List<BlockData> immature = CROPS.stream()
            .flatMap(m -> IntStream.range(0, ((Ageable) m.createBlockData()).getMaximumAge())
                    .mapToObj(age -> m.createBlockData(d -> ((Ageable) d).setAge(age))))
            .toList();

    int[] find(Chunk chunk) {
        // Chunk.contains yalnız palitraya baxır; əksər chunk-lar burada, blok skanı olmadan elənir.
        if (immature.stream().noneMatch(chunk::contains)) return new int[0];

        World world = chunk.getWorld();
        ChunkSnapshot snapshot = chunk.getChunkSnapshot(false, false, false);
        List<Integer> found = new ArrayList<>();
        int min = world.getMinHeight();
        for (int section = 0; section < (world.getMaxHeight() - min) >> 4; section++) {
            if (snapshot.isSectionEmpty(section)) continue;
            int baseY = min + (section << 4);
            for (int i = 0; i < 4096; i++) {
                int x = i & 15, z = i >> 4 & 15, y = baseY + (i >> 8);
                if (CROPS.contains(snapshot.getBlockType(x, y, z))) found.add(BlockIndex.pack(x, y, z));
            }
        }
        return found.stream().mapToInt(Integer::intValue).toArray();
    }

    /** @return bitkinin keçdiyi mərhələ sayı */
    int apply(Block block, long elapsedTicks) {
        Material type = block.getType();
        if (!CROPS.contains(type) || !(block.getBlockData() instanceof Ageable crop)) return 0;
        int remaining = crop.getMaximumAge() - crop.getAge();
        if (remaining <= 0) return 0;

        double chance;
        if (type == Material.NETHER_WART) {
            chance = NETHER_WART_CHANCE;
        } else {
            if (Math.max(block.getLightFromSky(), block.getLightFromBlocks()) < MIN_LIGHT) return 0;
            chance = GrowthMath.cropChance(growthSpeed(block, type));
            if (type == Material.BEETROOTS) chance *= BEETROOT_FACTOR;
        }
        Integer speed = block.getWorld().getGameRuleValue(GameRule.RANDOM_TICK_SPEED);
        int stages = GrowthMath.stages(elapsedTicks, speed == null ? 3 : speed, chance, remaining,
                ThreadLocalRandom.current().nextDouble());
        if (stages > 0) {
            crop.setAge(crop.getAge() + stages);
            block.setBlockData(crop, false);
        }
        return stages;
    }

    /**
     * Vanilla böyümə sürəti: altdakı və ətrafdakı 8 farmland-ın nəmliyi, sıx əkinə görə yarıya enmə.
     * Chunk-dan kənar qonşular yüklənmir və nəzərə alınmır — nəticə heç vaxt vanilla-dan sürətli olmur.
     */
    private static double growthSpeed(Block crop, Material type) {
        double speed = 1.0;
        boolean alongX = false, alongZ = false, diagonal = false;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((crop.getX() + dx) >> 4 != crop.getX() >> 4 || (crop.getZ() + dz) >> 4 != crop.getZ() >> 4) continue;
                boolean center = dx == 0 && dz == 0;
                if (crop.getRelative(dx, -1, dz).getBlockData() instanceof Farmland soil) {
                    double bonus = soil.getMoisture() > 0 ? 3.0 : 1.0;
                    speed += center ? bonus : bonus / 4.0;
                }
                if (!center && crop.getRelative(dx, 0, dz).getType() == type) {
                    if (dz == 0) alongX = true;
                    else if (dx == 0) alongZ = true;
                    else diagonal = true;
                }
            }
        }
        return (alongX && alongZ) || diagonal ? speed / 2.0 : speed;
    }
}
