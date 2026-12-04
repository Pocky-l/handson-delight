package com.pockyl.handson_delight.client;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;

import com.pockyl.diegesis.api.client.StationView;
import com.pockyl.handson_delight.station.KitchenMoka;
import com.pockyl.handson_delight.station.MokaStation;

import java.util.ArrayList;
import java.util.List;

/**
 * The moka pot's book: each coffee, what goes in, the bottle it is poured into and how long it takes over heat. Two recipes of the
 * same coffee from the same things (Youkai's Homecoming has two affogatos) are one page.
 */
final class MokaBook implements RecipeBook.Source {
    @Override
    public List<RecipeBook.Page> pages(StationView view) {
        List<RecipeBook.Page> pages = new ArrayList<>();
        List<CookingPotRecipe> seen = new ArrayList<>();
        for (CookingPotRecipe recipe : MokaStation.recipes(view.level())) {
            ItemStack dish = recipe.getResultItem(view.level().registryAccess());
            List<Ingredient> ingredients = recipe.getIngredients().stream().filter(ingredient -> !ingredient.isEmpty()).toList();
            if (dish.isEmpty() || ingredients.size() > KitchenMoka.INGREDIENTS || seen.stream().anyMatch(other -> sameAs(other, recipe, view))) {
                continue;
            }
            seen.add(recipe);
            List<ItemStack> foot = new ArrayList<>();
            if (!recipe.getOutputContainer().isEmpty()) {
                foot.add(recipe.getOutputContainer().copyWithCount(1));
            }
            foot.add(new ItemStack(Items.CLOCK));
            Component time = Component.translatable("handson_delight.book.seconds", Math.max(1, Math.round(recipe.getCookTime() / 20.0F)));
            pages.add(new RecipeBook.Page(recipe.getId(), dish, ingredients, foot, time, false));
        }
        return pages;
    }

    /** The same coffee from the same things. */
    private static boolean sameAs(CookingPotRecipe one, CookingPotRecipe other, StationView view) {
        if (!ItemStack.isSameItem(one.getResultItem(view.level().registryAccess()), other.getResultItem(view.level().registryAccess()))
                || one.getIngredients().size() != other.getIngredients().size()) {
            return false;
        }
        for (int i = 0; i < one.getIngredients().size(); i++) {
            if (!one.getIngredients().get(i).toJson().equals(other.getIngredients().get(i).toJson())) {
                return false;
            }
        }
        return true;
    }

    /** A recipe picked in the book goes in from the inventory: one set, or as many as fit with shift; the lid flips up for it. */
    @Override
    public void picked(StationView view, RecipeBook.Page page) {
        CompoundTag fill = new CompoundTag();
        fill.putString(MokaStation.DISH, page.key().toString());
        fill.putBoolean(MokaStation.ALL, Screen.hasShiftDown());
        view.sendAction(MokaStation.ACTION_FILL, fill);
    }

    @Override
    public List<ItemStack> inStation(StationView view) {
        return List.of(view.state().getItems(MokaStation.INGREDIENTS));
    }
}
