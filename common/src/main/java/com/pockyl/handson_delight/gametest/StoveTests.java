package com.pockyl.handson_delight.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import vectorwing.farmersdelight.common.block.AbstractStoveBlock;
import vectorwing.farmersdelight.common.block.entity.AbstractStoveBlockEntity;

import com.pockyl.diegesis.api.state.StationState;
import com.pockyl.diegesis.api.station.StationContext;
import com.pockyl.diegesis.api.station.StationType;
import com.pockyl.handson_delight.FarmersDelightContent;
import com.pockyl.handson_delight.HandsOnConfig;
import com.pockyl.handson_delight.station.Grill;
import com.pockyl.handson_delight.station.StoveCooking;
import com.pockyl.handson_delight.station.StoveLogic;
import com.pockyl.handson_delight.station.StoveStation;
import com.pockyl.handson_delight.station.StoveTop;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** The stove's rules against a real lit stove of Farmer's Delight, on every loader. */
public final class StoveTests {
    /** A side of beef: Farmer's Delight's 600 ticks at the station's pace, halved. */
    private static final int BEEF_SIDE = StoveCooking.sideTicks(600, 1.0F);

    private StoveTests() {
    }

    private record Top(Station station, StoveLogic logic, BlockEntity stove, Player cook) {
        void act(String action, CompoundTag data) {
            logic.onCustomAction(station, cook, action, data);
        }

        void place(Item item, int count) {
            cook.inventoryMenu.setCarried(new ItemStack(item, count));
            act(StoveStation.ACTION_PLACE, new CompoundTag());
        }

        void at(String action, int place) {
            CompoundTag data = new CompoundTag();
            data.putInt(StoveStation.PLACE, place);
            act(action, data);
        }

        ItemStack on(int place) {
            return StoveCooking.item(stove, place);
        }

        Grill grill() {
            return StoveCooking.grill(stove);
        }
    }

    private static Top stove(GameTestHelper helper) {
        return stove(helper, FarmersDelightContent.STOVE.get());
    }

    private static Top stove(GameTestHelper helper, Block block) {
        BlockPos at = new BlockPos(1, 1, 1);
        helper.setBlock(at, block.defaultBlockState().setValue(AbstractStoveBlock.LIT, true));
        BlockPos pos = helper.absolutePos(at);
        Station station = new Station(helper.getLevel(), pos);
        BlockEntity stove = helper.getLevel().getBlockEntity(pos);
        return new Top(station, new StoveLogic(station), stove, helper.makeMockPlayer());
    }

    public static void aPieceGrillsInHalvesAndWaitsToBeTurned(GameTestHelper helper) {
        Top top = stove(helper);
        top.place(Items.BEEF, 3);
        helper.assertTrue(top.on(0).is(Items.BEEF) && top.on(1).is(Items.BEEF) && top.on(2).is(Items.BEEF) && top.on(3).isEmpty(),
                "a stack goes on one by one, a piece a place");
        helper.assertTrue(top.cook.inventoryMenu.getCarried().isEmpty() && top.grill().byHand(0), "all three, laid by hand");
        helper.runAfterDelay(BEEF_SIDE + 10, () -> {
            helper.assertTrue(top.grill().waits(0) && top.grill().up(0) == 0.0F, "the lower side is done, the piece waits");
            top.at(StoveStation.ACTION_TURN, 0);
            helper.assertTrue(top.grill().up(0) >= 1.0F && top.grill().down(0) == 0.0F, "a click turns it over");
        });
        helper.runAfterDelay(2 * BEEF_SIDE + 25, () -> {
            helper.assertTrue(top.on(0).is(Items.COOKED_BEEF), "turned once, it is done and waits on the grill");
            helper.assertTrue(top.grill().ready(0) && top.grill().down(0) == 0.0F, "ready for the cook, it grills no further");
            top.at(StoveStation.ACTION_TURN, 0);
            helper.assertTrue(top.grill().ready(0) && top.grill().down(0) == 0.0F, "a click does not start it over");
            helper.assertTrue(top.on(1).is(Items.BEEF) && top.grill().waits(1), "the others still wait to be turned");
            top.at(StoveStation.ACTION_TAKE, 0);
            helper.assertTrue(top.cook.getInventory().countItem(Items.COOKED_BEEF) == 1 && top.on(0).isEmpty(), "taken");
            helper.assertFalse(top.grill().byHand(0), "the place starts over");
            helper.succeed();
        });
    }

