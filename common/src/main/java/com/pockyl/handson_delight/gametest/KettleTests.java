package com.pockyl.handson_delight.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.pockyl.diegesis.api.state.SlotRef;
import com.pockyl.handson_delight.HandsOnConfig;
import com.pockyl.handson_delight.client.KettleSight;
import com.pockyl.handson_delight.platform.Platform;
import com.pockyl.handson_delight.station.StationRecipes;
import com.pockyl.handson_delight.station.KettleLogic;
import com.pockyl.handson_delight.station.KettleStation;
import com.pockyl.handson_delight.station.KitchenKettle;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Farmer's Respite's kettle at the station: its lid off and on as the block's own state, water poured in at the opening, green tea
 * brewed over a campfire as the kettle brews it, drinks poured from the spout. Each test passes at once where Farmer's Respite is not
 * there.
 */
public final class KettleTests {
    private static final String GREEN_TEA = "farmersrespite:brewing/green_tea";

    private KettleTests() {
    }

    @SuppressWarnings("removal")
    private static Item respite(String path) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(KettleStation.MOD_ID, path));
    }

    private record Setup(PotTests.TestStation station, KettleLogic logic, KitchenKettle kettle) {
    }

    /** A kettle over a lit campfire, with the logic the station would make for it; null without Farmer's Respite. */
    private static Setup kettle(GameTestHelper helper, boolean heated) {
        if (!Platform.INSTANCE.isLoaded(KettleStation.MOD_ID)) {
            helper.succeed();
            return null;
        }
        BlockPos at = new BlockPos(1, 2, 1);
        helper.setBlock(at.below(), heated ? Blocks.CAMPFIRE : Blocks.STONE);
        helper.setBlock(at, KettleStation.KETTLE.get());
        BlockPos pos = helper.absolutePos(at);
        PotTests.TestStation station = new PotTests.TestStation(helper.getLevel(), pos, KettleStation.TYPE);
        KitchenKettle kettle = KitchenKettle.of(helper.getLevel().getBlockEntity(pos));
        helper.assertTrue(kettle != null, "the kettle is a kitchen kettle");
        return new Setup(station, new KettleLogic(station), kettle);
    }

    private static CompoundTag at(String where, boolean all) {
        CompoundTag data = new CompoundTag();
        data.putString(KettleStation.AT, where);
        data.putBoolean(KettleStation.ALL, all);
        return data;
    }

    private static void lid(Setup setup, Player player, boolean open) {
        CompoundTag data = new CompoundTag();
        data.putBoolean(KettleStation.OPEN, open);
        setup.logic.onCustomAction(setup.station, player, KettleStation.ACTION_LID, data);
    }

    private static void pourWater(Setup setup, Player player) {
        player.inventoryMenu.setCarried(new ItemStack(Items.WATER_BUCKET));
        setup.logic.onCustomAction(setup.station, player, KettleStation.ACTION_USE, at(KettleStation.MOUTH, false));
    }

    /** Every brewing recipe the game has, its leaves thrown in or picked in the book: see {@link StationAudit}. */
    public static void everyKettleRecipeFromItsLeavesThrownIn(GameTestHelper helper) {
        Setup setup = kettle(helper, false);
        if (setup == null) {
            return;
        }
        StationAudit.audit(helper, "kettle", StationRecipes.candidates(setup.kettle.handson$recipes(), KitchenKettle.Brewing::id,
                KitchenKettle.Brewing::ingredients), KitchenKettle.Brewing::base, setup.kettle.handson$ingredients());
    }

    /**
     * The lid is the kettle block's own: on, nothing is poured or dropped in at the top; taken off at the station, the block stands
     * open, and water and leaves go in.
     */
    public static void theLidIsTheBlocksOwn(GameTestHelper helper) {
        Setup setup = kettle(helper, false);
        if (setup == null) {
            return;
        }
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        helper.assertFalse(KettleStation.isOpen(helper.getLevel().getBlockState(setup.station.pos())), "a kettle is placed with its lid on");
        pourWater(setup, player);
        helper.assertTrue(setup.kettle.handson$amount() == 0 && player.inventoryMenu.getCarried().is(Items.WATER_BUCKET),
                "nothing is poured in through the lid");
        helper.assertFalse(setup.logic.mayPlace(setup.station, player, SlotRef.of(KettleStation.INGREDIENTS, 0),
                new ItemStack(respite("green_tea_leaves"))), "nor dropped in");
        lid(setup, player, true);
        helper.assertTrue(KettleStation.isOpen(helper.getLevel().getBlockState(setup.station.pos())), "the block stands open");
        setup.logic.onCustomAction(setup.station, player, KettleStation.ACTION_USE, at(KettleStation.MOUTH, false));
        helper.assertTrue(setup.kettle.handson$fluid() == Fluids.WATER && setup.kettle.handson$amount() == 1000,
                "with the lid off the water goes in, got " + setup.kettle.handson$amount());
        helper.assertTrue(player.inventoryMenu.getCarried().is(Items.BUCKET), "the empty bucket stays in the hand");
        helper.assertTrue(setup.logic.mayPlace(setup.station, player, SlotRef.of(KettleStation.INGREDIENTS, 0),
                new ItemStack(respite("green_tea_leaves"))), "leaves go in");
        helper.assertFalse(setup.logic.mayPlace(setup.station, player, SlotRef.of(KettleStation.INGREDIENTS, 0),
                new ItemStack(Items.GLASS_BOTTLE)), "a bottle is filled, not dropped in");
        setup.logic.tick(setup.station);
        helper.assertTrue(setup.station.state().getControl(KettleStation.LID) > 0.5F, "the station shows the lid off");
        helper.assertTrue(BuiltInRegistries.FLUID.getKey(Fluids.WATER).equals(setup.station.state().getTank(KettleStation.DRINK).main()),
                "the tank shows water");
        lid(setup, player, false);
        helper.assertFalse(KettleStation.isOpen(helper.getLevel().getBlockState(setup.station.pos())), "the lid goes back on");
        helper.succeed();
    }

    /** Shift + click on a water bucket in the inventory pours it in; the empty bucket stays in its slot, the hand stays empty. */
    public static void aBucketFromTheInventoryPoursIn(GameTestHelper helper) {
        Setup setup = kettle(helper, false);
        if (setup == null) {
            return;
        }
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        lid(setup, player, true);
        player.getInventory().setItem(7, new ItemStack(Items.WATER_BUCKET));
        CompoundTag from = at(KettleStation.MOUTH, true);
        from.putInt(KettleStation.FROM, 7);
        setup.logic.onCustomAction(setup.station, player, KettleStation.ACTION_USE, from);
        helper.assertTrue(setup.kettle.handson$fluid() == Fluids.WATER && setup.kettle.handson$amount() == 1000,
                "the water goes in, got " + setup.kettle.handson$amount());
        helper.assertTrue(player.getInventory().getItem(7).is(Items.BUCKET) && player.inventoryMenu.getCarried().isEmpty(),
                "the empty bucket stays in its slot");
        helper.succeed();
    }

    /**
     * Green tea: the book fills the leaves from the inventory and takes the lid off, the kettle brews it over the campfire, and the
     * tea is poured out of the spout into bottles, one a click, or every serving from the inventory with shift.
     */
    public static void greenTeaBrewsAndIsPouredFromTheSpout(GameTestHelper helper) {
        Setup setup = kettle(helper, true);
        if (setup == null) {
            return;
        }
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.getInventory().setItem(0, new ItemStack(respite("green_tea_leaves"), 3));
        CompoundTag fill = new CompoundTag();
        fill.putString(KettleStation.DISH, GREEN_TEA);
        setup.logic.onCustomAction(setup.station, player, KettleStation.ACTION_FILL, fill);
        helper.assertTrue(KettleStation.isOpen(helper.getLevel().getBlockState(setup.station.pos())), "the book took the lid off");
        helper.assertTrue(setup.kettle.handson$getItem(0).is(respite("green_tea_leaves"))
                && setup.kettle.handson$getItem(1).is(respite("green_tea_leaves")), "the book put two leaves in");
        helper.assertTrue(player.getInventory().countItem(respite("green_tea_leaves")) == 1, "one set from the inventory");
        pourWater(setup, player);
        helper.assertTrue(setup.kettle.handson$amount() == 1000, "water poured in after the leaves");
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(setup.kettle.handson$isHeated(), "the campfire heats the kettle");
            helper.assertTrue(setup.kettle.handson$data().get(0) > 0, "leaves put in before the water still brew");
            // The rest of the brew is skipped: the kettle is told it has brewed that long.
            setup.kettle.handson$data().set(0, setup.kettle.handson$data().get(1) - 2);
        });
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(BuiltInRegistries.FLUID.getKey(setup.kettle.handson$fluid()).getPath().equals("green_tea"),
                    "the water became green tea, got " + BuiltInRegistries.FLUID.getKey(setup.kettle.handson$fluid()));
            player.inventoryMenu.setCarried(new ItemStack(Items.GLASS_BOTTLE, 2));
            helper.assertTrue(setup.kettle.handson$canServe(player.inventoryMenu.getCarried()), "a bottle fills at the spout");
            setup.logic.onCustomAction(setup.station, player, KettleStation.ACTION_USE, at(KettleStation.SPOUT, false));
            helper.assertTrue(player.getInventory().countItem(respite("green_tea")) == 1, "one green tea into the inventory");
            helper.assertTrue(player.inventoryMenu.getCarried().is(Items.GLASS_BOTTLE) && player.inventoryMenu.getCarried().getCount() == 1,
                    "one bottle left in the hand");
            helper.assertTrue(setup.kettle.handson$amount() == 750, "a quarter of the kettle poured, got " + setup.kettle.handson$amount());
            player.inventoryMenu.setCarried(ItemStack.EMPTY);
            player.getInventory().setItem(5, new ItemStack(Items.GLASS_BOTTLE, 5));
            CompoundTag offered = at(KettleStation.SPOUT, true);
            offered.putBoolean(KettleStation.FROM_INVENTORY, true);
            setup.logic.onCustomAction(setup.station, player, KettleStation.ACTION_USE, offered);
            helper.assertTrue(setup.kettle.handson$amount() == 0, "an empty hand with shift pours the rest, got " + setup.kettle.handson$amount());
            helper.assertTrue(player.getInventory().countItem(respite("green_tea")) == 4, "four green teas in all");
            helper.assertTrue(player.getInventory().countItem(Items.GLASS_BOTTLE) == 2, "two bottles left");
            helper.succeed();
        });
    }

    /**
     * Milk is both a base and an ingredient here: poured into an empty kettle for hot cocoa, steeped whole in a kettle of black tea for
     * long black tea. A milk bucket or bottle at a kettle of tea goes into a slot and is never poured; a honey bottle for a strong tea
     * too.
     */
    public static void milkPoursForCocoaAndSteepsInTea(GameTestHelper helper) {
        Setup setup = kettle(helper, false);
        if (setup == null) {
            return;
        }
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        lid(setup, player, true);
        SlotRef slot = SlotRef.of(KettleStation.INGREDIENTS, 0);
        ItemStack bucket = new ItemStack(Items.MILK_BUCKET);
        ItemStack bottle = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("farmersdelight", "milk_bottle")));
        if (setup.kettle.handson$isVessel(bucket)) {
            helper.assertTrue(setup.kettle.handson$canPour(bucket), "milk pours into an empty kettle, for hot cocoa");
            helper.assertFalse(setup.logic.mayPlace(setup.station, player, slot, bucket), "a milk bucket is poured into an empty kettle");
        }
        ItemStack tea = setup.kettle.handson$drinkOf(BuiltInRegistries.FLUID.get(
                ResourceLocation.fromNamespaceAndPath(KettleStation.MOD_ID, "black_tea")));
        helper.assertFalse(tea.isEmpty(), "black tea has a drink");
        player.inventoryMenu.setCarried(tea);
        setup.logic.onCustomAction(setup.station, player, KettleStation.ACTION_USE, at(KettleStation.MOUTH, false));
        helper.assertTrue(BuiltInRegistries.FLUID.getKey(setup.kettle.handson$fluid()).getPath().equals("black_tea"),
                "black tea poured in, got " + BuiltInRegistries.FLUID.getKey(setup.kettle.handson$fluid()));
        for (ItemStack stack : List.of(bucket, bottle, new ItemStack(Items.HONEY_BOTTLE))) {
            helper.assertTrue(setup.logic.mayPlace(setup.station, player, slot, stack), stack + " goes into a kettle of black tea");
            helper.assertFalse(setup.kettle.handson$canPour(stack), stack + " is not poured into black tea");
        }
        helper.assertFalse(setup.logic.mayPlace(setup.station, player, slot, new ItemStack(Items.GLASS_BOTTLE)),
                "an empty bottle is still filled, not dropped in");
        helper.succeed();
    }

    /**
     * Two leaves dropped into the kettle one after the other stack in one slot; Farmer's Respite's green tea wants one in each of its
     * two, so the kettle lays them out that way, and a single milk for a long tea stays as it lies.
     */
    public static void leavesDroppedInLieAsTheRecipeWants(GameTestHelper helper) {
        Setup setup = kettle(helper, false);
        if (setup == null) {
            return;
        }
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        lid(setup, player, true);
        pourWater(setup, player);
        setup.station.state().setItem(SlotRef.of(KettleStation.INGREDIENTS, 0), new ItemStack(respite("green_tea_leaves"), 2));
        setup.logic.onSlotChanged(setup.station, SlotRef.of(KettleStation.INGREDIENTS, 0));
        helper.assertTrue(setup.kettle.handson$getItem(0).getCount() == 1 && setup.kettle.handson$getItem(1).is(respite("green_tea_leaves")),
                "one leaf in each slot, got " + setup.kettle.handson$getItem(0) + " and " + setup.kettle.handson$getItem(1));
        setup.kettle.handson$setItem(0, new ItemStack(Items.STICK, 2));
        setup.kettle.handson$setItem(1, ItemStack.EMPTY);
        setup.logic.onSlotChanged(setup.station, SlotRef.of(KettleStation.INGREDIENTS, 0));
        helper.assertTrue(setup.kettle.handson$getItem(0).getCount() == 2, "what makes nothing stays as it lies");
        helper.succeed();
    }

    /**
     * A client's kettle is loaded from what the server sends. Drawn empty at the station, it must come out empty there too: a copy that
     * keeps the last drink refuses the next bucket, and a bucket used on the kettle opens the station the server will not open.
     */
    public static void theKettleClientsSeeEmptiesWithTheServers(GameTestHelper helper) {
        Setup setup = kettle(helper, false);
        if (setup == null) {
            return;
        }
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        lid(setup, player, true);
        pourWater(setup, player);
        BlockEntity server = setup.kettle.handson$blockEntity();
        HolderLookup.Provider registries = helper.getLevel().registryAccess();
        BlockEntity client = server.getType().create(server.getBlockPos(), server.getBlockState());
        helper.assertTrue(client != null, "a client's kettle can be made");
        client.loadWithComponents(server.getUpdateTag(registries), registries);
        KitchenKettle copy = KitchenKettle.of(client);
        helper.assertTrue(copy != null && copy.handson$amount() == 1000, "the client's kettle holds the water");
        player.inventoryMenu.setCarried(new ItemStack(Items.BUCKET));
        setup.logic.onCustomAction(setup.station, player, KettleStation.ACTION_USE, at(KettleStation.SPOUT, false));
        helper.assertTrue(setup.kettle.handson$amount() == 0 && player.inventoryMenu.getCarried().is(Items.WATER_BUCKET),
                "the bucket drew the water back, the kettle holds " + setup.kettle.handson$amount());
        client.loadWithComponents(server.getUpdateTag(registries), registries);
        helper.assertTrue(copy.handson$amount() == 0, "the client's kettle is empty too, it holds " + copy.handson$amount());
        helper.assertTrue(copy.handson$canPour(new ItemStack(Items.WATER_BUCKET)), "and takes the next bucket");
        helper.succeed();
    }

    /** The config's kettle_time makes a brew take longer, whether the station or a hopper put it in. */
    public static void kettleTimeScalesTheBrew(GameTestHelper helper) {
        Setup setup = kettle(helper, true);
        if (setup == null) {
            return;
        }
        HandsOnConfig.setKettleTime(2.0F);
        setup.kettle.handson$setItem(0, new ItemStack(respite("green_tea_leaves")));
        setup.kettle.handson$setItem(1, new ItemStack(respite("green_tea_leaves")));
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        lid(setup, player, true);
        pourWater(setup, player);
        int usual = setup.kettle.handson$recipes().stream().filter(recipe -> recipe.id().toString().equals(GREEN_TEA)).findFirst()
                .orElseThrow().ticks();
        helper.runAfterDelay(3, () -> {
            int total = setup.kettle.handson$data().get(1);
            HandsOnConfig.setKettleTime(1.0F);
            helper.assertTrue(total == 2 * usual, "green tea takes twice its " + usual + " ticks, got " + total);
            helper.succeed();
        });
    }

    /**
     * What steeps in a full kettle is seen through its opening from the stations' camera, however the kettle stands, afloat and soaked:
     * straight under the opening it lay behind the rim, at the bottom out of sight, so leaves put in seemed to vanish. A cup brought
     * anywhere on the kettle fills it, but only at the spout while a brew goes on, so that a click on the kettle never takes the tea a
     * long tea is brewed of. Needs no kettle mod: the scenes' camera and the kettle's shape.
     */
    public static void whatSteepsIsSeenThroughTheOpening(GameTestHelper helper) {
        for (String scene : new String[]{"kettle", "youkai_kettle"}) {
            String path = "/assets/handson_delight/diegesis/scenes/" + scene + ".json";
            try (InputStream in = KettleTests.class.getResourceAsStream(path)) {
                helper.assertTrue(in != null, "scene " + path + " is there");
                JsonArray position = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject()
                        .getAsJsonObject("camera").getAsJsonArray("position");
                Vector3f camera = new Vector3f(position.get(0).getAsFloat(), position.get(1).getAsFloat(), position.get(2).getAsFloat());
                helper.assertTrue(camera.distance(KettleSight.CAMERA) < 0.01F, scene + "'s camera is the one the kettle lays things for: " + camera);
            } catch (java.io.IOException e) {
                helper.fail("scene " + path + " could not be read: " + e);
            }
        }
        float[] heights = {KettleSight.FULL - KettleSight.AFLOAT, KettleSight.FULL - KettleSight.AFLOAT - KettleSight.SOAKED};
        for (int quarter = 0; quarter < 4; quarter++) {
            Matrix4f kettle = new Matrix4f().translation(8.0F, 0.0F, 8.0F).rotateY(quarter * Mth.HALF_PI);
            helper.assertFalse(KettleSight.seenThroughOpening(kettle, new Vector3f(0.0F, 1.2F, 0.0F)),
                    "the kettle's floor is never seen (the test sees what it should)");
            for (float y : heights) {
                for (int i = 0; i < KettleSight.STEEPING; i++) {
                    Vector3f spot = KettleSight.steepAt(kettle, y, i);
                    helper.assertTrue(Math.abs(spot.x) <= KettleSight.ROOM && Math.abs(spot.z) <= KettleSight.ROOM,
                            "thing " + i + " lies inside the walls, at " + spot);
                    helper.assertTrue(KettleSight.seenThroughOpening(kettle, spot),
                            "thing " + i + " at " + spot + " is seen through the opening, the kettle turned " + quarter * 90);
                }
            }
        }
        helper.assertTrue(KettleSight.fillsAt("spout", true, false), "a cup at the spout fills while a brew goes on");
        helper.assertTrue(KettleSight.fillsAt("body_west", false, false), "a cup on the kettle's side fills a drink that waits");
        helper.assertFalse(KettleSight.fillsAt("body_west", true, false), "but never the liquid of a brew going on");
        helper.assertFalse(KettleSight.fillsAt("mouth", false, true), "a milk bottle at the opening goes in, it is not filled");
        helper.succeed();
    }

    /**
     * Farmer's Respite brews whole brews only: three cups of black tea poured back and a milk bottle never become long black tea, its
     * time stays at nothing over the fire. The station shows the brew waiting for three quarters of its tea and no time left; a fourth
     * cup and it brews.
     */
    @SuppressWarnings("removal")
    public static void aBrewWaitsForAWholeKettleOfItsBase(GameTestHelper helper) {
        Setup setup = kettle(helper, true);
        if (setup == null) {
            return;
        }
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        lid(setup, player, true);
        ItemStack tea = setup.kettle.handson$drinkOf(BuiltInRegistries.FLUID.get(ResourceLocation.fromNamespaceAndPath(KettleStation.MOD_ID, "black_tea")));
        for (int i = 0; i < 3; i++) {
            player.inventoryMenu.setCarried(tea.copy());
            setup.logic.onCustomAction(setup.station, player, KettleStation.ACTION_USE, at(KettleStation.MOUTH, false));
        }
        int poured = setup.kettle.handson$amount();
        helper.assertTrue(poured > 0 && poured < 1000, "three cups of black tea poured in, got " + poured);
        setup.kettle.handson$setItem(0, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("farmersdelight", "milk_bottle"))));
        helper.runAfterDelay(5, () -> {
            setup.logic.tick(setup.station);
            helper.assertTrue(setup.kettle.handson$data().get(0) == 0, "no long black tea brews from " + poured + " mB");
            float wanting = setup.station.state().getControl(KettleStation.SHORT);
            helper.assertTrue(Math.abs(wanting - poured / 1000.0F) < 0.02F, "the station shows the tea the brew still needs, got " + wanting);
            helper.assertTrue(setup.station.state().data().getInt(KettleStation.LEFT) == 0, "and no time left");
            while (setup.kettle.handson$amount() < 1000) {
                player.inventoryMenu.setCarried(tea.copy());
                setup.logic.onCustomAction(setup.station, player, KettleStation.ACTION_USE, at(KettleStation.MOUTH, false));
            }
            setup.logic.tick(setup.station);
            helper.assertTrue(setup.station.state().getControl(KettleStation.SHORT) == 0.0F, "a whole kettle of tea waits for nothing");
        });
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(setup.kettle.handson$data().get(0) > 0, "and brews, got " + setup.kettle.handson$data().get(0));
            helper.succeed();
        });
    }
}
