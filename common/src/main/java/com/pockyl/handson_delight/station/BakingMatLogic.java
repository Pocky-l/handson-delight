package com.pockyl.handson_delight.station;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import com.pockyl.diegesis.api.state.SlotRef;
import com.pockyl.diegesis.api.station.StationContext;
import com.pockyl.diegesis.api.station.StationLogic;
import com.pockyl.handson_delight.ItemNbt;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The baking mat's actions at the station: food on, food off, a roll, a recipe from the book. Each roll is the mat's own
 * ({@link KitchenMat}); what it throws out goes to the cook.
 */
public final class BakingMatLogic implements StationLogic {
    /** The most dishes' worth of food one pick with shift makes, as the cutting board cuts at once. */
    public static final int MOST = 16;

    private final KitchenMat mat;
    /** The recipe picked in the book while its food lies there, how many sets its last roll makes, and for whom. */
    private Identifier picked;
    private int batch = 1;
    private UUID batchFor;

    public BakingMatLogic(StationContext station) {
        mat = KitchenMat.of(station.blockEntity());
    }

    /** Nothing goes in by the library's own moves: every stack comes through {@code put}, the hand's slot stays empty. */
    @Override
    public boolean mayPlace(StationContext station, Player player, SlotRef slot, ItemStack stack) {
        return false;
    }

    @Override
    public boolean mayTake(StationContext station, Player player, SlotRef slot) {
        return false;
    }

    @Override
    public void onClose(StationContext station, Player player) {
        if (player.getUUID().equals(batchFor)) {
            setBatch(station, 1, null);
        }
    }

    @Override
    public void onCustomAction(StationContext station, Player player, String action, CompoundTag data) {
        if (mat == null) {
            return;
        }
        int from = data.contains(BakingMatStation.FROM) ? data.getIntOr(BakingMatStation.FROM, 0) : -1;
        boolean all = data.getBooleanOr(BakingMatStation.ALL, false);
        if (mat.handson$isWorked() && KitchenMat.dough(mat) == null) {
            // The dough went out through a hopper: the mat is free again.
            mat.handson$release();
        }
        switch (action) {
            case BakingMatStation.ACTION_PUT -> put(station, player, from, all);
            case BakingMatStation.ACTION_BACK -> back(station, player, data.getIntOr(BakingMatStation.PLACE, 0));
            case BakingMatStation.ACTION_ROLL -> roll(station, player, data.getIntOr(BakingMatStation.STAGE, 0), all);
            case BakingMatStation.ACTION_FILL -> fill(station, player, data.getStringOr(BakingMatStation.DISH, ""), all);
            default -> {
            }
        }
    }

    private void setBatch(StationContext station, int sets, Player cook) {
        batch = sets;
        batchFor = sets > 1 && cook != null ? cook.getUUID() : null;
        CompoundTag data = station.state().data();
        if (Math.max(1, data.getIntOr(BakingMatStation.BATCH, 0)) != sets) {
            data.putInt(BakingMatStation.BATCH, sets);
            station.state().setData(data);
        }
    }

    /**
     * One of the stack goes on, with {@code all} as many as it takes until what lies there can be rolled; for the recipe picked in
     * the book as many as that one takes.
     */
    private void put(StationContext station, Player player, int from, boolean all) {
        ItemStack held = held(player, from);
        if (held.isEmpty()) {
            return;
        }
        KitchenMat.Baking wanted = baking(picked);
        List<ItemStack> food = mat.handson$food();
        int place = food.size();
        List<ItemStack> laid = new ArrayList<>();
        while (!held.isEmpty() && KitchenMat.takes(mat, held)) {
            ItemStack one = held.copyWithCount(1);
            if (all && !laid.isEmpty() && (KitchenMat.rolling(mat, picked) != null || wanted != null && !goesOnTo(wanted, food, one))) {
                break;
            }
            food.add(one);
            laid.add(one.copy());
            mat.handson$lay(food);
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            if (!all) {
                break;
            }
        }
        putBack(player, from, held);
        if (laid.isEmpty()) {
            refused(station, held);
            return;
        }
        setBatch(station, 1, null);
        laid(station, List.of(), laid, place);
    }