    /**
     * A player without this mod cannot turn or take what a cook laid: their use of the stove hands it to Farmer's Delight's way. A done
     * piece pops off at once, one waiting to be turned cooks in Farmer's Delight's time.
     */
    public static void piecesLaidByHandGoFarmersDelightsWay(GameTestHelper helper) {
        Top top = stove(helper);
        top.place(Items.BEEF, 2);
        helper.runAfterDelay(BEEF_SIDE + 10, () -> top.at(StoveStation.ACTION_TURN, 0));
        helper.runAfterDelay(2 * BEEF_SIDE + 25, () -> {
            helper.assertTrue(top.on(0).is(Items.COOKED_BEEF) && top.grill().waits(1), "one is done, the other waits to be turned");
            StoveCooking.handToFarmersDelight(top.stove);
            helper.assertFalse(top.grill().byHand(0) || top.grill().byHand(1), "both are Farmer's Delight's now");
        });
        helper.runAfterDelay(2 * BEEF_SIDE + 50, () -> {
            helper.assertTrue(top.on(0).isEmpty(), "the done one came off the grill");
            BlockPos pos = top.stove.getBlockPos();
            helper.assertTrue(!helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3.0),
                    item -> item.getItem().is(Items.COOKED_BEEF)).isEmpty(), "where the player can pick it up");
            helper.assertTrue(top.on(1).is(Items.BEEF) && ((StoveTop) top.stove).handson$progress()[1] > 10,
                    "the other cooks, counting Farmer's Delight's time");
            helper.succeed();
        });
    }

    /**
     * The stove's cooking time in the config: 1.0 grills a side in today's time, 2.0 in twice it, and a piece handed to Farmer's Delight
     * keeps the station's time. All in this one tick: the config is the whole game's.
     */
    public static void theGrillingTimeFollowsTheConfig(GameTestHelper helper) {
        Top top = stove(helper);
        top.place(Items.BEEF, 2);
        float pot = HandsOnConfig.cookingPotTime();
        float skillet = HandsOnConfig.skilletTime();
        float stove = HandsOnConfig.stoveTime();
        float[] steps = new float[2];
        int[] handed = new int[2];
        try {
            for (int i = 0; i < 2; i++) {
                HandsOnConfig.setCookingTimes(pot, skillet, i + 1.0F);
                float before = top.grill().down(i);
                StoveCooking.tick(top.stove);
                steps[i] = top.grill().down(i) - before;
            }
            HandsOnConfig.setCookingTimes(pot, skillet, 2.0F);
            StoveCooking.handToFarmersDelight(top.stove);
            handed[0] = ((StoveTop) top.stove).handson$times()[0];
            handed[1] = ((StoveTop) top.stove).handson$times()[1];
        } finally {
            HandsOnConfig.setCookingTimes(pot, skillet, stove);
        }
        helper.assertTrue(Math.abs(steps[0] - 1.0F / BEEF_SIDE) < 1.0E-6F && BEEF_SIDE == 200, "1.0: a side in today's 200 ticks");
        helper.assertTrue(Math.abs(steps[0] - 2.0F * steps[1]) < 1.0E-6F, "2.0: half as far a tick, " + steps[1]);
        helper.assertTrue(handed[0] == 1200 && handed[1] == 1200, "handed over at 2.0: twice Farmer's Delight's 600, got " + handed[0]);
        helper.succeed();
    }

    public static void farmersDelightsWayStaysItsOwn(GameTestHelper helper) {
        Top top = stove(helper);
        ((AbstractStoveBlockEntity) top.stove).placeFood(top.cook, new ItemStack(Items.BEEF), 600);
        helper.assertTrue(top.on(0).is(Items.BEEF) && !top.grill().byHand(0), "Farmer's Delight's own right click: its way");
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(((StoveTop) top.stove).handson$progress()[0] > 10, "and it counts its own time");
            top.place(Items.CHICKEN, 1);
            helper.assertTrue(top.on(1).is(Items.CHICKEN) && top.grill().byHand(1), "a piece laid at the station beside it is the cook's");
            helper.succeed();
        });
    }

    public static void onlyFoodGoesOnAnOpenGrill(GameTestHelper helper) {
        Top top = stove(helper);
        top.place(Items.STICK, 2);
        helper.assertTrue(top.on(0).isEmpty() && top.cook.inventoryMenu.getCarried().getCount() == 2, "no stick on the grill");
        helper.assertTrue(StoveCooking.takes(top.stove, new ItemStack(Items.BEEF)), "opened by use with beef, it goes on the grill");
        top.place(Items.BEEF, 10);
        helper.assertTrue(top.cook.inventoryMenu.getCarried().getCount() == 10 - Grill.PLACES, "six places, six pieces");
        helper.assertFalse(StoveCooking.takes(top.stove, new ItemStack(Items.BEEF)), "opened by use at a full grill, it stays in the hand");
        top.at(StoveStation.ACTION_TAKE, 4);
        CompoundTag one = new CompoundTag();
        one.putBoolean(StoveStation.ONE, true);
        one.putInt(StoveStation.PLACE, 4);
        top.cook.inventoryMenu.setCarried(new ItemStack(Items.PORKCHOP, 3));
        top.act(StoveStation.ACTION_PLACE, one);
        helper.assertTrue(top.on(4).is(Items.PORKCHOP) && top.cook.inventoryMenu.getCarried().getCount() == 2, "one onto the place picked");
        helper.setBlock(new BlockPos(1, 2, 1), FarmersDelightContent.COOKING_POT.get());
        helper.assertTrue(StoveCooking.isCovered(top.stove), "a pot on top covers the grill");
        top.place(Items.BEEF, 1);
        helper.assertTrue(top.cook.inventoryMenu.getCarried().getCount() == 1, "nothing goes onto a covered stove");
        helper.succeed();
    }

    /** An egg would run through the bars: the station keeps it off the grill, Farmer's Delight's own use still lays it. */
    /** Every stove of the tag, an addon's too, opens as the station, and grills on its own block entity. */
    public static void everyStoveOfTheTagIsAStation(GameTestHelper helper) {
        List<Block> stoves = new java.util.ArrayList<>();
        BuiltInRegistries.BLOCK.getTagOrEmpty(StoveStation.STOVES).forEach(holder -> stoves.add(holder.value()));
        helper.assertTrue(stoves.contains(FarmersDelightContent.STOVE.get()), "Farmer's Delight's stove is one");
        BlockPos at = new BlockPos(1, 1, 1);
        for (Block block : stoves) {
            BlockState state = block.defaultBlockState();
            helper.setBlock(at, state);
            helper.assertTrue(StoveStation.TYPE.matches(state), BuiltInRegistries.BLOCK.getKey(block) + " opens as the station");
            helper.assertTrue(StoveCooking.isStove(helper.getBlockEntity(at)),
                    BuiltInRegistries.BLOCK.getKey(block) + " grills on a stove's block entity");
        }
        helper.succeed();
    }

    /**
     * Twilight's Flavor & Delight's maze stove grills the Twilight Forest's food in half its time, as it does food put on its own way,
     * and other food in the usual time; handed to its own way, the piece keeps the half. Passes at once without the addon.
     */
    public static void theMazeStoveGrillsTwilightFoodTwiceAsFast(GameTestHelper helper) {
        Block maze = BuiltInRegistries.BLOCK.get(new ResourceLocation("twilightdelight", "maze_stove"));
        if (maze == net.minecraft.world.level.block.Blocks.AIR) {
            helper.succeed();
            return;
        }
        Level level = helper.getLevel();
        CampfireCookingRecipe twilight = level.getRecipeManager().getAllRecipesFor(RecipeType.CAMPFIRE_COOKING).stream()
                .filter(recipe -> !recipe.getIngredients().isEmpty() && recipe.getIngredients().get(0).getItems().length > 0
                        && BuiltInRegistries.ITEM.getKey(recipe.getIngredients().get(0).getItems()[0].getItem()).getNamespace()
                        .equals("twilightforest"))
                .findFirst().orElse(null);
        helper.assertTrue(twilight != null, "the Twilight Forest has food for the fire");
        Item food = twilight.getIngredients().get(0).getItems()[0].getItem();
        Top top = stove(helper, maze);
        top.place(food, 1);
        top.place(Items.BEEF, 1);
        helper.assertTrue(top.on(0).is(food) && top.on(1).is(Items.BEEF), "both lie on the maze stove");
        float[] steps = new float[2];
        StoveCooking.tick(top.stove);
        steps[0] = top.grill().down(0);
        steps[1] = top.grill().down(1);
        int half = twilight.getCookingTime() / 2;
        float times = HandsOnConfig.stoveTime();
        helper.assertTrue(Math.abs(steps[0] - 1.0F / StoveCooking.sideTicks(half, times)) < 1.0E-6F,
                food + " grills in half its " + twilight.getCookingTime() + " ticks, got a step of " + steps[0]);
        helper.assertTrue(Math.abs(steps[1] - 1.0F / StoveCooking.sideTicks(600, times)) < 1.0E-6F,
                "beef in its usual time, got a step of " + steps[1]);
        int[] saved = StoveCooking.savedTimes(top.stove);
        helper.assertTrue(saved[0] == half && saved[1] == 600, "its own way keeps the half: " + saved[0] + ", " + saved[1]);
        helper.succeed();
    }

    /**
     * Nether's Delight's blackstone stove has a copy of Farmer's Delight's stove of its own: pieces laid by hand grill, wait to be turned
     * and, done, wait on the grill as on Farmer's Delight's (its own cooking would throw them off: the station finishes them); the grill
     * is saved with it, and handed to its own way a done piece comes off. Passes at once without the addon.
     */
    public static void theBlackstoneStoveGrillsByHand(GameTestHelper helper) {
        Block blackstone = BuiltInRegistries.BLOCK.get(new ResourceLocation("nethersdelight", "blackstone_stove"));
        if (blackstone == net.minecraft.world.level.block.Blocks.AIR) {
            helper.succeed();
            return;
        }
        Top top = stove(helper, blackstone);
        helper.assertTrue(StoveStation.TYPE.matches(top.stove.getBlockState()), "it opens as the stove station");
        top.place(Items.BEEF, 2);
        helper.assertTrue(top.on(0).is(Items.BEEF) && top.on(1).is(Items.BEEF) && top.grill().byHand(0), "both laid by hand");
        helper.runAfterDelay(BEEF_SIDE + 10, () -> {
            helper.assertTrue(top.grill().waits(0), "the lower side is done, the piece waits");
            top.at(StoveStation.ACTION_TURN, 0);
        });
        helper.runAfterDelay(2 * BEEF_SIDE + 25, () -> {
            helper.assertTrue(top.on(0).is(Items.COOKED_BEEF) && top.grill().ready(0), "turned once, it is done and waits on the grill");
            BlockPos pos = top.stove.getBlockPos();
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3.0)).isEmpty(),
                    "nothing was thrown off the grill");
            helper.assertTrue(top.stove.saveWithoutMetadata().contains("handson_delight:grill"), "the grill is saved with the stove");
            StoveCooking.handToFarmersDelight(top.stove);
            helper.assertTrue(top.on(0).isEmpty() && !top.grill().byHand(1), "handed to its own way, the done one comes off");
            helper.succeed();
        });
    }

    /**
     * Ender's Delight's endstone stove has a copy of Farmer's Delight's stove of its own too: pieces laid by hand grill, wait to be
     * turned and, done, lie back on the grill though its own code cooked them; the grill is loaded back with it, and food put on with
     * its own right click cooks its way. Passes at once without the addon.
     */
    public static void theEndstoneStoveGrillsByHand(GameTestHelper helper) {
        Block endstone = BuiltInRegistries.BLOCK.get(new ResourceLocation("endersdelight", "endstone_stove"));
        if (endstone == net.minecraft.world.level.block.Blocks.AIR) {
            helper.succeed();
            return;
        }
        Top top = stove(helper, endstone);
        BlockPos pos = top.stove.getBlockPos();
        helper.assertTrue(StoveStation.opens(top.cook, pos, top.stove.getBlockState()), "it opens as the stove station");
        top.place(Items.BEEF, 2);
        helper.assertTrue(top.on(0).is(Items.BEEF) && top.on(1).is(Items.BEEF) && top.grill().byHand(0), "both laid by hand");
        top.cook.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.PORKCHOP));
        top.stove.getBlockState().use(helper.getLevel(), top.cook, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        helper.assertTrue(top.on(2).is(Items.PORKCHOP) && !top.grill().byHand(2), "its own right click is its own way");
        // Nearly through: its own count throws it off the grill within the test.
        StoveCooking.top(top.stove).handson$times()[2] = 40;
        helper.runAfterDelay(BEEF_SIDE + 10, () -> {
            helper.assertTrue(top.grill().waits(0), "the lower side is done, the piece waits");
            List<ItemEntity> thrown = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3.0));
            helper.assertTrue(top.on(2).isEmpty() && thrown.size() == 1 && thrown.get(0).getItem().is(Items.COOKED_PORKCHOP),
                    "the one put on its way was thrown off cooked");
            thrown.forEach(ItemEntity::discard);
            top.at(StoveStation.ACTION_TURN, 0);
        });
        helper.runAfterDelay(2 * BEEF_SIDE + 25, () -> {
            helper.assertTrue(top.on(0).is(Items.COOKED_BEEF) && top.grill().ready(0), "turned once, it is done and waits on the grill");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3.0)).isEmpty(),
                    "nothing was thrown off the grill");
            BlockEntity loaded = BlockEntity.loadStatic(pos, top.stove.getBlockState(), top.stove.saveWithFullMetadata());
            helper.assertTrue(loaded != null && StoveCooking.grill(loaded).ready(0) && StoveCooking.grill(loaded).waits(1)
                    && StoveCooking.item(loaded, 0).is(Items.COOKED_BEEF), "the grill is saved with the stove and loaded back");
            StoveCooking.handToFarmersDelight(top.stove);
            helper.assertTrue(top.on(0).isEmpty() && !top.grill().byHand(1), "handed to its own way, the done one comes off");
            helper.succeed();
        });
    }

    /**
     * What a cook carries from station to station and the stove has no use for (a knife, a bowl, bread, a carrot, which is a block
     * item too) opens the grill as an empty hand does; what the stove uses (a flint and steel, a shovel, a water bucket) and blocks
     * (a pot set on it) keep its own use.
     */
    public static void kitchenThingsOpenTheStove(GameTestHelper helper) {
        Top top = stove(helper);
        BlockPos pos = top.station.pos();
        BlockState state = helper.getLevel().getBlockState(pos);
        Item knife = BuiltInRegistries.ITEM.get(FarmersDelightContent.id("iron_knife"));
        Item pot = BuiltInRegistries.ITEM.get(FarmersDelightContent.id("cooking_pot"));
        for (ItemStack held : List.of(ItemStack.EMPTY, new ItemStack(Items.BEEF), new ItemStack(knife), new ItemStack(Items.BOWL),
                new ItemStack(Items.BREAD), new ItemStack(Items.CARROT), new ItemStack(Items.SWEET_BERRIES))) {
            top.cook.setItemInHand(InteractionHand.MAIN_HAND, held);
            helper.assertTrue(StoveStation.opens(top.cook, pos, state), held + " opens the grill");
        }
        for (ItemStack held : List.of(new ItemStack(Items.FLINT_AND_STEEL), new ItemStack(Items.IRON_SHOVEL), new ItemStack(Items.WATER_BUCKET),
                new ItemStack(pot), new ItemStack(Items.COBBLESTONE))) {
            top.cook.setItemInHand(InteractionHand.MAIN_HAND, held);
            helper.assertFalse(StoveStation.opens(top.cook, pos, state), held + " keeps the stove's own use");
        }
        helper.succeed();
    }

    /**
     * Every campfire recipe the game has, each thing it takes that the grill keeps (no eggs), goes onto a free place at the station:
     * the stove's book lists exactly those, so a page whose food the grill refused could not be made.
     */
    public static void everyCampfireFoodGoesOnTheGrill(GameTestHelper helper) {
        Top top = stove(helper);
        Level level = helper.getLevel();
        List<String> refused = new ArrayList<>();
        for (CampfireCookingRecipe recipe : level.getRecipeManager().getAllRecipesFor(RecipeType.CAMPFIRE_COOKING)) {
            if (recipe.getIngredients().isEmpty() || recipe.getResultItem(level.registryAccess()).isEmpty()) {
                continue;
            }
            for (ItemStack food : StoveCooking.grillable(recipe.getIngredients().get(0)).getItems()) {
                if (!food.isEmpty() && !food.is(Items.BARRIER) && !StoveCooking.takes(top.stove, food.copyWithCount(1))) {
                    refused.add(recipe.getId() + " (" + food.getItem() + ")");
                }
            }
        }
        helper.assertTrue(refused.isEmpty(), refused.size() + " refused by the grill: " + refused);
        helper.succeed();
    }

    public static void anEggStaysOffTheGrill(GameTestHelper helper) {
        Top top = stove(helper);
        top.place(Items.EGG, 3);
        helper.assertTrue(top.on(0).isEmpty() && top.cook.inventoryMenu.getCarried().getCount() == 3, "no egg on the grill");
        helper.assertTrue(top.station.effects.contains(StoveStation.EFFECT_REFUSED), "it bounces back to the hand");
        helper.assertFalse(StoveCooking.takes(top.stove, new ItemStack(Items.EGG)), "opened by use with an egg, it stays in the hand");
        ((AbstractStoveBlockEntity) top.stove).placeFood(top.cook, new ItemStack(Items.EGG), 600);
        helper.assertTrue(top.on(0).is(Items.EGG) && !top.grill().byHand(0), "Farmer's Delight's right click is its own way");
        boolean eggRecipe = false;
        for (CampfireCookingRecipe recipe : helper.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CAMPFIRE_COOKING)) {
            Ingredient food = recipe.getIngredients().get(0);
            if (food.test(new ItemStack(Items.EGG))) {
                eggRecipe = true;
                helper.assertFalse(StoveCooking.grillable(food).test(new ItemStack(Items.EGG)), "the book shows no egg");
            }
            if (food.test(new ItemStack(Items.BEEF))) {
                helper.assertTrue(StoveCooking.grillable(food).test(new ItemStack(Items.BEEF)), "the book keeps the beef");
            }
        }
        helper.assertTrue(eggRecipe, "Farmer's Delight fries an egg over the fire");
        helper.succeed();
    }

    /** The stove's station as the library would hold it, without a player at it. */
    private static final class Station implements StationContext {
        private final Level level;
        private final BlockPos pos;
        private final StationState state = new StationState(StoveStation.SCHEMA);

        Station(Level level, BlockPos pos) {
            this.level = level;
            this.pos = pos;
        }

        @Override
        public StationType type() {
            return StoveStation.TYPE;
        }

        @Override
        public Level level() {
            return level;
        }

        @Override
        public BlockPos pos() {
            return pos;
        }

        @Override
        public BlockState blockState() {
            return level.getBlockState(pos);
        }

        @Override
        public Direction facing() {
            return Direction.NORTH;
        }

        @Override
        public StationState state() {
            return state;
        }

        @Override
        public Collection<? extends Player> users() {
            return List.of();
        }

        /** The effects sent, for the tests to look at. */
        final java.util.List<ResourceLocation> effects = new java.util.ArrayList<>();

        @Override
        public void effect(ResourceLocation effect, String node, CompoundTag data) {
            effects.add(effect);
        }
    }
}
