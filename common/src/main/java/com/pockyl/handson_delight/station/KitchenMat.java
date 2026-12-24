package com.pockyl.handson_delight.station;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.entity.BlockEntity;

import com.pockyl.handson_delight.assembly.AssemblyRecipes;

import java.util.ArrayList;
import java.util.List;

/**
 * Ube's Delight's baking mat, as the station sees it: mixed into its block entity by the loader that has that mod. Up to nine things
 * lie on it, one of each place, and a rolling pin works them into dough, then from stage to stage into the pastry. Every roll goes
 * through the mat's own code, so that what it makes, wears, gives back and rewards stays its own.
 */
public interface KitchenMat {
    int PLACES = 9;

    /** The mat of a block entity, or null for anything else. */
    static KitchenMat of(BlockEntity entity) {
        return entity instanceof KitchenMat mat ? mat : null;
    }

    /**
     * A recipe of the mat: its food in any order, what the dough looks like after each roll but the last (none: one roll makes the
     * dish), what rolls it, and the dish.
     */
    record Baking(ResourceLocation id, List<Ingredient> ingredients, List<ItemStack> stages, Ingredient pin, ItemStack result) {
        /** Rolls from the raw food to the dish. */
        public int rolls() {
            return stages.size() + 1;
        }

        /** Which stage {@code stack} is, -1 for none. */
        public int stageOf(ItemStack stack) {
            for (int i = 0; i < stages.size(); i++) {
                if (ItemStack.isSameItem(stages.get(i), stack)) {
                    return i;
                }
            }
            return -1;
        }
    }

    /** What is rolled next: the recipe, and the stage lying there, -1 for its raw food. */
    record Rolling(Baking baking, int stage) {
        /** Rolls left to the dish. */
        public int left() {
            return baking.stages().size() - stage;
        }
    }

    /** What lies on the mat, in the order of its places. Copies. */
    List<ItemStack> handson$food();

    /** Lays {@code food} on the mat in place of what lies there, place after place with no hole: its own click looks at the first and last. */
    void handson$lay(List<ItemStack> food);

    /** Whether the mat is marked as holding dough that is being worked. */
    boolean handson$isWorked();

    /** Takes that mark off again: the dough is gone (a hopper took it) and the mat would take nothing any more. */
    void handson$release();

    /** One roll with {@code pin}, as its own click does it; what comes off is thrown where the mat throws it. False when it does nothing. */
    boolean handson$roll(ItemStack pin, Player player);

    /** The recipe to roll where more than one takes the same food. */
    void handson$prefer(ResourceLocation recipe);

    /** Every recipe of the mat, in the recipe manager's order. */
    List<Baking> handson$bakings();

    /** The recipe whose dough lies there, with its stage; null for raw food, an empty mat or something no recipe knows. */
    static Rolling dough(KitchenMat mat) {
        if (!mat.handson$isWorked()) {
            return null;
        }
        List<ItemStack> food = mat.handson$food();
        if (food.isEmpty()) {
            return null;
        }
        for (Baking baking : mat.handson$bakings()) {
            int stage = baking.stageOf(food.get(0));
            if (stage >= 0) {
                return new Rolling(baking, stage);
            }
        }
        return null;
    }

    /** What a pin rolls now: the dough lying there, or the recipe the raw food is all of; null when there is nothing to roll. */
    static Rolling rolling(KitchenMat mat, ResourceLocation wanted) {
        Rolling dough = dough(mat);
        if (dough != null) {
            return dough;
        }
        List<ItemStack> food = mat.handson$food();
        Baking found = null;
        for (Baking baking : mat.handson$bakings()) {
            if (baking.ingredients().size() == food.size() && missing(baking, food) != null) {
                if (baking.id().equals(wanted)) {
                    return new Rolling(baking, -1);
                }
                found = found == null ? baking : found;
            }
        }
        return found == null ? null : new Rolling(found, -1);
    }

    /** What {@code baking} still needs when {@code food} lies there; null when that food is not the start of it. */
    static List<Ingredient> missing(Baking baking, List<ItemStack> food) {
        int[] taken = AssemblyRecipes.assign(baking.ingredients(), food);
        if (taken == null) {
            return null;
        }
        List<Ingredient> left = new ArrayList<>();
        for (int i = 0; i < baking.ingredients().size(); i++) {
            int index = i;
            if (java.util.Arrays.stream(taken).noneMatch(at -> at == index)) {
                left.add(baking.ingredients().get(i));
            }
        }
        return left;
    }

    /** Whether one of {@code stack} goes on: with what lies there it is still the start of a recipe. */
    static boolean takes(KitchenMat mat, ItemStack stack) {
        if (stack.isEmpty() || dough(mat) != null) {
            return false;
        }
        List<ItemStack> with = new ArrayList<>(mat.handson$food());
        if (with.size() >= PLACES) {
            return false;
        }
        with.add(stack);
        return mat.handson$bakings().stream().anyMatch(baking -> missing(baking, with) != null);
    }

    /** Whether {@code stack} goes into any recipe of the mat. */
    static boolean isFood(KitchenMat mat, ItemStack stack) {
        return !stack.isEmpty() && mat.handson$bakings().stream()
                .anyMatch(baking -> baking.ingredients().stream().anyMatch(ingredient -> ingredient.test(stack)));
    }

    /** Whether {@code stack} rolls any recipe of the mat. */
    static boolean isPin(KitchenMat mat, ItemStack stack) {
        return !stack.isEmpty() && mat.handson$bakings().stream().anyMatch(baking -> baking.pin().test(stack));
    }
}
