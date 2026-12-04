package com.pockyl.handson_delight.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;

import com.pockyl.diegesis.api.state.SlotRef;
import com.pockyl.handson_delight.station.KitchenMoka;
import com.pockyl.handson_delight.station.MokaLogic;
import com.pockyl.handson_delight.station.MokaStation;
import com.pockyl.handson_delight.station.Youkai;

import java.util.List;

/**
 * Youkai's Homecoming's moka pot at the station: its lid is the station's, up only while somebody works at it; only what a coffee
 * takes goes in; ground coffee and a water bottle come up as an espresso over a campfire, as the pot makes it, and it is poured from
 * the spout into a bottle; a latte gives the cook the milk bottle's bottle back. Each test passes at once where Youkai's Homecoming is
 * not there.
 */
public final class MokaTests {
    private static final String ESPRESSO = Youkai.id("espresso").toString();

    private MokaTests() {
    }

    private record Setup(PotTests.TestStation station, MokaLogic logic, KitchenMoka moka) {
    }

    /** A moka pot over a lit campfire or on stone, with the logic the station would make for it; null without Youkai's Homecoming. */
    private static Setup moka(GameTestHelper helper, boolean heated) {
        if (!Youkai.HOMECOMING.equals(Youkai.MOD_ID) || !Youkai.isLoaded()) {
            helper.succeed();
            return null;
        }
        BlockPos at = new BlockPos(1, 2, 1);
        helper.setBlock(at.below(), heated ? Blocks.CAMPFIRE : Blocks.STONE);
        helper.setBlock(at, MokaStation.MOKA_POT.get());
        BlockPos pos = helper.absolutePos(at);
        PotTests.TestStation station = new PotTests.TestStation(helper.getLevel(), pos, MokaStation.TYPE);
        KitchenMoka moka = KitchenMoka.of(helper.getLevel().getBlockEntity(pos));
        helper.assertTrue(moka != null, "Youkai's Homecoming's moka pot is a kitchen moka pot");
        return new Setup(station, new MokaLogic(station), moka);
    }

    private static Item homecoming(String path) {
        return Youkai.item(path);
    }

