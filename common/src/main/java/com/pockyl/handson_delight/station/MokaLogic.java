package com.pockyl.handson_delight.station;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;

import com.pockyl.diegesis.api.state.SlotRef;
import com.pockyl.diegesis.api.state.SlotStorage;
import com.pockyl.diegesis.api.state.StationState;
import com.pockyl.diegesis.api.state.TankContents;
import com.pockyl.diegesis.api.station.StationContext;
import com.pockyl.diegesis.api.station.StationLogic;
import com.pockyl.handson_delight.HandsOnDelight;

import java.util.ArrayList;
import java.util.List;

/**
 * The moka pot's menu by hand: the slots are the pot's own, a bottle is filled through the pot's own use, and what the station shows
 * is read from it. Making the coffee is left to the pot.
 */
public final class MokaLogic implements StationLogic {
    /** The most sets of ingredients one pick in the book puts in. */
    private static final int FILL_MOST = 16;
    /** How full the pot looks for each serving of coffee in it, or each liquid poured in, of 100. */
    private static final int PER_SERVING = 25;

    private final KitchenMoka moka;
    private final SlotStorage ingredients;
    /** The recipe the cook last picked in the book: the pot's choice while what lies in it makes it. */
    private ResourceLocation wanted;

    public MokaLogic(StationContext station) {
        moka = (KitchenMoka) station.blockEntity();
        ingredients = window(0, KitchenMoka.INGREDIENTS);
        station.state().bindSlots(MokaStation.INGREDIENTS, ingredients);
        station.state().bindSlots(MokaStation.MEAL, window(KitchenMoka.MEAL_SLOT, 1));
        station.state().bindSlots(MokaStation.SERVED, window(KitchenMoka.OUTPUT_SLOT, 1));
    }

    private SlotStorage window(int first, int size) {
        return new SlotStorage() {
            @Override
            public int size() {
                return size;
            }

            @Override
            public ItemStack get(int index) {
                return moka.handson$getItem(first + index);
            }

            @Override
            public void set(int index, ItemStack stack) {
                moka.handson$setItem(first + index, stack);
            }
        };
    }

    @Override
    public void onOpen(StationContext station, Player player) {
        ClientCopy.resend(moka.handson$blockEntity(), player);
        refresh(station);
    }

    /** The lid goes back down when the last cook leaves, as the world draws the pot; what the coffee emptied goes to them. */
    @Override
    public void onClose(StationContext station, Player player) {
        if (station.level().isClientSide() || !station.users().stream().allMatch(user -> user == player)) {
            return;
        }
        moka.handson$setOpen(false);
        giveEmptied(player);
        refresh(station);
    }

    @Override
    public void tick(StationContext station) {
        if (station.level().isClientSide()) {
            return;
        }
        if (!station.users().isEmpty()) {
            moka.handson$attend(station.level().getGameTime());
            giveEmptied(station.users().iterator().next());
        }
        arrange(station);
        refresh(station);
    }

