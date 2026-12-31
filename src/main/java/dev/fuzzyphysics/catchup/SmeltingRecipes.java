package dev.fuzzyphysics.catchup;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.BlastingRecipe;
import org.bukkit.inventory.CookingRecipe;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.SmokingRecipe;

import java.util.ArrayList;
import java.util.List;

/** Server reseptlərinin (datapack və plugin reseptləri daxil) ilk istifadədə qurulan siyahısı. */
final class SmeltingRecipes {

    private List<CookingRecipe<?>> recipes;

    /** @return uyğun resept və ya {@code null} */
    CookingRecipe<?> find(Material station, ItemStack input) {
        if (recipes == null) recipes = load();
        Class<?> type = switch (station) {
            case BLAST_FURNACE -> BlastingRecipe.class;
            case SMOKER -> SmokingRecipe.class;
            default -> FurnaceRecipe.class;
        };
        for (CookingRecipe<?> recipe : recipes) {
            if (type.isInstance(recipe) && recipe.getInputChoice().test(input)) return recipe;
        }
        return null;
    }

    private static List<CookingRecipe<?>> load() {
        List<CookingRecipe<?>> found = new ArrayList<>();
        Bukkit.recipeIterator().forEachRemaining(r -> {
            if (r instanceof CookingRecipe<?> cooking) found.add(cooking);
        });
        return found;
    }
}
