package dev.fuzzyphysics.catchup;

import org.bukkit.Material;
import org.bukkit.Tag;

import java.util.EnumMap;
import java.util.Map;

/**
 * Vanilla yanacaq müddətləri (tick). Paper API 1.21.1-də bu dəyər açıq deyil.
 * Siyahıda olmayan yanacaq 0 qaytarır: soba onu catch-up-da xərcləmir, yəni oyunçu heç nə itirmir.
 */
final class FuelTable {

    private static final Map<Material, Integer> BURN = new EnumMap<>(Material.class);

    static {
        tag(Tag.LOGS_THAT_BURN, 300);
        tag(Tag.PLANKS, 300);
        tag(Tag.WOODEN_STAIRS, 300);
        tag(Tag.WOODEN_SLABS, 150);
        tag(Tag.WOODEN_FENCES, 300);
        tag(Tag.FENCE_GATES, 300);
        tag(Tag.WOODEN_TRAPDOORS, 300);
        tag(Tag.WOODEN_PRESSURE_PLATES, 300);
        tag(Tag.WOODEN_DOORS, 200);
        tag(Tag.WOODEN_BUTTONS, 100);
        tag(Tag.SAPLINGS, 100);
        tag(Tag.WOOL, 100);
        BURN.put(Material.LAVA_BUCKET, 20_000);
        BURN.put(Material.COAL_BLOCK, 16_000);
        BURN.put(Material.DRIED_KELP_BLOCK, 4_001);
        BURN.put(Material.BLAZE_ROD, 2_400);
        BURN.put(Material.COAL, 1_600);
        BURN.put(Material.CHARCOAL, 1_600);
        BURN.put(Material.STICK, 100);
        BURN.put(Material.BAMBOO, 50);
        for (Material m : new Material[]{Material.CRAFTING_TABLE, Material.CHEST, Material.TRAPPED_CHEST,
                Material.BARREL, Material.BOOKSHELF, Material.LADDER, Material.BOW, Material.FISHING_ROD,
                Material.BAMBOO_BLOCK, Material.STRIPPED_BAMBOO_BLOCK, Material.BAMBOO_MOSAIC}) {
            BURN.put(m, 300);
        }
        for (Material m : new Material[]{Material.WOODEN_SWORD, Material.WOODEN_PICKAXE, Material.WOODEN_AXE,
                Material.WOODEN_SHOVEL, Material.WOODEN_HOE, Material.BOWL}) {
            BURN.put(m, m == Material.BOWL ? 100 : 200);
        }
        // Nether ağacları yanmır, amma bəzi tag-lərə daxildir.
        BURN.keySet().removeIf(m -> m.name().startsWith("CRIMSON_") || m.name().startsWith("WARPED_"));
    }

    private FuelTable() {}

    /** @param fast blast furnace və smoker yanacağı iki dəfə tez yandırır */
    static int burnTicks(Material fuel, boolean fast) {
        int ticks = BURN.getOrDefault(fuel, 0);
        return fast ? ticks / 2 : ticks;
    }

    private static void tag(Tag<Material> tag, int ticks) {
        for (Material m : tag.getValues()) BURN.put(m, ticks);
    }
}
