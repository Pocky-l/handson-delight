package com.pockyl.handson_delight.client;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import com.pockyl.diegesis.api.client.StationView;
import com.pockyl.handson_delight.RecipeParts;
import com.pockyl.handson_delight.station.BakingMatStation;
import com.pockyl.handson_delight.station.KitchenMat;

import java.util.ArrayList;
import java.util.List;

/**
 * The baking mat's book: every recipe of the mat with its food, the pin that rolls it at the foot. A recipe picked is laid on the mat
 * from the inventory; with shift the last roll makes as many as there is food for. The rolling is the cook's.
 */
final class BakingMatBook implements RecipeBook.Source {
    private final BakingMatBehavior behavior;

    BakingMatBook(BakingMatBehavior behavior) {
        this.behavior = behavior;
    }

    @Override
    public List<RecipeBook.Page> pages(StationView view) {
        KitchenMat mat = BakingMatBehavior.mat(view);
        List<RecipeBook.Page> pages = new ArrayList<>();
        if (mat == null) {
            return pages;
        }
        for (KitchenMat.Baking baking : mat.handson$bakings()) {
            ItemStack[] pins = RecipeParts.items(baking.pin());
            // Food nothing in the game fits (a tag no mod fills) makes a dish nobody can make: it is not shown.
            if (pins.length == 0 || baking.ingredients().stream().anyMatch(ingredient -> RecipeParts.items(ingredient).length == 0)) {
                continue;
            }
            pages.add(new RecipeBook.Page(baking.id(), baking.result(), baking.ingredients(), List.of(pins[0]), Component.empty(), false));
        }
        return pages;
    }

    @Override
    public String memory() {
        return BakingMatStation.ID.toString();
    }

    @Override
    public void picked(StationView view, RecipeBook.Page page) {
        CompoundTag fill = new CompoundTag();
        fill.putString(BakingMatStation.DISH, page.key().toString());
        fill.putBoolean(BakingMatStation.ALL, view.isShiftDown());
        view.sendAction(BakingMatStation.ACTION_FILL, fill);
    }

    @Override
    public List<ItemStack> inStation(StationView view) {
        return behavior.shown();
    }

    /** The book opens at the recipe whose food or dough lies there; the start of several is none of them yet. */
    @Override
    public Object current(StationView view) {
        KitchenMat mat = BakingMatBehavior.mat(view);
        KitchenMat.Rolling rolling = mat == null ? null : KitchenMat.rolling(mat, null);
        return rolling == null ? null : rolling.baking().id();
    }

    /** A page picked before stays open while what lies on the mat is the start of it, or its dough. */
    @Override
    public boolean fits(StationView view, Object key) {
        KitchenMat mat = BakingMatBehavior.mat(view);
        if (mat == null) {
            return false;
        }
        KitchenMat.Rolling dough = KitchenMat.dough(mat);
        if (dough != null) {
            return dough.baking().id().equals(key);
        }
        List<ItemStack> food = mat.handson$food();
        return mat.handson$bakings().stream().anyMatch(baking -> baking.id().equals(key) && KitchenMat.missing(baking, food) != null);
    }
}
