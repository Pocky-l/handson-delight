package com.pockyl.handson_delight;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import com.pockyl.diegesis.api.Diegesis;
import com.pockyl.diegesis.api.station.StationContext;
import com.pockyl.diegesis.api.station.StationListener;
import com.pockyl.handson_delight.platform.Platform;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Farmer's Delight Meal Mastery at the stations. It credits a dish that comes into the cook's inventory while a cooking screen is open,
 * or within a second of a click on a cooking block. A station opens no screen, and its dish is taken long after that click, so nothing
 * cooked at one counted. While somebody works at a station of this mod, this credits what they take there, once, and leaves Meal
 * Mastery's own second after the click out; its mastery also speeds up the pot, the skillet and the stove as with their screens open.
 *
 * <p>Reached by name: the same mod is there for Forge and for Fabric. When a build of it lacks what this uses, it is left alone.
 */
public final class MealMastery {
    public static final String MOD_ID = "mealmastery";

    private static final Map<UUID, Work> AT_WORK = new HashMap<>();
    private static Mod mod;

    private MealMastery() {
    }

    /** What a cook had on them in the last tick, and what of it went into the station since they came. */
    private static final class Work {
        private final ServerPlayer player;
        private final BlockPos pos;
        private Map<ResourceLocation, Integer> had;
        /** Dishes the cook put in or down: taking them back is no cooking. */
        private final Map<ResourceLocation, Integer> lent = new HashMap<>();
        private final Set<ResourceLocation> used = new HashSet<>();
        private boolean left;

        private Work(ServerPlayer player, BlockPos pos) {
            this.player = player;
            this.pos = pos;
            this.had = count(player);
        }
    }

    public static void register() {
        if (!Platform.INSTANCE.isLoaded(MOD_ID)) {
            return;
        }
        try {
            mod = new Mod();
        } catch (ReflectiveOperationException | LinkageError e) {
            HandsOnDelight.LOGGER.warn("This build of Meal Mastery is not known: cooking at the stations gives no mastery", e);
            return;
        }
        Diegesis.addListener(new StationListener() {
            @Override
            public void onOpen(StationContext station, Player player) {
                if (player instanceof ServerPlayer cook && station.type().id().getNamespace().equals(HandsOnDelight.MOD_ID)) {
                    opened(cook, station.pos());
                }
            }

            @Override
            public void onClose(StationContext station, Player player) {
                Work work = AT_WORK.get(player.getUUID());
                if (work != null && work.player == player && work.pos.equals(station.pos())) {
                    // What comes back to the cook as they leave still comes in this tick.
                    work.left = true;
                }
            }
        });
    }

    /** A cook starts to work at the station at {@code pos}. */
    public static void opened(ServerPlayer player, BlockPos pos) {
        AT_WORK.put(player.getUUID(), new Work(player, pos.immutable()));
    }

    /** Every server tick, before the players' actions of that tick. */
    public static void tick() {
        if (AT_WORK.isEmpty()) {
            return;
        }
        try {
            AT_WORK.values().removeIf(work -> {
                if (work.player.isRemoved() || work.player.hasDisconnected()) {
                    return true;
                }
                settle(work);
                return work.left;
            });
        } catch (UnsupportedOperationException e) {
            HandsOnDelight.LOGGER.warn("Meal Mastery could not be told what was cooked at a station: no more of it in this session", e);
            AT_WORK.clear();
            mod = null;
        }
    }

    /** The server stops: nobody is at work. */
    public static void clear() {
        AT_WORK.clear();
    }

    private static void settle(Work work) {
        if (mod == null) {
            return;
        }
        ServerPlayer player = work.player;
        BlockState state = player.level().getBlockState(work.pos);
        Object method = mod.methodOf(state);
        mod.forgetClick(player, work.pos);
        Map<ResourceLocation, Integer> now = count(player);
        Map<ResourceLocation, Integer> had = work.had;
        work.had = now;
        had.forEach((id, count) -> {
            int gone = count - now.getOrDefault(id, 0);
            if (gone > 0) {
                work.used.add(id);
                work.lent.merge(id, gone, Integer::sum);
            }
        });
        now.forEach((id, count) -> {
            int come = count - had.getOrDefault(id, 0);
            if (come <= 0) {
                return;
            }
            int back = Math.min(come, work.lent.getOrDefault(id, 0));
            if (back > 0) {
                work.lent.merge(id, -back, Integer::sum);
            }
            if (come > back && !player.isCreative()) {
                mod.credit(player, id, come - back, method, work.used);
            }
        });
        mod.speedUp(player, work.pos, method);
    }

