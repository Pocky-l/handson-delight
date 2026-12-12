package com.pockyl.handson_delight.station;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import com.pockyl.diegesis.api.Diegesis;
import com.pockyl.handson_delight.HandsOnConfig;
import com.pockyl.handson_delight.KitchenTags;
import com.pockyl.handson_delight.platform.Platform;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The stove's rules for food the cook lays on it: each piece grills in two halves, the side on the grill first; once that side is done
 * the piece smokes and waits until it is turned, then the other side grills. Done on both, it becomes what the fire makes of it and
 * waits on the grill for the cook. Food put on Farmer's Delight's way (its right click, a player without this mod) cooks its way and
 * pops off when done.
 */
public final class StoveCooking {
    /** As much faster than Farmer's Delight's stove as the pot and the skillet are than theirs. */
    private static final float PACE = 1.5F;
    /** Ticks between two turns of one piece the server takes: it is still in the air before that. */
    private static final int TURN_GAP = 6;

    private StoveCooking() {
    }

    /** The stove's top as the station works it: every stove of {@link StoveStation#STOVES} has one (a mixin). */
    public static StoveTop top(BlockEntity stove) {
        return (StoveTop) stove;
    }

    /** Whether {@code blockEntity} is a stove the station works: Farmer's Delight's, or an addon's with a top of its own. */
    public static boolean isStove(BlockEntity blockEntity) {
        return blockEntity instanceof StoveTop;
    }

    public static Grill grill(BlockEntity stove) {
        return top(stove).handson$grill();
    }

    /** What lies on {@code place} of the stove's own inventory. */
    public static ItemStack item(BlockEntity stove, int place) {
        return top(stove).handson$item(place);
    }

    public static void setItem(BlockEntity stove, int place, ItemStack stack) {
        top(stove).handson$setItem(place, stack);
    }

    /**
     * The places this stove has, at most the grill's six: an addon's stove sizes its top itself. Its slots can be fewer than its
     * cooking counts: Farmer's Delight takes the slot count saved with the stove when it loads.
     */
    public static int places(BlockEntity stove) {
        int counts = Math.min(Grill.PLACES, top(stove).handson$progress().length);
        return Math.min(counts, top(stove).handson$slots());
    }

    /** Ticks one side of a piece takes, for a recipe Farmer's Delight's stove cooks in {@code ticks}, {@code times} as long as usual. */
    public static int sideTicks(int ticks, float times) {
        return Math.max(1, Math.round(ticks * times / PACE / 2.0F));
    }

