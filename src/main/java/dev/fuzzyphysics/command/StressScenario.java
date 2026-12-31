package dev.fuzzyphysics.command;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Zombie;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.concurrent.ThreadLocalRandom;

/** Stress-test yükü: verilmiş məsafədə halqa boyunca entity-lər yaradır. */
final class StressScenario {

    static final String TAG = "fuzzy_stress";
    static final int MAX = 5_000;

    enum Kind { ARROWS, ITEMS, MOBS }

    private StressScenario() {}

    /** @return yaradılan entity sayı (yüklənməmiş chunk-lara düşənlər buraxılır) */
    static int spawn(Location center, Kind kind, int count, double distance) {
        World world = center.getWorld();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int spawned = 0;
        for (int i = 0; i < count; i++) {
            double angle = 2 * Math.PI * i / count;
            double x = center.getX() + Math.cos(angle) * distance;
            double z = center.getZ() + Math.sin(angle) * distance;
            if (!world.isChunkLoaded((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4)) continue;
            Location at = new Location(world, x, world.getHighestBlockYAt((int) Math.floor(x), (int) Math.floor(z)) + 1.0, z);
            Entity entity = switch (kind) {
                case ARROWS -> {
                    Vector up = new Vector(random.nextDouble(-0.3, 0.3), 2.5, random.nextDouble(-0.3, 0.3));
                    yield world.spawn(at.add(0, 1, 0), Arrow.class, a -> a.setVelocity(up));
                }
                // Yarıdan böyük yığınlar vanilla-da birləşmir, ona görə say sabit qalır.
                case ITEMS -> world.dropItem(at.add(0, 20, 0), new ItemStack(Material.COBBLESTONE, 33 + i % 32));
                case MOBS -> world.spawn(at, Zombie.class, mob -> mob.setShouldBurnInDay(false));
            };
            entity.setPersistent(false);
            entity.addScoreboardTag(TAG);
            spawned++;
        }
        return spawned;
    }

    static int clear(Iterable<World> worlds) {
        int removed = 0;
        for (World world : worlds) {
            for (Entity entity : world.getEntities()) {
                if (entity.getScoreboardTags().contains(TAG)) {
                    entity.remove();
                    removed++;
                }
            }
        }
        return removed;
    }
}