    private void giveEmptied(Player player) {
        for (ItemStack stack : moka.handson$takeEmptied()) {
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
    }

    @Override
    public void onSlotChanged(StationContext station, SlotRef slot) {
        if (!station.level().isClientSide()) {
            arrange(station);
        }
    }

    /**
     * Things dropped in lie together, not in the pot's four slots: what lies in it is laid out the way the recipe it makes wants it
     * ({@link StationRecipes#choose}), so that the pot reads it as the station does.
     */
    private void arrange(StationContext station) {
        List<ItemStack> kinds = StationRecipes.kinds(ingredients);
        if (kinds.isEmpty()) {
            wanted = null;
            return;
        }
        StationRecipes.Choice<CookingPotRecipe> choice = choose(station.level(), kinds, false);
        if (choice != null) {
            StationRecipes.lay(ingredients, kinds, choice.parts());
        }
    }

    private StationRecipes.Choice<CookingPotRecipe> choose(Level level, List<ItemStack> kinds, boolean offered) {
        List<StationRecipes.Candidate<CookingPotRecipe>> candidates = candidates(level);
        List<ItemStack> inPot = new ArrayList<>();
        for (int i = 0; i < ingredients.size(); i++) {
            inPot.add(ingredients.get(i));
        }
        StationRecipes.Candidate<CookingPotRecipe> found = StationRecipes.reads(candidates, inPot);
        return StationRecipes.choose(candidates, kinds, KitchenMoka.INGREDIENTS, wanted, found == null ? null : found.id(), offered);
    }

    public static List<StationRecipes.Candidate<CookingPotRecipe>> candidates(Level level) {
        return StationRecipes.candidates(MokaStation.recipes(level), CookingPotRecipe::getId, MokaLogic::ingredients);
    }

    private static List<Ingredient> ingredients(CookingPotRecipe recipe) {
        return recipe.getIngredients().stream().filter(ingredient -> !ingredient.isEmpty()).toList();
    }

    /** Only what a coffee takes goes in, and only with the lid up. */
    @Override
    public boolean mayPlace(StationContext station, Player player, SlotRef slot, ItemStack stack) {
        return MokaStation.INGREDIENTS.equals(slot.group()) && moka.handson$isOpen() && MokaStation.isIngredient(station.level(), stack);
    }

    @Override
    public void onCustomAction(StationContext station, Player player, String action, CompoundTag data) {
        if (StationRecipes.ACTION_OFFER.equals(action)) {
            // A stack clicked onto a pot whose slots hold other things: in, when they still make a coffee with it.
            if (moka.handson$isOpen()) {
                StationRecipes.offerCarried(station, this, player, MokaStation.INGREDIENTS, ingredients, data.getBoolean(StationRecipes.ONE),
                        kinds -> {
                            StationRecipes.Choice<CookingPotRecipe> choice = choose(station.level(), kinds, true);
                            return choice == null ? null : choice.parts();
                        });
            }
        } else if (MokaStation.ACTION_LID.equals(action)) {
            moka.handson$setOpen(data.getBoolean(MokaStation.OPEN));
        } else if (MokaStation.ACTION_USE.equals(action)) {
            // The client decided from its copy whether this fills: every client gets the pot again, used or refused.
            ClientCopy.broadcast(moka.handson$blockEntity());
            if (data.getBoolean(MokaStation.FROM_INVENTORY)) {
                serveFromInventory(station, player, data.getBoolean(MokaStation.ALL));
            } else {
                serveCarried(station, player, data.getBoolean(MokaStation.ALL), data.contains(MokaStation.FROM) ? data.getInt(MokaStation.FROM) : -1);
            }
        } else if (MokaStation.ACTION_FILL.equals(action)) {
            ResourceLocation id = ResourceLocation.tryParse(data.getString(MokaStation.DISH));
            // A recipe picked in the book flips the lid up for its things to go in.
            moka.handson$setOpen(true);
            MokaStation.recipes(station.level()).stream().filter(recipe -> recipe.getId().equals(id)).findFirst()
                    .ifPresent(recipe -> fill(player, recipe, data.getBoolean(MokaStation.ALL) ? FILL_MOST : 1));
        } else if (MokaStation.ACTION_PUT.equals(action)) {
            put(station, player, data.getInt(MokaStation.FROM));
        } else if (MokaStation.ACTION_TAKE_BACK.equals(action)) {
            takeBack(station, player);
        }
        refresh(station);
    }

    /** The pot opened with one of its ingredients in the hand: the lid flips up and one goes in, as a click with it would put it. */
    private void put(StationContext station, Player player, int from) {
        if (from < 0 || from >= Inventory.getSelectionSize()) {
            return;
        }
        ItemStack held = player.getInventory().getItem(from);
        if (!MokaStation.isIngredient(station.level(), held)) {
            return;
        }
        moka.handson$setOpen(true);
        ItemStack one = held.copyWithCount(1);
        if (laidBeside(one) || StationRecipes.offer(ingredients, one, kinds -> {
            StationRecipes.Choice<CookingPotRecipe> choice = choose(station.level(), kinds, true);
            return choice == null ? null : choice.parts();
        }, one.getMaxStackSize()) > 0) {
            held.shrink(1);
            player.getInventory().setChanged();
            arrange(station);
        }
    }

    /** {@code one} onto a stack of its own kind in the pot, else into an empty slot, as a drop at the opening puts it. */
    private boolean laidBeside(ItemStack one) {
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < ingredients.size(); i++) {
                ItemStack there = ingredients.get(i);
                if (pass == 0 && !there.isEmpty() && ItemStack.isSameItemSameTags(there, one) && there.getCount() < there.getMaxStackSize()) {
                    ingredients.set(i, there.copyWithCount(there.getCount() + 1));
                    return true;
                }
                if (pass == 1 && there.isEmpty()) {
                    ingredients.set(i, one.copy());
                    return true;
                }
            }
        }
        return false;
    }

    /** An empty hand on the liquid: the last thing poured in comes back out, whole, into the inventory. */
    private void takeBack(StationContext station, Player player) {
        if (!moka.handson$isOpen() || !player.inventoryMenu.getCarried().isEmpty()) {
            return;
        }
        for (int i = ingredients.size() - 1; i >= 0; i--) {
            ItemStack stack = ingredients.get(i);
            if (!stack.isEmpty() && MokaStation.isPoured(station.level(), stack)) {
                ItemStack back = stack.split(1);
                ingredients.set(i, stack.isEmpty() ? ItemStack.EMPTY : stack);
                if (!player.getInventory().add(back)) {
                    player.drop(back, false);
                }
                return;
            }
        }
    }

    /** The stack on the cursor, or the one in inventory slot {@code from}, filled at the spout; the drinks go where it was, then on. */
    private void serveCarried(StationContext station, Player player, boolean all, int from) {
        if (from >= Inventory.INVENTORY_SIZE) {
            return;
        }
        ItemStack carried = from >= 0 ? player.getInventory().getItem(from) : player.inventoryMenu.getCarried();
        if (!MokaStation.canServe(moka, carried)) {
            return;
        }
        ItemStack vessel = carried.copyWithCount(1);
        List<ItemStack> back = serveWhile(carried, all);
        // Read before the drinks are handed out: one that goes into a stack already in the inventory is emptied there.
        ItemStack filled = back.isEmpty() ? ItemStack.EMPTY : back.get(0).copyWithCount(1);
        boolean handFree = carried.isEmpty();
        for (ItemStack stack : back) {
            if (handFree) {
                // The last one stays in the hand, or in the slot it came from.
                KettleLogic.putBack(player, from, stack);
                handFree = false;
            } else if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
        if (handFree) {
            KettleLogic.putBack(player, from, ItemStack.EMPTY);
        }
        served(station, player, vessel, filled, back.size());
    }

    /** An empty hand at the spout: a bottle from the inventory is filled, or all of them; the drinks go to the inventory. */
    private void serveFromInventory(StationContext station, Player player, boolean all) {
        if (!player.inventoryMenu.getCarried().isEmpty()) {
            return;
        }
        int slot = containerSlot(moka, player.getInventory());
        if (slot < 0) {
            return;
        }
        ItemStack container = player.getInventory().getItem(slot);
        ItemStack vessel = container.copyWithCount(1);
        List<ItemStack> back = serveWhile(container, all);
        ItemStack filled = back.isEmpty() ? ItemStack.EMPTY : back.get(0).copyWithCount(1);
        for (ItemStack stack : back) {
            if (!player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
        player.getInventory().setChanged();
        served(station, player, vessel, filled, back.size());
    }

    private List<ItemStack> serveWhile(ItemStack stack, boolean all) {
        List<ItemStack> back = new ArrayList<>();
        do {
            ItemStack got = moka.handson$serve(stack);
            if (got.isEmpty()) {
                break;
            }
            back.add(got);
        } while (all && MokaStation.canServe(moka, stack));
        return back;
    }

    /**
     * {@code count} coffees poured, each a {@code filled} in a {@code vessel}: the player gets what the menu's result slot gives, and
     * everybody near sees it poured.
     */
    private void served(StationContext station, Player player, ItemStack vessel, ItemStack filled, int count) {
        if (count <= 0 || filled.isEmpty()) {
            return;
        }
        moka.handson$awardRecipes(player);
        CompoundTag data = new CompoundTag();
        data.putString(MokaStation.VESSEL, BuiltInRegistries.ITEM.getKey(vessel.getItem()).toString());
        data.putString(MokaStation.FILLED, BuiltInRegistries.ITEM.getKey(filled.getItem()).toString());
        data.putInt(MokaStation.COUNT, count);
        station.effect(MokaStation.EFFECT_SERVED, "spout", data);
    }

    /** The inventory slot whose bottle the coffee is poured into: the one in hand first, then any; -1 without one. */
    public static int containerSlot(KitchenMoka moka, Inventory inventory) {
        if (MokaStation.canServe(moka, inventory.getSelected())) {
            return inventory.selected;
        }
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            if (MokaStation.canServe(moka, inventory.getItem(slot))) {
                return slot;
            }
        }
        return -1;
    }

    /**
     * Puts up to {@code sets} whole sets of the recipe's ingredients from the inventory into the pot, laid out the way it reads the
     * recipe; the picked recipe stays the pot's choice while what lies in it makes it.
     */
    private void fill(Player player, CookingPotRecipe recipe, int sets) {
        StationRecipes.Filled filled = StationRecipes.fill(player.getInventory(), ingredients(recipe), StationRecipes.kinds(ingredients),
                KitchenMoka.INGREDIENTS, sets);
        if (filled != null) {
            wanted = recipe.getId();
            StationRecipes.lay(ingredients, filled.kinds(), filled.parts());
        }
    }

    private void refresh(StationContext station) {
        if (station.level().isClientSide()) {
            return;
        }
        StationState state = station.state();
        int time = moka.handson$cookTime();
        int total = moka.handson$cookTimeTotal();
        boolean cooking = total > 0 && time > 0;
        state.setControl(MokaStation.PROGRESS, cooking ? Mth.clamp((float) time / total, 0.0F, 1.0F) : 0.0F);
        state.setControl(MokaStation.HEATED, moka.handson$isHeated() ? 1.0F : 0.0F);
        state.setControl(MokaStation.LID, moka.handson$isOpen() ? 1.0F : 0.0F);
        CompoundTag own = state.data().copy();
        own.putInt(MokaStation.LEFT, cooking ? Mth.ceil((total - time) / 20.0F) * 20 : 0);
        ItemStack container = moka.handson$container();
        own.putString(MokaStation.CONTAINER, container.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(container.getItem()).toString());
        state.setData(own);
        // The coffee waiting, else what has been poured in: a quarter of the pot a serving.
        ItemStack meal = moka.handson$meal();
        int servings = meal.getCount();
        if (meal.isEmpty()) {
            for (int i = 0; i < ingredients.size(); i++) {
                ItemStack stack = ingredients.get(i);
                if (MokaStation.isPoured(station.level(), stack)) {
                    servings += stack.getCount();
                }
            }
        }
        state.setTank(MokaStation.DRINK, TankContents.of(HandsOnDelight.id("drink"), Math.min(100, servings * PER_SERVING)));
    }
}
