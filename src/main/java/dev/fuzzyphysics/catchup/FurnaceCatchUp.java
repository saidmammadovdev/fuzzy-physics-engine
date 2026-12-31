package dev.fuzzyphysics.catchup;

import dev.fuzzyphysics.metrics.CatchUpReport;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Furnace;
import org.bukkit.inventory.CookingRecipe;
import org.bukkit.inventory.FurnaceInventory;
import org.bukkit.inventory.ItemStack;

/** {@link FurnaceMath} nəticəsini real sobaya tətbiq edir. */
final class FurnaceCatchUp {

    private final SmeltingRecipes recipes = new SmeltingRecipes();

    /** Sobanın chunk bağlı olduğu müddətdə görəcəyi iş varmı? */
    static boolean isActive(Furnace furnace) {
        if (furnace.getBurnTime() > 0) return true;
        FurnaceInventory inv = furnace.getInventory();
        return !isEmpty(inv.getSmelting()) && !isEmpty(inv.getFuel());
    }

    CatchUpReport apply(Block block, long elapsedTicks) {
        // Snapshot üzərində işləyirik: update() bütün dəyişiklikləri bir dəfəyə yazır.
        if (!(block.getState() instanceof Furnace furnace)) return CatchUpReport.EMPTY;
        FurnaceInventory inv = furnace.getSnapshotInventory();
        ItemStack input = inv.getSmelting();
        ItemStack fuel = inv.getFuel();
        ItemStack output = inv.getResult();

        CookingRecipe<?> recipe = isEmpty(input) ? null : recipes.find(block.getType(), input);
        ItemStack product = recipe == null ? null : recipe.getResult();
        boolean fast = block.getType() != Material.FURNACE;
        int fuelTicks = isEmpty(fuel) ? 0 : FuelTable.burnTicks(fuel.getType(), fast);
        OutputStorage storage = OutputStorage.below(block);

        long room = 0;
        if (product != null) {
            int slotRoom = isEmpty(output) ? product.getMaxStackSize()
                    : output.isSimilar(product) ? product.getMaxStackSize() - output.getAmount() : 0;
            // Yuvada başqa məhsul varsa vanilla soba dayanır, sandıqda yer olsa belə.
            boolean compatible = isEmpty(output) || output.isSimilar(product);
            room = compatible ? (Math.max(0, slotRoom) + storage.roomFor(product)) / product.getAmount() : 0;
        }
        long cookTotal = recipe == null ? 1
                : furnace.getCookTimeTotal() > 0 ? furnace.getCookTimeTotal() : Math.max(1, recipe.getCookingTime());

        FurnaceMath.Result result = FurnaceMath.solve(new FurnaceMath.Input(
                furnace.getBurnTime(), furnace.getCookTime(), cookTotal,
                recipe == null ? 0 : input.getAmount(),
                fuelTicks == 0 ? 0 : fuel.getAmount(), fuelTicks, room), elapsedTicks);

        if (result.fuelUsed() > 0) {
            boolean lava = fuel.getType() == Material.LAVA_BUCKET;
            inv.setFuel(lava ? new ItemStack(Material.BUCKET) : take(fuel, result.fuelUsed()));
        }
        if (result.smelted() > 0) {
            inv.setSmelting(take(input, result.smelted()));
            int produced = storage.store(product, result.smelted() * product.getAmount());
            if (produced > 0) {
                inv.setResult(product.asQuantity(produced + (isEmpty(output) ? 0 : output.getAmount())));
            }
            // Oyunçu məhsulu götürəndə XP-ni itirməsin.
            furnace.setRecipeUsedCount(recipe, furnace.getRecipeUsedCount(recipe.getKey()) + result.smelted());
        }
        furnace.setBurnTime((short) Math.min(Short.MAX_VALUE, result.burnLeft()));
        furnace.setCookTime((short) Math.min(Short.MAX_VALUE, result.cookProgress()));
        furnace.update(true, false);
        return new CatchUpReport(0, result.smelted(), result.fuelUsed(), 0, 0, 0);
    }

    private static ItemStack take(ItemStack stack, int amount) {
        int left = stack.getAmount() - amount;
        return left > 0 ? stack.asQuantity(left) : null;
    }

    private static boolean isEmpty(ItemStack stack) {
        return stack == null || stack.isEmpty();
    }
}
