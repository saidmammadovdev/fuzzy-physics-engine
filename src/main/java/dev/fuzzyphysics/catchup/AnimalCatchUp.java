package dev.fuzzyphysics.catchup;

import dev.fuzzyphysics.metrics.CatchUpReport;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Chicken;
import org.bukkit.inventory.ItemStack;
import org.bukkit.loot.LootContext;
import org.bukkit.loot.LootTable;

import java.util.Collection;
import java.util.concurrent.ThreadLocalRandom;

/** Heyvanların yaşı və toyuqların yumurtası. */
final class AnimalCatchUp {

    /** 1.21.5+ isti/soyuq toyuqların mavi və qəhvəyi yumurtası bu loot table-dan gəlir. */
    private static final NamespacedKey CHICKEN_LAY = NamespacedKey.minecraft("gameplay/chicken_lay");

    private final int maxEggs;

    AnimalCatchUp(int maxEggs) {
        this.maxEggs = maxEggs;
    }

    static boolean needsCatchUp(Animals animal) {
        return animal instanceof Chicken || animal.getAge() != 0;
    }

    CatchUpReport apply(Animals animal, long elapsedTicks) {
        int ageBefore = animal.getAge();
        int age = animal.getAgeLock() ? ageBefore : GrowthMath.age(ageBefore, elapsedTicks);
        if (age != ageBefore) animal.setAge(age);

        int eggs = 0;
        // Bala yumurtlamır: yalnız böyüdükdən sonra keçən vaxt sayılır.
        long adultTicks = ageBefore < 0 ? elapsedTicks + ageBefore : elapsedTicks;
        if (animal instanceof Chicken chicken && adultTicks > 0 && age >= 0 && !chicken.isChickenJockey()) {
            GrowthMath.Eggs result = GrowthMath.eggs(adultTicks, Math.max(1, chicken.getEggLayTime()), maxEggs);
            chicken.setEggLayTime(result.nextIn());
            eggs = result.laid();
            if (eggs > 0) dropEggs(chicken, eggs);
        }
        return new CatchUpReport(0, 0, 0, 0, eggs, age != ageBefore ? 1 : 0);
    }

    /** Yumurta item kimi düşür: altda hopper varsa, yer limiti vanilla hopper-in özü tərəfindən qorunur. */
    private static void dropEggs(Chicken chicken, int amount) {
        ItemStack egg = eggOf(chicken);
        for (int left = amount; left > 0; left -= egg.getMaxStackSize()) {
            chicken.getWorld().dropItem(chicken.getLocation(), egg.asQuantity(Math.min(left, egg.getMaxStackSize())));
        }
    }

    private static ItemStack eggOf(Chicken chicken) {
        LootTable table = Bukkit.getLootTable(CHICKEN_LAY);
        if (table != null) {
            Collection<ItemStack> loot = table.populateLoot(ThreadLocalRandom.current(),
                    new LootContext.Builder(chicken.getLocation()).lootedEntity(chicken).build());
            for (ItemStack item : loot) if (!item.isEmpty()) return item;
        }
        return new ItemStack(Material.EGG);
    }
}
