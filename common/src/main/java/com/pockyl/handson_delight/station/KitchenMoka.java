package com.pockyl.handson_delight.station;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;

/**
 * A moka pot, as the station sees it: Youkai's Homecoming's, mixed into its block entity by the Forge loader when that mod is there.
 * It is Farmer's Delight's cooking pot over again: four ingredient slots, the coffee made waiting in the pot ({@link #MEAL_SLOT}),
 * bottles put in for it ({@link #CONTAINER_SLOT}) and coffee bottled from them ({@link #OUTPUT_SLOT}). It makes its {@code moka_pot}
 * recipes over heat as it always does; the station only works it by hand.
 */
public interface KitchenMoka {
    int INGREDIENTS = 4;
    int MEAL_SLOT = 4;
    int CONTAINER_SLOT = 5;
    int OUTPUT_SLOT = 6;

    ItemStack handson$getItem(int slot);

    void handson$setItem(int slot, ItemStack stack);

    /** Whether the lid is up. It is the station's alone (the block has no such state): up only while somebody works at the pot. */
    boolean handson$isOpen();

    void handson$setOpen(boolean open);

    /** The coffee made and waiting in the pot, or empty. */
    default ItemStack handson$meal() {
        return handson$getItem(MEAL_SLOT);
    }

    /** What the waiting coffee is poured into (a glass bottle), or empty. */
    ItemStack handson$container();

    /** Pours a serving into one of {@code held}, as a click with it on the block does: {@code held} shrinks by one; the drink, or empty. */
    ItemStack handson$serve(ItemStack held);

    boolean handson$isHeated();

    int handson$cookTime();

    int handson$cookTimeTotal();

    /** What taking a drink out of the pot's menu gives a player: experience, recipes unlocked. */
    void handson$awardRecipes(Player player);

    /** A cook works at the pot in this tick: what the coffee empties (a milk bottle's bottle) is theirs, not thrown out. */
    void handson$attend(long gameTime);

    /** The containers emptied into the pot while a cook was at it, once. */
    List<ItemStack> handson$takeEmptied();

    BlockEntity handson$blockEntity();

    /** The moka pot of a block entity, or null for anything else. */
    static KitchenMoka of(BlockEntity entity) {
        return entity instanceof KitchenMoka moka ? moka : null;
    }
}