    private static boolean goesOnTo(KitchenMat.Baking wanted, List<ItemStack> food, ItemStack one) {
        List<ItemStack> with = new ArrayList<>(food);
        with.add(one);
        return KitchenMat.missing(wanted, food) == null || KitchenMat.missing(wanted, with) != null;
    }

    /** The food at a place goes back to the cook, and the last one takes its place: the mat's own click wants no hole. */
    private void back(StationContext station, Player player, int place) {
        List<ItemStack> food = mat.handson$food();
        if (place < 0 || place >= food.size() || KitchenMat.dough(mat) != null) {
            return;
        }
        ItemStack off = food.get(place);
        ItemStack last = food.remove(food.size() - 1);
        if (place < food.size()) {
            food.set(place, last);
        }
        mat.handson$lay(food);
        if (!player.getAbilities().instabuild) {
            give(player, off.copy());
        }
        setBatch(station, 1, null);
        CompoundTag data = new CompoundTag();
        data.putInt(BakingMatStation.PLACE, place);
        data.put(BakingMatStation.STACK, ItemNbt.save(off, station.level().registryAccess()));
        station.effect(BakingMatStation.EFFECT_BACK, "mat", data);
    }

    /**
     * The pin went over what lies there: one roll of the mat's, with {@code all} every roll to the dish. {@code stage} is what the cook
     * saw lying there, so that two clicks at once, or two cooks, do not roll twice. The dish and the emptied buckets go to the cook.
     * After the last roll of a batch the other sets are made the same way from the inventory, while the pin holds.
     */
    private void roll(StationContext station, Player player, int stage, boolean all) {
        KitchenMat.Rolling now = KitchenMat.rolling(mat, picked);
        if (now == null || now.stage() != stage) {
            return;
        }
        KitchenMat.Baking baking = now.baking();
        ItemStack carried = held(player, -1);
        boolean onCursor = baking.pin().test(carried);
        int slot = onCursor || !carried.isEmpty() ? -1 : pinSlot(player.getInventory(), baking);
        if (!onCursor && slot < 0) {
            if (!carried.isEmpty()) {
                refused(station, carried);
            }
            return;
        }
        ItemStack pin = onCursor ? carried : player.getInventory().getItem(slot);
        List<ItemStack> got = new ArrayList<>();
        if (stage >= 0) {
            // Food a hopper pushed in beside the dough: the next roll would wipe it off.
            List<ItemStack> food = mat.handson$food();
            if (food.size() > 1) {
                got.addAll(food.subList(1, food.size()));
                mat.handson$lay(food.subList(0, 1));
            }
        }
        int rolled = rolls(player, baking, pin, all ? now.left() : 1, false, got);
        boolean done = rolled == now.left();
        if (done && batch > 1 && player.getUUID().equals(batchFor)) {
            for (int set = 1; set < batch && !pin.isEmpty(); set++) {
                List<ItemStack> food = fromInventory(player, baking.ingredients(), true);
                if (food.size() < baking.ingredients().size()) {
                    break;
                }
                mat.handson$lay(food);
                if (rolls(player, baking, pin, baking.rolls(), true, got) < baking.rolls()) {
                    break;
                }
            }
        }
        putBack(player, slot, pin);
        if (rolled == 0) {
            return;
        }
        if (done) {
            setBatch(station, 1, null);
        }
        ListTag told = new ListTag();
        for (ItemStack stack : merged(got)) {
            told.add(ItemNbt.save(stack, station.level().registryAccess()));
        }
        for (ItemStack stack : got) {
            give(player, stack.copy());
        }
        List<ItemStack> left = mat.handson$food();
        CompoundTag data = new CompoundTag();
        data.put(BakingMatStation.STACK, ItemNbt.save(left.isEmpty() ? ItemStack.EMPTY : left.get(0), station.level().registryAccess()));
        data.put(BakingMatStation.STACKS, told);
        station.effect(BakingMatStation.EFFECT_ROLLED, "mat", data);
    }