    public static boolean isLit(BlockEntity stove) {
        BlockState state = stove.getBlockState();
        return state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT);
    }

    /** Whether something stands on the stove (a pot, a skillet): then its top is no grill, and the stove drops what lay there. */
    public static boolean isCovered(BlockEntity stove) {
        return stove.getLevel() != null && top(stove).handson$covered();
    }

    /**
     * Every tick of the stove on the server, before Farmer's Delight's own: an emptied place starts over, and on a lit stove the pieces
     * laid by hand grill, Farmer's Delight's count for them held at nothing.
     */
    public static void tick(BlockEntity stove) {
        Level level = stove.getLevel();
        if (level == null) {
            return;
        }
        finishLeft(stove);
        Grill grill = grill(stove);
        int[] progress = top(stove).handson$progress();
        int[] times = top(stove).handson$times();
        boolean lit = isLit(stove);
        boolean changed = false;
        int places = places(stove);
        for (int place = 0; place < places; place++) {
            ItemStack stack = item(stove, place);
            if (stack.isEmpty()) {
                if (grill.byHand(place) || grill.down(place) > 0.0F || grill.up(place) > 0.0F) {
                    grill.farmersDelightsWay(place);
                    changed = true;
                }
                continue;
            }
            if (!grill.byHand(place)) {
                continue;
            }
            if (!HandsOnConfig.stove()) {
                // The station was turned off: nobody can turn this piece any more, Farmer's Delight cooks it or throws it off.
                handOver(stove, place);
                changed = true;
                continue;
            }
            // Farmer's Delight would pop it off once its count reaches its time: neither ever comes.
            progress[place] = 0;
            times[place] = Integer.MAX_VALUE;
            if (!lit || grill.waits(place) || grill.ready(place)) {
                continue;
            }
            // Only now: a lookup searches every campfire recipe, and this runs for each piece every tick.
            Optional<CampfireCookingRecipe> recipe = SkilletCooking.recipe(level, stack);
            if (recipe.isEmpty()) {
                continue;
            }
            int ticks = MazeStove.ticks(stove.getBlockState(), recipe.get().getResultItem(level.registryAccess()),
                    recipe.get().getCookingTime());
            if (SkilletCooking.isOneSided(stack)) {
                grill.grillThrough(place, 0.5F / sideTicks(ticks, HandsOnConfig.stoveTime()));
            } else {
                grill.grill(place, 1.0F / sideTicks(ticks, HandsOnConfig.stoveTime()));
            }
            if (grill.down(place) >= 1.0F && grill.up(place) >= 1.0F) {
                // Done on both sides: the stove's own code cooks it this very tick (see beforeFarmersDelightCooks).
                times[place] = 1;
                top(stove).handson$cookingNow()[place] = true;
            }
        }
        if (!top(stove).handson$cooksForTheStation()) {
            // Its own code would throw the piece off the grill: it is done here, as the campfire makes it.
            finishLeft(stove);
        }
        send(stove, changed);
    }

    /**
     * Hands every piece laid by hand to Farmer's Delight's way: it cooks in Farmer's Delight's time and pops off the grill when done, a
     * piece done already at once. For a player who cannot turn or take them: one whose client has no Hands-On Delight sees Farmer's
     * Delight's stove, where nothing is taken by hand.
     */
    public static void handToFarmersDelight(BlockEntity stove) {
        Grill grill = grill(stove);
        boolean changed = false;
        int places = places(stove);
        for (int place = 0; place < places; place++) {
            if (grill.byHand(place) && !item(stove, place).isEmpty()) {
                handOver(stove, place);
                changed = true;
            }
        }
        send(stove, changed);
    }

    /**
     * {@code player} used the stove at {@code pos} in the world. One whose client has no Hands-On Delight sees the stove's own block,
     * which gives nothing back by hand: the pieces a cook laid at the station go its way, so they cook and pop off as everything such
     * a player lays does. Not while a cook works at the station.
     */
    public static void usedInTheWorld(Player player, Level level, BlockPos pos) {
        if (player instanceof ServerPlayer server && !Platform.INSTANCE.hasThisMod(server)) {
            BlockEntity stove = level.getBlockEntity(pos);
            if (isStove(stove) && Diegesis.activeStation(server.serverLevel(), pos).map(station -> station.users().isEmpty()).orElse(true)) {
                handToFarmersDelight(stove);
            }
        }
    }

    /**
     * The piece at {@code place} cooks Farmer's Delight's way from now on, a done one comes off at once. It was laid at the station, so
     * it keeps the station's cooking time; with the station turned off that is Farmer's Delight's.
     */
    private static void handOver(BlockEntity stove, int place) {
        if (grill(stove).ready(place)) {
            // Done already: it comes off the grill as Farmer's Delight's food does, instead of cooking on into what the fire makes of it.
            popOff(stove, place);
            return;
        }
        int time = farmersDelightsTime(stove, place);
        top(stove).handson$times()[place] = time <= 1 ? time : HandsOnConfig.scaled(time, HandsOnConfig.stoveTime());
        grill(stove).farmersDelightsWay(place);
    }

    /**
     * The cooking times Farmer's Delight saves with the stove: a piece laid by hand gets one of its own instead of the station's
     * endless one, so that in a world opened without this mod it cooks, or comes off the grill once done, as Farmer's Delight does.
     * With the mod the station's time comes back on the next tick.
     */
    public static int[] savedTimes(BlockEntity stove) {
        int[] times = top(stove).handson$times().clone();
        Grill grill = grill(stove);
        int places = Math.min(times.length, places(stove));
        for (int place = 0; place < places; place++) {
            if (grill.byHand(place)) {
                times[place] = farmersDelightsTime(stove, place);
            }
        }
        return times;
    }

    /** How long Farmer's Delight takes for the piece at {@code place}: its recipe's time, or a tick for one done (nothing cooks it). */
    private static int farmersDelightsTime(BlockEntity stove, int place) {
        Level level = stove.getLevel();
        ItemStack stack = item(stove, place);
        Grill grill = grill(stove);
        if (level == null || stack.isEmpty() || grill.ready(place) || grill.down(place) >= 1.0F && grill.up(place) >= 1.0F) {
            return 1;
        }
        return SkilletCooking.recipe(level, stack)
                .map(recipe -> MazeStove.ticks(stove.getBlockState(), recipe.getResultItem(level.registryAccess()), recipe.getCookingTime()))
                .filter(time -> time > 0).orElse(1);
    }

    /** The drops of Farmer's Delight's cooking this tick are caught when the station has a piece in it; the slots as they were. */
    private static final ThreadLocal<ItemStack[]> BEFORE = new ThreadLocal<>();

    /**
     * Farmer's Delight is about to cook what is due on the grill. A piece the station finished is cooked by its code, so that what
     * other mods add to its stove still happens (quality, experience); what it throws off the grill is caught.
     */
    public static void beforeFarmersDelightCooks(BlockEntity stove) {
        boolean[] now = top(stove).handson$cookingNow();
        boolean any = false;
        for (boolean place : now) {
            any |= place;
        }
        if (!any) {
            return;
        }
        int places = places(stove);
        ItemStack[] before = new ItemStack[places];
        for (int place = 0; place < places; place++) {
            before[place] = item(stove, place).copy();
        }
        BEFORE.set(before);
        CaughtDrops.begin();
    }

    /**
     * Farmer's Delight cooked: each place it emptied threw one item, in the order of the places. A piece the station finished lies
     * back on the grill as what was thrown, to wait for the cook; anything else (food cooked Farmer's Delight's way, an addon's extra
     * drop) is thrown into the world after all, as it would have been.
     */
    public static void afterFarmersDelightCooks(BlockEntity stove) {
        ItemStack[] before = BEFORE.get();
        if (before == null) {
            return;
        }
        BEFORE.remove();
        List<CaughtDrops.Drop> drops = new ArrayList<>(CaughtDrops.end());
        Level level = stove.getLevel();
        boolean[] now = top(stove).handson$cookingNow();
        for (int place = 0; place < before.length; place++) {
            if (!now[place] || before[place].isEmpty() || !item(stove, place).isEmpty()) {
                continue;
            }
            now[place] = false;
            CaughtDrops.Drop drop = dropFor(level, before[place], drops);
            if (drop == null) {
                // Another mod sent the cooked piece somewhere else: the place is free again.
                grill(stove).farmersDelightsWay(place);
                continue;
            }
            grilled(stove, place, drop.stack());
        }
        if (level != null) {
            drops.forEach(drop -> drop.spawn(level));
        }
        // A piece Farmer's Delight did not cook (its recipe for it differs): cooked here, as the campfire makes it.
        finishLeft(stove);
        send(stove, true);
    }

    /** The drop that came of {@code raw}: the first of what its recipe makes, else the first drop left. Taken from {@code drops}. */
    private static CaughtDrops.Drop dropFor(Level level, ItemStack raw, List<CaughtDrops.Drop> drops) {
        if (drops.isEmpty()) {
            return null;
        }
        ItemStack expected = level == null ? ItemStack.EMPTY : SkilletCooking.recipe(level, raw)
                .map(recipe -> recipe.assemble(new SingleRecipeInput(raw.copyWithCount(1)), level.registryAccess())).orElse(ItemStack.EMPTY);
        for (int i = 0; i < drops.size(); i++) {
            if (drops.get(i).stack().is(expected.getItem())) {
                return drops.remove(i);
            }
        }
        return drops.remove(0);
    }

    /** Places still marked to be cooked by Farmer's Delight (it did not run, or did not take them): finished here. */
    private static void finishLeft(BlockEntity stove) {
        Level level = stove.getLevel();
        boolean[] now = top(stove).handson$cookingNow();
        int places = places(stove);
        for (int place = 0; place < places; place++) {
            if (!now[place]) {
                continue;
            }
            now[place] = false;
            ItemStack stack = item(stove, place);
            Optional<CampfireCookingRecipe> recipe = level == null || stack.isEmpty() ? Optional.empty() : SkilletCooking.recipe(level, stack);
            if (recipe.isPresent()) {
                ItemStack done = recipe.get().assemble(new SingleRecipeInput(stack.copyWithCount(1)), level.registryAccess());
                Platform.INSTANCE.fried(done, stack);
                grilled(stove, place, done);
            } else {
                grill(stove).done(place);
            }
        }
    }

    /** The piece at {@code place} is done on both sides and lies there as {@code done}, waiting for the cook. */
    private static void grilled(BlockEntity stove, int place, ItemStack done) {
        setItem(stove, place, done);
        grill(stove).done(place);
        top(stove).handson$progress()[place] = 0;
        top(stove).handson$times()[place] = Integer.MAX_VALUE;
        CompoundTag data = new CompoundTag();
        data.putInt(StoveStation.PLACE, place);
        data.put(StoveStation.STACK, done.saveOptional(stove.getLevel().registryAccess()));
        effect(stove, StoveStation.EFFECT_GRILLED, data);
    }

    /**
     * The stack on the cursor goes onto the grill: with {@code place} -1 one onto every free place, as many as there are; else one onto
     * that place. Returns how many went on. What would run through the bars (an egg cracked open) goes into a skillet, not here.
     */
    public static int place(BlockEntity stove, ItemStack carried, int place) {
        if (!takes(stove, carried)) {
            return 0;
        }
        Grill grill = grill(stove);
        int laid = 0;
        int places = places(stove);
        for (int at = 0; at < places && !carried.isEmpty(); at++) {
            if (place >= 0 && at != place || !item(stove, at).isEmpty()) {
                continue;
            }
            setItem(stove, at, carried.split(1));
            grill.farmersDelightsWay(at);
            grill.layByHand(at);
            top(stove).handson$progress()[at] = 0;
            top(stove).handson$times()[at] = Integer.MAX_VALUE;
            laid++;
        }
        if (laid > 0) {
            send(stove, true);
        }
        return laid;
    }

    /** The cook turns the piece on {@code place}. False with nothing there to turn, or while it is still in the air. */
    public static boolean turn(BlockEntity stove, int place) {
        Level level = stove.getLevel();
        Grill grill = grill(stove);
        ItemStack stack = place >= 0 && place < places(stove) ? item(stove, place) : ItemStack.EMPTY;
        if (level == null || stack.isEmpty() || grill.ready(place) || SkilletCooking.recipe(level, stack).isEmpty()
                || level.getGameTime() - grill.turnedAt(place) < TURN_GAP) {
            return false;
        }
        if (!grill.byHand(place)) {
            // Cooking Farmer's Delight's way: from now on the cook's, from raw as the skillet does.
            grill.farmersDelightsWay(place);
            grill.layByHand(place);
        }
        grill.turn(place, level.getGameTime());
        send(stove, true);
        return true;
    }

    /** The piece on {@code place} back to the cook, raw, half done or done. */
    public static ItemStack take(BlockEntity stove, int place) {
        if (place < 0 || place >= places(stove)) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = item(stove, place).copy();
        if (!taken.isEmpty()) {
            setItem(stove, place, ItemStack.EMPTY);
            grill(stove).farmersDelightsWay(place);
            send(stove, true);
        }
        return taken;
    }

    /** Whether the grill takes {@code stack}: campfire food that stays on the bars. */
    /**
     * Whether the grill would take some of {@code stack} now: it grills it, nothing stands on the stove and a place is free. Opened by use
     * with anything else, the stove leaves it in the hand.
     */
    public static boolean takes(BlockEntity stove, ItemStack stack) {
        Level level = stove.getLevel();
        if (stack.isEmpty() || level == null || isCovered(stove) || !canGrill(level, stack)) {
            return false;
        }
        int places = places(stove);
        for (int at = 0; at < places; at++) {
            if (item(stove, at).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public static boolean canGrill(Level level, ItemStack stack) {
        return !stack.is(KitchenTags.NOT_ON_GRILL) && SkilletCooking.recipe(level, stack).isPresent();
    }

    /**
     * {@code ingredient} narrowed to what stays on the bars: the stove's book shows only what the grill takes, so a recipe whose
     * every item falls through (a fried egg) gives {@link Ingredient#EMPTY}.
     */
    public static Ingredient grillable(Ingredient ingredient) {
        ItemStack[] items = ingredient.getItems();
        List<ItemStack> kept = new ArrayList<>();
        for (ItemStack item : items) {
            if (!item.is(KitchenTags.NOT_ON_GRILL)) {
                kept.add(item);
            }
        }
        if (kept.size() == items.length) {
            return ingredient;
        }
        return kept.isEmpty() ? Ingredient.EMPTY : Ingredient.of(kept.stream());
    }

    /**
     * Whether {@code stack} on the grill is done: grilled at the station and waiting ({@code ready}), or nothing the fire makes of it
     * any more.
     */
    public static boolean isDone(Level level, ItemStack stack, boolean ready) {
        return SkilletCooking.isDone(level, stack, ready);
    }

    /** The piece on {@code place} jumps off the grill, as Farmer's Delight's stove throws what it has cooked. */
    private static void popOff(BlockEntity stove, int place) {
        Level level = stove.getLevel();
        ItemStack done = item(stove, place).copy();
        setItem(stove, place, ItemStack.EMPTY);
        grill(stove).farmersDelightsWay(place);
        if (level != null && !done.isEmpty()) {
            BlockPos pos = stove.getBlockPos();
            level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, done, 0.0, 0.1, 0.0));
        }
    }

    private static void effect(BlockEntity stove, ResourceLocation effect, CompoundTag data) {
        if (stove.getLevel() instanceof ServerLevel server) {
            Diegesis.activeStation(server, stove.getBlockPos()).ifPresent(station -> station.effect(effect, "grill", data));
        }
    }

    /** Saves the stove and tells the clients around: always, or only when a piece got a step further. */
    private static void send(BlockEntity stove, boolean always) {
        boolean due = grill(stove).dueToSend();
        if (!always && !due) {
            return;
        }
        stove.setChanged();
        Level level = stove.getLevel();
        if (level != null) {
            BlockPos pos = stove.getBlockPos();
            level.sendBlockUpdated(pos, stove.getBlockState(), stove.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }
}
