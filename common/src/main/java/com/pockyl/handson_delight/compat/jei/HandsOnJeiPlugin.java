package com.pockyl.handson_delight.compat.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;

import com.pockyl.handson_delight.HandsOnDelight;
import com.pockyl.handson_delight.assembly.BoardDishes;
import com.pockyl.handson_delight.compat.AssemblyLayout;

import java.util.List;
import java.util.Set;

/**
 * JEI shows the sandwiches as put together on the cutting board, and no longer in the crafting table, where a player cannot make
 * them. Found by the {@code jei_mod_plugin} entry point on Fabric.
 */
@JeiPlugin
public final class HandsOnJeiPlugin implements IModPlugin {
    @Override
    public Identifier getPluginUid() {
        return HandsOnDelight.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new AssemblyCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(AssemblyCategory.TYPE, BoardDishes.all());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(AssemblyCategory.TYPE, AssemblyLayout.icon());
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        Set<Identifier> dishes = BoardDishes.ids();
        if (dishes.isEmpty()) {
            return;
        }
        // The client has no recipe manager since 1.21.2: JEI's own crafting recipes are searched, so that it is handed the very
        // holders it shows (it keeps hidden recipes by identity).
        IRecipeManager recipes = runtime.getRecipeManager();
        List<RecipeHolder<CraftingRecipe>> crafting = recipes.createRecipeLookup(RecipeTypes.CRAFTING).includeHidden().get()
                .filter(holder -> dishes.contains(holder.id().identifier()))
                .toList();
        if (!crafting.isEmpty()) {
            recipes.hideRecipes(RecipeTypes.CRAFTING, crafting);
        }
    }
}