    /** Everything on the cook, the stack on the cursor included. */
    private static Map<ResourceLocation, Integer> count(ServerPlayer player) {
        Map<ResourceLocation, Integer> counts = new HashMap<>();
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            add(counts, inventory.getItem(slot));
        }
        add(counts, player.containerMenu.getCarried());
        return counts;
    }

    private static void add(Map<ResourceLocation, Integer> counts, ItemStack stack) {
        if (!stack.isEmpty()) {
            counts.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()), stack.getCount(), Integer::sum);
        }
    }

    /** Meal Mastery's own code, by name. */
    private static final class Mod {
        private final Method dish;
        private final Method usesMethod;
        private final Method primaryMethod;
        private final Method methodFor;
        private final Method describe;
        private final Method forget;
        private final Method credit;
        private final Method speed;
        private final Constructor<?> newCredit;
        private final Object source;

        private Mod() throws ReflectiveOperationException {
            Class<?> cookingMethod = named("recipe.CookingMethod");
            Class<?> entry = named("recipe.MealEntry");
            Class<?> culinaryCredit = named("tracking.CulinaryCredit");
            Class<?> sources = named("tracking.CulinaryCredit$Source");
            Class<?> tracker = named("tracking.CookingTracker");
            dish = named("api.MealMasteryApi").getMethod("dish", ResourceLocation.class);
            usesMethod = entry.getMethod("usesMethod", cookingMethod);
            primaryMethod = entry.getMethod("primaryMethod");
            methodFor = named("tracking.WorkstationRegistry").getMethod("methodFor", BlockState.class);
            describe = tracker.getMethod("describe", ServerPlayer.class, long.class);
            forget = tracker.getMethod("forget", ServerPlayer.class);
            credit = named("progression.ProgressionService").getMethod("credit", culinaryCredit);
            speed = named("progression.CookingSpeed").getMethod("tick", ServerPlayer.class, BlockPos.class, cookingMethod,
                    AbstractContainerMenu.class);
            newCredit = culinaryCredit.getConstructor(ServerPlayer.class, ResourceLocation.class, int.class, cookingMethod, sources,
                    Set.class, boolean.class);
            source = sources.getField("INTERACTION").get(null);
        }

        private static Class<?> named(String name) throws ClassNotFoundException {
            return Class.forName("com.xirc.mealmastery." + name);
        }

        /** How things are cooked at a block; null for one it does not know. */
        private Object methodOf(BlockState state) {
            return call(methodFor, null, state);
        }

        /** Its own second after the click on this block would credit a dish taken in it once more. */
        private void forgetClick(ServerPlayer player, BlockPos pos) {
            String tracked = (String) call(describe, null, player, (long) player.getServer().getTickCount());
            if (tracked.contains("window at " + pos.toShortString() + " ")) {
                call(forget, null, player);
            }
        }

        private void credit(ServerPlayer player, ResourceLocation id, int amount, Object method, Set<ResourceLocation> used) {
            Object entry = call(dish, null, id);
            if (entry == null) {
                return;
            }
            // A dish put together on the cutting board is no cut, one of an addon's pot has a method of that addon.
            Object how = method != null && (Boolean) call(usesMethod, entry, method) ? method : call(primaryMethod, entry);
            try {
                call(credit, null, newCredit.newInstance(player, id, amount, how, source, used, false));
            } catch (ReflectiveOperationException e) {
                throw new UnsupportedOperationException(e);
            }
        }

        private void speedUp(ServerPlayer player, BlockPos pos, Object method) {
            if (method != null) {
                call(speed, null, player, pos, method, null);
            }
        }

        private static Object call(Method method, Object on, Object... with) {
            try {
                return method.invoke(on, with);
            } catch (ReflectiveOperationException e) {
                throw new UnsupportedOperationException(e);
            }
        }
    }
}