    /** Up to {@code times} rolls, what they throw out into {@code got}; how many the mat did. Only the first is heard unless {@code quiet}. */
    private int rolls(Player player, KitchenMat.Baking baking, ItemStack pin, int times, boolean quiet, List<ItemStack> got) {
        mat.handson$prefer(baking.id());
        for (int i = 0; i < times; i++) {
            if (pin.isEmpty()) {
                return i;
            }
            List<ItemStack> thrown = CaughtDrops.catching(quiet || i > 0, () -> mat.handson$roll(pin, player));
            if (thrown == null) {
                return i;
            }
            got.addAll(thrown);
        }
        return times;
    }

    /**
     * A recipe picked in the book: its food is laid from the inventory. Food already there that belongs to it stays, else it all goes
     * back to the cook first; without enough for the whole recipe what there is goes on and the mat waits for the rest. With
     * {@code all} the last roll makes as many as the inventory has food for, up to {@link #MOST}. Dough being worked stays.
     */
    private void fill(StationContext station, Player player, String id, boolean all) {
        KitchenMat.Baking baking = baking(Identifier.tryParse(id));
        if (baking == null || KitchenMat.dough(mat) != null) {
            return;
        }
        picked = baking.id();
        List<ItemStack> food = mat.handson$food();
        List<ItemStack> off = List.of();
        List<Ingredient> missing = KitchenMat.missing(baking, food);
        if (missing == null) {
            off = List.copyOf(food);
            if (!player.getAbilities().instabuild) {
                off.forEach(stack -> give(player, stack.copy()));
            }
            food.clear();
            missing = baking.ingredients();
        }
        int place = food.size();
        List<ItemStack> laid = fromInventory(player, missing, false);
        food.addAll(laid);
        mat.handson$lay(food);
        boolean whole = food.size() == baking.ingredients().size();
        setBatch(station, all && whole ? 1 + sets(player.getInventory(), baking) : 1, player);
        if (!laid.isEmpty() || !off.isEmpty()) {
            laid(station, off, laid, place);
        } else if (!whole) {
            refused(station, baking.result());
        }
    }

    /**
     * One of each of {@code wanted} out of the inventory, those it has; with {@code whole} all of them or none. In creative nothing is
     * used up.
     */
    private static List<ItemStack> fromInventory(Player player, List<Ingredient> wanted, boolean whole) {
        Inventory inventory = player.getInventory();
        List<ItemStack> copies = new ArrayList<>();
        inventory.getNonEquipmentItems().forEach(stack -> copies.add(stack.copy()));
        List<ItemStack> found = new ArrayList<>();
        for (Ingredient ingredient : wanted) {
            ItemStack from = copies.stream().filter(stack -> !stack.isEmpty() && ingredient.test(stack)).findFirst().orElse(null);
            if (from != null) {
                found.add(from.split(1));
            } else if (whole) {
                return List.of();
            }
        }
        if (!player.getAbilities().instabuild) {
            for (int slot = 0; slot < copies.size(); slot++) {
                int used = inventory.getNonEquipmentItems().get(slot).getCount() - copies.get(slot).getCount();
                if (used > 0) {
                    inventory.removeItem(slot, used);
                }
            }
        }
        return found;
    }

