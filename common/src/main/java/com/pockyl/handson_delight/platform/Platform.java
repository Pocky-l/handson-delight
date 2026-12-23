package com.pockyl.handson_delight.platform;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import vectorwing.farmersdelight.common.block.entity.CookingPotBlockEntity;
import vectorwing.farmersdelight.common.block.entity.CuttingBoardBlockEntity;
import vectorwing.farmersdelight.common.block.entity.AbstractStoveBlockEntity;
import vectorwing.farmersdelight.common.block.entity.SkilletBlockEntity;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;

import com.pockyl.handson_delight.station.KitchenChiller;
import com.pockyl.handson_delight.station.KitchenEdVat;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.ServiceLoader;

/**
 * What differs between Farmer's Delight on Forge and Farmer's Delight Refabricated on Fabric: the pot's inventory is Forge's
 * {@code ItemStackHandler} in one and Refabricated's own class in the other, and so is the wrapper its recipes match against.
 * Each loader project provides one implementation, listed in its {@code META-INF/services}.
 */
public interface Platform {
    Platform INSTANCE = load(Platform.class);

    ItemStack getItem(CookingPotBlockEntity pot, int slot);

    void setItem(CookingPotBlockEntity pot, int slot, ItemStack stack);

    /** The cooking recipe these items make, laid in the pot's slots from the first one on. */
    Optional<CookingPotRecipe> findRecipe(Level level, List<ItemStack> items);

    List<CookingPotRecipe> cookingRecipes(Level level);

    /**
     * {@code serving} was taken out of {@code pot} by {@code player}, past the result slot of the pot's own menu: what another mod does to
     * the dish there (Quality Food gives it its quality) is done to it here.
     */
    default void served(BlockEntity pot, ItemStack serving, Player player) {
    }

    /** {@code dish} was fried of {@code raw}: what another mod hands on from one to the other (Quality Food's quality) it gets. */
    default void fried(ItemStack dish, ItemStack raw) {
    }

    /** {@code dish} was made of {@code layers} by {@code craft}, outside a crafting table: what another mod does to a craft is done to it. */
    default void crafted(ItemStack dish, Recipe<?> craft, List<ItemStack> layers, Player player) {
    }

    /** What lies on a cutting board: its one slot holds a stack. */
    ItemStack getItem(CuttingBoardBlockEntity board);

    void setItem(CuttingBoardBlockEntity board, ItemStack stack);

    /**
     * Takes off the board what lies on its item in slots of another mod (Culinary Compat stacks things on Farmer's Delight's board in
     * the world, in 8 slots of its own, and cuts them together with the item), bottom first; empty without such slots.
     */
    default List<ItemStack> takeStackedOnBoard(CuttingBoardBlockEntity board) {
        return List.of();
    }

    /** What lies in a skillet: its one slot holds a stack ({@code getStoredStack} reads it in every build). */
    void setItem(SkilletBlockEntity skillet, ItemStack stack);

    /** What lies on a stove's top: six slots of one item each. */
    ItemStack getItem(AbstractStoveBlockEntity stove, int slot);

    void setItem(AbstractStoveBlockEntity stove, int slot, ItemStack stack);

    /**
     * Whether the mod {@code modId} needs Farmer's Delight: an addon, whose food recipes the stations take over too. A mod that only
     * works with it when it is there keeps its crafts.
     */
    boolean isFarmersDelightAddon(String modId);

    /**
     * Whether the player's client has this mod. A client without it cannot work at the stations: it keeps Farmer's Delight's own
     * ways. Players that are no client (game tests, the fake players of machines) count as having it.
     */
    boolean hasThisMod(ServerPlayer player);

    /**
     * Whether the player's client works at the cutting board's station: it has this mod with that station on. A client whose own
     * config turns the station off cuts on Farmer's Delight's board and crafts the board's dishes in its grid, as one without the mod
     * does ({@link com.pockyl.handson_delight.assembly.BoardDishes#NO_BOARD}).
     */
    boolean hasBoard(ServerPlayer player);

    /** Whether the mod {@code modId} is loaded. */
    boolean isLoaded(String modId);

    /** The game's config folder. */
    Path configDir();

    /**
     * The ingredient to test and show {@code ingredient} by. An ingredient of another mod can be a wrapper whose own test is
     * broken (Refabricated's tool action on 1.20.1): what it wraps is tested instead, as Farmer's Delight would test it.
     */
    Ingredient unwrap(Ingredient ingredient);

    /** Sends {@code AssemblyRecipes.book()} to the player's client, for {@code BoardDishes}. */
    void sendBoardDishes(ServerPlayer player);

    /** What only Extra Delight's own code knows of its vat, or null where it is not: it has a Forge build only. */
    default KitchenEdVat.Access edVats() {
        return null;
    }

    /** What only Extra Delight's own code knows of its chiller, or null where it is not: it has a Forge build only. */
    default KitchenChiller.Access edChillers() {
        return null;
    }

    static <T> T load(Class<T> type) {
        return ServiceLoader.load(type, type.getClassLoader()).findFirst()
                .orElseThrow(() -> new IllegalStateException("No " + type.getName() + " for this mod loader"));
    }
}
