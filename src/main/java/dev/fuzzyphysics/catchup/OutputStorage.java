package dev.fuzzyphysics.catchup;

import org.bukkit.Material;
import org.bukkit.block.Barrel;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.block.data.type.Hopper;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Sobanın altındakı hopper və onun baxdığı sandıq/barrel.
 *
 * <p>Yalnız sobanın öz chunk-ındakı konteynerlər istifadə olunur: chunk-lar diskə ayrı-ayrı yazılır,
 * qonşu chunk-a məhsul yazsaq, iki yazı arasında baş verən crash item dublikatı yaradardı.
 */
final class OutputStorage {

    private final List<Inventory> targets = new ArrayList<>(2);

    static OutputStorage below(Block furnace) {
        OutputStorage storage = new OutputStorage();
        if (furnace.getY() <= furnace.getWorld().getMinHeight()) return storage;
        Block below = furnace.getRelative(0, -1, 0);
        if (below.getType() != Material.HOPPER) return storage;
        Hopper data = (Hopper) below.getBlockData();
        if (!data.isEnabled()) return storage; // redstone ilə kilidlənib

        Block target = below.getRelative(data.getFacing());
        if (target.getX() >> 4 == furnace.getX() >> 4 && target.getZ() >> 4 == furnace.getZ() >> 4) {
            BlockState state = target.getState(false);
            // Cüt sandığın digər yarısı başqa chunk-da ola bilər, ona görə yalnız bu yarını götürürük.
            if (state instanceof Chest chest && !chest.hasLootTable()) storage.targets.add(chest.getBlockInventory());
            else if (state instanceof Barrel barrel && !barrel.hasLootTable()) storage.targets.add(barrel.getInventory());
        }
        if (below.getState(false) instanceof org.bukkit.block.Hopper hopper && !hopper.hasLootTable()) {
            storage.targets.add(hopper.getInventory());
        }
        return storage;
    }

    /** Bu item-dən daha neçəsi sığar? */
    int roomFor(ItemStack item) {
        int room = 0;
        for (Inventory inventory : targets) {
            int max = Math.min(item.getMaxStackSize(), inventory.getMaxStackSize());
            for (ItemStack slot : inventory.getStorageContents()) {
                if (slot == null || slot.isEmpty()) room += max;
                else if (slot.isSimilar(item)) room += Math.max(0, max - slot.getAmount());
            }
        }
        return room;
    }

    /** @return sığmayan miqdar */
    int store(ItemStack item, int amount) {
        int left = amount;
        for (Inventory inventory : targets) {
            if (left <= 0) break;
            left = inventory.addItem(item.asQuantity(left)).values().stream().mapToInt(ItemStack::getAmount).sum();
        }
        return left;
    }
}
