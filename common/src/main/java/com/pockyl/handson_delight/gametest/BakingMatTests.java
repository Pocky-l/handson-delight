package com.pockyl.handson_delight.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

import com.pockyl.handson_delight.HandsOnDelight;
import com.pockyl.handson_delight.KitchenRecipes;
import com.pockyl.handson_delight.RecipeParts;
import com.pockyl.handson_delight.station.BakingMatLogic;
import com.pockyl.handson_delight.station.BakingMatStation;
import com.pockyl.handson_delight.station.KitchenMat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Ube's Delight's baking mat at the station: every recipe it has laid by hand and from the book and rolled to the dish, food taken
 * back, batches, and what hoppers and dispensers do at the mat, which stays its own. Each test passes at once where Ube's Delight is
 * not there.
 */
public final class BakingMatTests {
    private BakingMatTests() {
    }

    private record Setup(PotTests.TestStation station, BakingMatLogic logic, KitchenMat mat, BlockPos pos) {
        void act(Player player, String action, CompoundTag data) {
            logic.onCustomAction(station, player, action, data);
        }

        void put(Player player, boolean all) {
            CompoundTag data = new CompoundTag();
            data.putBoolean(BakingMatStation.ALL, all);
            act(player, BakingMatStation.ACTION_PUT, data);
        }

        void back(Player player, int place) {
            CompoundTag data = new CompoundTag();
            data.putInt(BakingMatStation.PLACE, place);
            act(player, BakingMatStation.ACTION_BACK, data);
        }

        void roll(Player player, int stage, boolean all) {
            CompoundTag data = new CompoundTag();
            data.putInt(BakingMatStation.STAGE, stage);
            data.putBoolean(BakingMatStation.ALL, all);
            act(player, BakingMatStation.ACTION_ROLL, data);
        }

        void fill(Player player, Identifier id, boolean all) {
            CompoundTag data = new CompoundTag();
            data.putString(BakingMatStation.DISH, id.toString());
            data.putBoolean(BakingMatStation.ALL, all);
            act(player, BakingMatStation.ACTION_FILL, data);
        }

        KitchenMat.Baking baking(GameTestHelper helper, String path) {
            KitchenMat.Baking found = mat.handson$bakings().stream().filter(it -> it.id().equals(id("baking_mat/" + path + "_from_baking_mat")))
                    .findFirst().orElse(null);
            helper.assertTrue(found != null, "the mat has " + path);
            return found;
        }
    }