    /** How many more whole sets of {@code baking} the inventory holds, as many as a batch still takes. */
    private static int sets(Inventory inventory, KitchenMat.Baking baking) {
        List<ItemStack> left = new ArrayList<>();
        inventory.getNonEquipmentItems().forEach(stack -> left.add(stack.copy()));
        for (int sets = 0; sets < MOST - 1; sets++) {
            for (Ingredient ingredient : baking.ingredients()) {
                ItemStack from = left.stream().filter(stack -> !stack.isEmpty() && ingredient.test(stack)).findFirst().orElse(null);
                if (from == null) {
                    return sets;
                }
                from.shrink(1);
            }
        }
        return MOST - 1;
    }

    private KitchenMat.Baking baking(Identifier id) {
        return id == null ? null : mat.handson$bakings().stream().filter(baking -> baking.id().equals(id)).findFirst().orElse(null);
    }

    /** The first inventory slot, the main hand's before all others, with a pin that rolls {@code baking}; the off hand counts too. */
    public static int pinSlot(Inventory inventory, KitchenMat.Baking baking) {
        if (baking.pin().test(inventory.getSelectedItem())) {
            return inventory.getSelectedSlot();
        }
        if (baking.pin().test(inventory.getItem(Inventory.SLOT_OFFHAND))) {
            return Inventory.SLOT_OFFHAND;
        }
        for (int slot = 0; slot < inventory.getNonEquipmentItems().size(); slot++) {
            if (baking.pin().test(inventory.getNonEquipmentItems().get(slot))) {
                return slot;
            }
        }
        return -1;
    }

    private static List<ItemStack> merged(List<ItemStack> stacks) {
        List<ItemStack> kinds = new ArrayList<>();
        for (ItemStack stack : stacks) {
            ItemStack same = kinds.stream().filter(kind -> ItemStack.isSameItemSameComponents(kind, stack)).findFirst().orElse(null);
            if (same == null) {
                kinds.add(stack.copy());
            } else {
                // Only told to the clients: a byte carries the count.
                same.setCount(Math.min(127, same.getCount() + stack.getCount()));
            }
        }
        return kinds;
    }

    /** To the cook; what does not fit drops at their feet. */
    private static void give(Player player, ItemStack stack) {
        if (!stack.isEmpty() && !player.getInventory().add(stack)) {
            player.drop(stack, false, Prediction.SERVER_ONLY);
        }
    }

    private static void laid(StationContext station, List<ItemStack> off, List<ItemStack> on, int place) {
        CompoundTag data = new CompoundTag();
        data.put(BakingMatStation.OFF, list(station, off));
        data.put(BakingMatStation.STACKS, list(station, on));
        data.putInt(BakingMatStation.PLACE, place);
        station.effect(BakingMatStation.EFFECT_LAID, "mat", data);
    }

    private static ListTag list(StationContext station, List<ItemStack> stacks) {
        ListTag list = new ListTag();
        stacks.forEach(stack -> list.add(ItemNbt.save(stack, station.level().registryAccess())));
        return list;
    }

    private static void refused(StationContext station, ItemStack stack) {
        CompoundTag data = new CompoundTag();
        data.put(BakingMatStation.STACK, ItemNbt.save(stack.copyWithCount(1), station.level().registryAccess()));
        station.effect(BakingMatStation.EFFECT_REFUSED, "mat", data);
    }

    /** What the cook works with: the stack on the cursor, or the one in inventory slot {@code from}. */
    private static ItemStack held(Player player, int from) {
        if (from >= Inventory.INVENTORY_SIZE) {
            return ItemStack.EMPTY;
        }
        return from >= 0 ? player.getInventory().getItem(from) : player.inventoryMenu.getCarried();
    }

    /** What is left of the stack goes back where it came from; a slot it left empty keeps what came into it meanwhile. */
    private static void putBack(Player player, int from, ItemStack left) {
        ItemStack kept = left.isEmpty() ? ItemStack.EMPTY : left;
        if (from >= 0) {
            if (!left.isEmpty() || player.getInventory().getItem(from) == left) {
                player.getInventory().setItem(from, kept);
            }
        } else {
            player.inventoryMenu.setCarried(kept);
        }
    }
}