    private static ItemStack water() {
        return PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER);
    }

    private static void lid(Setup setup, Player player, boolean open) {
        CompoundTag data = new CompoundTag();
        data.putBoolean(MokaStation.OPEN, open);
        setup.logic.onCustomAction(setup.station, player, MokaStation.ACTION_LID, data);
    }

    /** Its ten recipes (two affogatos of the same things) are read, and every one is made from its things thrown in and from the book. */
    public static void mokaPotReadsItsRecipes(GameTestHelper helper) {
        Setup setup = moka(helper, false);
        if (setup == null) {
            return;
        }
        List<CookingPotRecipe> recipes = MokaStation.recipes(helper.getLevel());
        helper.assertTrue(recipes.size() >= 10, "the moka pot's recipes are read, got " + recipes.size());
        helper.assertTrue(recipes.stream().anyMatch(recipe -> recipe.getId().toString().equals(ESPRESSO)), "espresso is one of them");
        StationAudit.audit(helper, "moka pot", MokaLogic.candidates(helper.getLevel()), recipe -> null, KitchenMoka.INGREDIENTS);
    }

    /**
     * Its lid is the station's: down at first, nothing goes in through it; up, what a coffee takes goes in, a bottle does not (it is
     * filled at the spout); the last cook leaving shuts it, as the world draws the pot.
     */
    public static void mokaLidIsTheStations(GameTestHelper helper) {
        Setup setup = moka(helper, false);
        if (setup == null) {
            return;
        }
        Player player = helper.makeMockPlayer();
        SlotRef first = SlotRef.of(MokaStation.INGREDIENTS, 0);
        ItemStack powder = new ItemStack(homecoming("coffee_powder"));
        helper.assertFalse(setup.moka.handson$isOpen(), "a moka pot stands with its lid down");
        helper.assertFalse(setup.logic.mayPlace(setup.station, player, first, powder), "nothing goes in through the lid");
        lid(setup, player, true);
        helper.assertTrue(setup.logic.mayPlace(setup.station, player, first, powder), "ground coffee goes in with the lid up");
        helper.assertTrue(setup.logic.mayPlace(setup.station, player, first, water()), "a water bottle is poured in");
        helper.assertFalse(setup.logic.mayPlace(setup.station, player, first, new ItemStack(Items.GLASS_BOTTLE)), "an empty bottle is not");
        helper.assertFalse(setup.logic.mayPlace(setup.station, player, first, new ItemStack(Items.DIRT)), "nor what no coffee takes");
        helper.assertFalse(setup.logic.mayPlace(setup.station, player, SlotRef.of(MokaStation.MEAL, 0), powder), "nothing goes onto the coffee");
        setup.logic.tick(setup.station);
        helper.assertTrue(setup.station.state().getControl(MokaStation.LID) > 0.5F, "the station shows the lid up");
        setup.station.users.add(player);
        setup.logic.onClose(setup.station, player);
        helper.assertFalse(setup.moka.handson$isOpen(), "the last cook leaving shuts the lid");
        helper.succeed();
    }

    /**
     * Espresso: the book puts the ground coffee and the water bottle in from the inventory and flips the lid up; over the campfire the
     * pot makes it in its own time; a bottle is filled at the spout and the station shows the coffee as it waits. With a bottle in the
     * hand and coffee waiting, a click on the block keeps its quick filling instead of opening the station.
     */
    public static void mokaEspressoIsBrewedAndPoured(GameTestHelper helper) {
        Setup setup = moka(helper, true);
        if (setup == null) {
            return;
        }
        Player player = helper.makeMockPlayer();
        player.getInventory().setItem(0, new ItemStack(homecoming("coffee_powder"), 3));
        player.getInventory().setItem(1, water());
        CompoundTag fill = new CompoundTag();
        fill.putString(MokaStation.DISH, ESPRESSO);
        setup.logic.onCustomAction(setup.station, player, MokaStation.ACTION_FILL, fill);
        helper.assertTrue(setup.moka.handson$isOpen(), "the book flipped the lid up");
        helper.assertTrue(player.getInventory().countItem(homecoming("coffee_powder")) == 2 && player.getInventory().getItem(1).isEmpty(),
                "one ground coffee and the water bottle went in");
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(setup.moka.handson$isHeated(), "the campfire heats the pot");
            helper.assertTrue(setup.moka.handson$cookTime() > 0, "the coffee comes up over the heat");
            setup.logic.tick(setup.station);
            helper.assertTrue(setup.station.state().getControl(MokaStation.PROGRESS) > 0.0F, "the station shows how far along it is");
            helper.assertTrue(setup.station.state().data().getInt(MokaStation.LEFT) > 0, "and the time left");
            helper.assertTrue(setup.station.state().getTank(MokaStation.DRINK).amount() > 0, "the water stands in the pot");
        });
        helper.runAfterDelay(230, () -> {
            ItemStack meal = setup.moka.handson$meal();
            helper.assertTrue(meal.is(homecoming("espresso")), "an espresso waits in the pot, got " + meal);
            setup.logic.tick(setup.station);
            helper.assertTrue(setup.station.state().getItems(MokaStation.MEAL)[0].is(homecoming("espresso")), "the station shows it");
            helper.assertTrue(setup.station.state().data().getString(MokaStation.CONTAINER)
                    .equals(BuiltInRegistries.ITEM.getKey(Items.GLASS_BOTTLE).toString()), "it is poured into a glass bottle");
            player.getInventory().setItem(4, new ItemStack(Items.GLASS_BOTTLE));
            player.getInventory().selected = 4;
            helper.assertFalse(setup.station.type().openCondition().test(player, setup.station.pos(), setup.station.blockState()),
                    "a bottle in the hand fills in the world, the station does not open");
            player.getInventory().setItem(4, ItemStack.EMPTY);
            player.inventoryMenu.setCarried(new ItemStack(Items.GLASS_BOTTLE, 2));
            setup.logic.onCustomAction(setup.station, player, MokaStation.ACTION_USE, new CompoundTag());
            helper.assertTrue(player.getInventory().countItem(homecoming("espresso")) == 1, "an espresso into the inventory");
            helper.assertTrue(player.inventoryMenu.getCarried().is(Items.GLASS_BOTTLE) && player.inventoryMenu.getCarried().getCount() == 1,
                    "one bottle left in the hand");
            helper.assertTrue(setup.moka.handson$meal().isEmpty(), "the pot is empty");
            // The clients are told what was poured, though the espresso went onto a stack in the inventory: without it the bottle
            // waits at the spout for nothing and the pot is never tipped.
            CompoundTag served = setup.station.effects.get(MokaStation.EFFECT_SERVED);
            helper.assertTrue(served != null, "everybody near sees it poured");
            helper.assertTrue(served.getString(MokaStation.FILLED).equals(ESPRESSO), "an espresso is poured, got " + served);
            helper.assertTrue(served.getString(MokaStation.VESSEL).equals(BuiltInRegistries.ITEM.getKey(Items.GLASS_BOTTLE).toString())
                    && served.getInt(MokaStation.COUNT) == 1, "into one glass bottle, got " + served);
            helper.succeed();
        });
    }

    /**
     * A latte, an espresso and a milk bottle poured in at the station: while the cook is there the milk bottle's bottle is handed back
     * to them, not thrown out before the pot. An empty hand takes the last thing poured back out first.
     */
    public static void mokaLatteHandsTheBottleBack(GameTestHelper helper) {
        Setup setup = moka(helper, true);
        if (setup == null) {
            return;
        }
        Player player = helper.makeMockPlayer();
        setup.station.users.add(player);
        lid(setup, player, true);
        Item milk = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse("farmersdelight:milk_bottle"));
        setup.moka.handson$setItem(0, new ItemStack(homecoming("espresso")));
        setup.moka.handson$setItem(1, new ItemStack(milk));
        setup.moka.handson$setItem(2, water());
        setup.logic.onCustomAction(setup.station, player, MokaStation.ACTION_TAKE_BACK, new CompoundTag());
        helper.assertTrue(player.getInventory().countItem(Items.POTION) == 1 && setup.moka.handson$getItem(2).isEmpty(),
                "the water bottle poured last came back out");
        helper.onEachTick(() -> setup.logic.tick(setup.station));
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(setup.moka.handson$meal().is(homecoming("latte")), "a latte waits, got " + setup.moka.handson$meal());
            helper.assertTrue(player.getInventory().countItem(Items.GLASS_BOTTLE) >= 1, "the milk bottle's bottle is the cook's");
            helper.succeed();
        });
    }
}