    @SuppressWarnings("removal")
    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(BakingMatStation.MOD_ID, path);
    }

    private static Item ubes(String path) {
        return BuiltInRegistries.ITEM.getValue(id(path));
    }

    private static ItemStack pin() {
        return new ItemStack(ubes("rolling_pin_diamond"));
    }

    /** A mat with the logic the station would make for it; null without Ube's Delight. */
    private static Setup mat(GameTestHelper helper) {
        if (!BakingMatStation.isLoaded()) {
            helper.succeed();
            return null;
        }
        return mat(helper, new BlockPos(1, 2, 1));
    }

    private static Setup mat(GameTestHelper helper, BlockPos at) {
        helper.setBlock(at, Blocks.AIR);
        if (helper.getBlockState(at.below()).isAir()) {
            helper.setBlock(at.below(), Blocks.STONE);
        }
        helper.setBlock(at, BakingMatStation.MAT.get());
        BlockPos pos = helper.absolutePos(at);
        PotTests.TestStation station = new PotTests.TestStation(helper.getLevel(), pos, BakingMatStation.TYPE);
        KitchenMat mat = KitchenMat.of(helper.getLevel().getBlockEntity(pos));
        helper.assertTrue(mat != null, "Ube's Delight's baking mat is a kitchen mat");
        return new Setup(station, new BakingMatLogic(station), mat, pos);
    }

    /** A player who uses things up, as one in survival does. */
    private static Player cook(GameTestHelper helper) {
        Player player = TestPlayers.withTheMod(helper, "baker");
        player.getAbilities().instabuild = false;
        return player;
    }

    private static ItemStack first(Ingredient ingredient) {
        return RecipeParts.items(ingredient)[0].copyWithCount(1);
    }

    private static int count(Player player, ItemStack kind) {
        return player.getInventory().getNonEquipmentItems().stream().filter(stack -> ItemStack.isSameItem(stack, kind)).mapToInt(ItemStack::getCount).sum();
    }

    /**
     * The audit: every recipe the game has, laid from the cursor in its order and backwards, and from the book; rolled stage by stage.
     * The dish and the emptied containers are with the cook, the pin wore once a roll, the mat is empty and free.
     */
    public static void everyBakingMatRecipeIsMade(GameTestHelper helper) {
        Setup setup = mat(helper);
        if (setup == null) {
            return;
        }
        List<KitchenMat.Baking> bakings = setup.mat.handson$bakings();
        long loaded = KitchenRecipes.recipes(helper.getLevel()).stream()
                .filter(recipe -> id("baking_mat").equals(BuiltInRegistries.RECIPE_TYPE.getKey(recipe.value().getType()))).count();
        List<String> failures = new ArrayList<>();
        int made = 0;
        for (KitchenMat.Baking baking : bakings) {
            if (baking.ingredients().stream().anyMatch(ingredient -> RecipeParts.items(ingredient).length == 0)) {
                failures.add(baking.id() + ": food nothing fits");
                continue;
            }
            for (String way : List.of("in order", "backwards", "from the book")) {
                String failure = make(helper, baking, way);
                if (failure != null) {
                    failures.add(baking.id() + " " + way + ": " + failure);
                }
            }
            made++;
        }
        HandsOnDelight.LOGGER.info("[audit] baking mat: {} recipes made of {} loaded", made - failures.size(), loaded);
        helper.assertTrue(failures.isEmpty(), failures.size() + " fail: " + String.join("; ", failures));
        // The client reads them from what it is sent.
        KitchenRecipes.Payload received = TestConnection.sent(helper.getLevel(), KitchenRecipes.payload(helper.getLevel()));
        long sent = received.recipes().stream().filter(recipe -> id("baking_mat").equals(BuiltInRegistries.RECIPE_TYPE.getKey(recipe.value().getType())))
                .count();
        helper.assertTrue(sent == loaded, "the client is sent " + sent + " of " + loaded);
        helper.assertTrue(bakings.size() == loaded && loaded >= 27, "every recipe is read: " + bakings.size() + " of " + loaded);
        helper.succeed();
    }

    private static String make(GameTestHelper helper, KitchenMat.Baking baking, String way) {
        Setup setup = mat(helper, new BlockPos(1, 2, 1));
        Player player = cook(helper);
        List<ItemStack> food = baking.ingredients().stream().map(BakingMatTests::first).collect(Collectors.toCollection(ArrayList::new));
        ItemStack pin = pin();
        if (way.equals("from the book")) {
            player.getInventory().add(pin.copy());
            food.forEach(stack -> player.getInventory().add(stack.copy()));
            setup.fill(player, baking.id(), false);
        } else {
            if (way.equals("backwards")) {
                Collections.reverse(food);
            }
            for (ItemStack stack : food) {
                player.inventoryMenu.setCarried(stack.copy());
                setup.put(player, false);
                if (!player.inventoryMenu.getCarried().isEmpty()) {
                    return stack + " is not taken after " + setup.mat.handson$food();
                }
            }
            player.inventoryMenu.setCarried(pin);
        }
        KitchenMat.Rolling rolling = KitchenMat.rolling(setup.mat, baking.id());
        if (rolling == null || !rolling.baking().id().equals(baking.id()) || rolling.stage() != -1) {
            return "lies there as " + setup.mat.handson$food() + ", which rolls as " + rolling;
        }
        for (int stage = -1; stage < baking.stages().size(); stage++) {
            KitchenMat.Rolling now = KitchenMat.rolling(setup.mat, baking.id());
            if (now == null || now.stage() != stage || now.left() != baking.stages().size() - stage) {
                return "stage " + stage + " expected, there is " + now;
            }
            setup.roll(player, stage, false);
        }
        if (!setup.mat.handson$food().isEmpty() || setup.mat.handson$isWorked()) {
            return "the mat is not empty and free: " + setup.mat.handson$food();
        }
        ItemStack used = way.equals("from the book") ? player.getInventory().getNonEquipmentItems().stream().filter(stack -> stack.is(pin.getItem())).findFirst()
                .orElse(ItemStack.EMPTY) : player.inventoryMenu.getCarried();
        if (used.getDamageValue() != baking.rolls()) {
            return "the pin wore " + used.getDamageValue() + " for " + baking.rolls() + " rolls";
        }
        if (count(player, baking.result()) < baking.result().getCount()) {
            return "the cook got " + count(player, baking.result()) + " " + baking.result();
        }
        for (ItemStack stack : food) {
            Item container = RecipeParts.remainder(stack.getItem());
            long wanted = food.stream().filter(it -> RecipeParts.remainder(it.getItem()) == container).count();
            if (container != null && player.getInventory().countItem(container) < wanted) {
                return "the cook got back " + player.getInventory().countItem(container) + " of " + wanted + " " + container;
            }
        }
        return null;
    }

    /** Food no recipe goes on to is refused; food off the middle leaves no hole, and the mat's own click goes on from there. */
    public static void bakingMatTakesOnlyWhatBakes(GameTestHelper helper) {
        Setup setup = mat(helper);
        if (setup == null) {
            return;
        }
        Player player = cook(helper);
        player.inventoryMenu.setCarried(new ItemStack(Items.COBBLESTONE));
        setup.put(player, false);
        helper.assertTrue(setup.mat.handson$food().isEmpty() && setup.station.effects.containsKey(BakingMatStation.EFFECT_REFUSED),
                "cobblestone bakes nothing");
        player.inventoryMenu.setCarried(new ItemStack(Items.WHEAT, 10));
        setup.put(player, true);
        helper.assertTrue(setup.mat.handson$food().size() == 3 && player.inventoryMenu.getCarried().getCount() == 7,
                "shift lays the three wheat of a bread, got " + setup.mat.handson$food());
        player.inventoryMenu.setCarried(new ItemStack(Items.EGG));
        setup.put(player, false);
        helper.assertTrue(setup.mat.handson$food().size() == 4, "an egg makes it dough");
        player.inventoryMenu.setCarried(ItemStack.EMPTY);
        setup.back(player, 1);
        List<ItemStack> left = setup.mat.handson$food();
        helper.assertTrue(left.size() == 3 && left.get(1).is(Items.EGG) && player.getInventory().countItem(Items.WHEAT) == 1,
                "the wheat of place 1 is back and the egg lies there, got " + left);
        // The mat's own click: another wheat goes on, the pin rolls.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT));
        helper.useBlock(new BlockPos(1, 2, 1), player);
        helper.assertTrue(setup.mat.handson$food().size() == 4, "the mat's own click still lays food, got " + setup.mat.handson$food());
        player.setItemInHand(InteractionHand.MAIN_HAND, pin());
        KitchenMat.Baking dough = KitchenMat.rolling(setup.mat, null).baking();
        helper.useBlock(new BlockPos(1, 2, 1), player);
        helper.assertTrue(setup.mat.handson$food().isEmpty(), "and still rolls");
        helper.runAfterDelay(2, () -> {
            helper.assertItemEntityPresent(dough.result().getItem(), new BlockPos(1, 2, 1), 2.0);
            helper.killAllEntities();
            helper.succeed();
        });
    }

    /** A pick lays what is missing, waits when there is too little, and gives back what does not belong to it. */
    public static void bakingMatBookLaysWhatIsMissing(GameTestHelper helper) {
        Setup setup = mat(helper);
        if (setup == null) {
            return;
        }
        KitchenMat.Baking pasta = setup.baking(helper, "raw_pasta_from_egg");
        KitchenMat.Baking pie = setup.baking(helper, "pumpkin_pie");
        Player player = cook(helper);
        player.inventoryMenu.setCarried(new ItemStack(Items.WHEAT));
        setup.put(player, false);
        player.getInventory().add(new ItemStack(Items.WHEAT, 5));
        setup.fill(player, pasta.id(), false);
        helper.assertTrue(setup.mat.handson$food().size() == 2 && player.getInventory().countItem(Items.WHEAT) == 4,
                "one wheat more, the egg is missing, got " + setup.mat.handson$food());
        player.getInventory().add(new ItemStack(Items.EGG, 2));
        setup.fill(player, pasta.id(), false);
        helper.assertTrue(setup.mat.handson$food().size() == 3 && player.getInventory().countItem(Items.EGG) == 1, "the egg went on");
        player.getInventory().add(new ItemStack(Items.PUMPKIN));
        player.getInventory().add(new ItemStack(Items.SUGAR));
        setup.fill(player, pie.id(), false);
        helper.assertTrue(setup.mat.handson$food().size() == 3 && player.getInventory().countItem(Items.WHEAT) == 6
                && player.getInventory().countItem(Items.PUMPKIN) == 0, "the pasta's food is back, the pie's lies there, got "
                + setup.mat.handson$food());
        helper.succeed();
    }

    /** A batch: one set rolled by hand, the others with it; the pin wears for each, and one that breaks ends it. */
    public static void bakingMatMakesABatch(GameTestHelper helper) {
        Setup setup = mat(helper);
        if (setup == null) {
            return;
        }
        KitchenMat.Baking bread = setup.baking(helper, "bread");
        Player player = cook(helper);
        player.getInventory().add(pin());
        player.getInventory().add(new ItemStack(Items.WHEAT, 64));
        setup.fill(player, bread.id(), true);
        helper.assertTrue(setup.station.state().data().getIntOr(BakingMatStation.BATCH, 0) == 16, "16 sets of the 21 there are");
        setup.roll(player, -1, false);
        helper.assertTrue(count(player, new ItemStack(Items.BREAD)) >= 16 && player.getInventory().countItem(Items.WHEAT) == 16,
                "16 breads or more, 16 wheat left; got " + count(player, new ItemStack(Items.BREAD)) + ", "
                        + player.getInventory().countItem(Items.WHEAT));
        helper.assertTrue(player.getInventory().getItem(0).getDamageValue() == 16, "the pin wore 16");
        helper.assertTrue(setup.station.state().data().getIntOr(BakingMatStation.BATCH, 0) == 1, "one batch only");

        Player other = cook(helper);
        ItemStack worn = pin();
        worn.setDamageValue(worn.getMaxDamage() - 6);
        other.getInventory().add(worn.copy());
        KitchenMat.Baking ensaymada = setup.baking(helper, "ensaymada_raw");
        ensaymada.ingredients().forEach(ingredient -> other.getInventory().add(first(ingredient).copyWithCount(1)));
        ensaymada.ingredients().forEach(ingredient -> other.getInventory().add(first(ingredient).copyWithCount(1)));
        setup.fill(other, ensaymada.id(), true);
        setup.roll(other, -1, true);
        helper.assertTrue(other.getInventory().getItem(0).isEmpty() || !other.getInventory().getItem(0).is(worn.getItem()), "the pin broke");
        KitchenMat.Rolling left = KitchenMat.dough(setup.mat);
        helper.assertTrue(left != null && left.stage() == 0 && count(other, ensaymada.result()) >= 2,
                "five rolls made one set, the sixth began the next, which waits on the mat; got " + left);
        // Leaving keeps the dough, and nothing goes in or out by hand.
        setup.logic.onClose(setup.station, other);
        setup.back(other, 0);
        helper.assertTrue(KitchenMat.dough(setup.mat) != null, "the dough stays");
        helper.succeed();
    }

    /** Two clicks at once roll once; a stage somebody else rolled is not rolled again. A full inventory drops what does not fit. */
    public static void bakingMatRollsWhatTheCookSaw(GameTestHelper helper) {
        Setup setup = mat(helper);
        if (setup == null) {
            return;
        }
        KitchenMat.Baking pandesal = setup.baking(helper, "pandesal_raw");
        Player player = cook(helper);
        // Where the mat is: what drops in an unloaded chunk is found by nobody.
        player.setPos(setup.pos.getX() + 0.5, setup.pos.getY() + 1.0, setup.pos.getZ() + 0.5);
        pandesal.ingredients().forEach(ingredient -> player.getInventory().add(first(ingredient)));
        setup.fill(player, pandesal.id(), false);
        setup.roll(player, -1, false);
        helper.assertTrue(!setup.mat.handson$isWorked(), "without a pin nothing is rolled");
        for (int slot = 0; slot < 36; slot++) {
            player.getInventory().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        }
        player.inventoryMenu.setCarried(pin());
        setup.roll(player, -1, false);
        setup.roll(player, -1, false);
        KitchenMat.Rolling dough = KitchenMat.dough(setup.mat);
        helper.assertTrue(dough != null && dough.stage() == 0, "one roll, got " + dough);
        // A hopper pushed food in beside the dough: the next roll would have wiped it off.
        List<ItemStack> with = setup.mat.handson$food();
        with.add(new ItemStack(Items.DIAMOND));
        setup.mat.handson$lay(with);
        setup.roll(player, 0, true);
        helper.assertTrue(setup.mat.handson$food().isEmpty() && !setup.mat.handson$isWorked(), "rolled to the end");
        int dropped = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(player.blockPosition()).inflate(4.0),
                it -> it.getItem().is(pandesal.result().getItem()) || it.getItem().is(Items.DIAMOND)).size();
        helper.assertTrue(dropped >= 2, "the pandesal and the diamond drop at the full cook, got " + dropped);
        helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(player.blockPosition()).inflate(4.0)).forEach(net.minecraft.world.entity.Entity::discard);
        helper.succeed();
    }

    /** A hopper lays food, a dispenser's pin rolls it, and what is made is thrown beside the mat as ever, not to anybody. */
    public static void bakingMatIsFedAndRolledByMachines(GameTestHelper helper) {
        Setup setup = mat(helper);
        if (setup == null) {
            return;
        }
        BlockPos above = new BlockPos(1, 3, 1);
        helper.setBlock(above, Blocks.HOPPER);
        helper.getBlockEntity(above, HopperBlockEntity.class).setItem(0, new ItemStack(Items.WHEAT, 3));
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(setup.mat.handson$food().size() == 3, "the hopper laid three wheat, got " + setup.mat.handson$food());
            // As its dispenser behaviour rolls: with nobody.
            helper.assertTrue(setup.mat.handson$roll(pin(), null), "the dispenser's pin rolls");
            helper.assertTrue(setup.mat.handson$food().isEmpty(), "the bread is off the mat");
            helper.assertItemEntityPresent(Items.BREAD, new BlockPos(1, 2, 1), 2.0);
            helper.killAllEntities();
            helper.succeed();
        });
    }

    /** The dough taken out by a hopper leaves the mat marked as worked, where its own click takes nothing more: food frees it. */
    public static void bakingMatIsFreedWhenItsDoughIsGone(GameTestHelper helper) {
        Setup setup = mat(helper);
        if (setup == null) {
            return;
        }
        KitchenMat.Baking pandesal = setup.baking(helper, "pandesal_raw");
        setup.mat.handson$lay(pandesal.ingredients().stream().map(BakingMatTests::first).toList());
        setup.mat.handson$roll(pin(), null);
        helper.assertTrue(setup.mat.handson$isWorked(), "dough lies there");
        setup.mat.handson$lay(List.of());
        Player player = cook(helper);
        player.inventoryMenu.setCarried(new ItemStack(Items.WHEAT));
        setup.put(player, false);
        helper.assertTrue(!setup.mat.handson$isWorked() && setup.mat.handson$food().size() == 1, "the mat is free and takes food");
        helper.killAllEntities();
        helper.succeed();
    }

    /** What opens the station: an empty hand, food, a pin; sneaking or a block of stone keeps the mat's own use. */
    public static void bakingMatOpensForTheCook(GameTestHelper helper) {
        Setup setup = mat(helper);
        if (setup == null) {
            return;
        }
        Player player = cook(helper);
        for (ItemStack held : List.of(ItemStack.EMPTY, new ItemStack(Items.WHEAT), pin(), new ItemStack(Items.WATER_BUCKET))) {
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
            helper.assertTrue(BakingMatStation.opens(player, setup.pos, setup.station.blockState()), held + " opens the mat");
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
        helper.assertTrue(!BakingMatStation.opens(player, setup.pos, setup.station.blockState()), "stone does not");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        helper.assertTrue(!BakingMatStation.opens(player, setup.pos, setup.station.blockState()), "sneaking does not");
        helper.succeed();
    }
}
