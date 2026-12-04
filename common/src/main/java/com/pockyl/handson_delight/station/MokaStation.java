package com.pockyl.handson_delight.station;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;

import com.pockyl.diegesis.api.Diegesis;
import com.pockyl.diegesis.api.state.ControlSpec;
import com.pockyl.diegesis.api.state.SlotRules;
import com.pockyl.diegesis.api.state.StationSchema;
import com.pockyl.diegesis.api.state.TankSpec;
import com.pockyl.diegesis.api.station.StationType;
import com.pockyl.handson_delight.HandsOnDelight;
import com.pockyl.handson_delight.KitchenTags;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Youkai's Homecoming's moka pot as a station: its lid flips up, the ground coffee drops in and the water is poured over it, the pot
 * stands on the heat until the coffee has come up, and it is poured out of the spout into a bottle. Milk, cream, ice or cocoa go in
 * with an espresso the same way for its other coffees. The pot makes its own recipes, whoever is at it; the station does by hand what
 * its menu did.
 */
public final class MokaStation {
    public static final ResourceLocation ID = HandsOnDelight.id("youkai_moka_pot");

    public static final String INGREDIENTS = "ingredients";
    /** The coffee made and waiting in the pot: a window on its meal slot, for the clients to see; nothing is put there. */
    public static final String MEAL = "meal";
    /** Coffee the pot bottled by itself (bottles a hopper or its menu put in): taken from beside the pot. */
    public static final String SERVED = "served";
    public static final String DRINK = "drink";
    public static final String PROGRESS = "progress";
    public static final String HEATED = "heated";
    /** Whether the lid is up (1) or down (0): the station's alone, up only while somebody works at the pot. */
    public static final String LID = "lid";

    /** A custom action: the lid is flipped up or shut; data {@link #OPEN}. */
    public static final String ACTION_LID = "lid";
    public static final String OPEN = "open";
    /**
     * A custom action: a bottle is filled at the spout, the one on the cursor, or with {@link #FROM_INVENTORY} one from the inventory
     * for an empty hand, or with {@link #FROM} the stack in that inventory slot (Shift + click); {@link #ALL}: every serving.
     */
    public static final String ACTION_USE = "use";
    public static final String ALL = "all";
    public static final String FROM_INVENTORY = "from_inventory";
    public static final String FROM = "from";
    /** A custom action: a recipe picked in the book; its ingredients go in from the inventory. Data: {@link #DISH}, {@link #ALL}. */
    public static final String ACTION_FILL = "fill";
    public static final String DISH = "dish";
    /** A custom action: the pot was opened with an ingredient in the hand ({@link #FROM}: its hotbar slot), and one goes in. */
    public static final String ACTION_PUT = "put";
    /** A custom action: the last liquid poured in is taken back out, in its container, by an empty hand on it. */
    public static final String ACTION_TAKE_BACK = "take_back";
    /** In the station's data: how long the coffee still takes, ticks; the container the waiting coffee is poured into. */
    public static final String LEFT = "left";
    public static final String CONTAINER = "container";
    /** Played for everybody who sees it: coffee poured out of the spout. Data: {@link #VESSEL}, {@link #FILLED}, {@link #COUNT}. */
    public static final ResourceLocation EFFECT_SERVED = HandsOnDelight.id("moka_served");
    public static final String VESSEL = "vessel";
    public static final String FILLED = "filled";
    public static final String COUNT = "count";

    public static final Supplier<Block> MOKA_POT = () -> Youkai.block("moka_pot");

    public static final StationSchema SCHEMA = StationSchema.builder()
            .slots(INGREDIENTS, KitchenMoka.INGREDIENTS, SlotRules.DEFAULT.kept())
            .slots(MEAL, 1, SlotRules.DEFAULT.kept().accepts(stack -> false))
            .slots(SERVED, 1, SlotRules.DEFAULT.kept().accepts(stack -> false))
            .tank(DRINK, TankSpec.of(100))
            .control(PROGRESS, ControlSpec.stepped(0.0F, 1.0F, 100, 0.0F).locked())
            .control(HEATED, ControlSpec.stepped(0.0F, 1.0F, 1, 0.0F).locked())
            .control(LID, ControlSpec.stepped(0.0F, 1.0F, 1, 0.0F).locked())
            .build();

    /** The pot's block is hidden while somebody works at it: the scene shows it, its lid up or tipped to pour. */
    public static final StationType TYPE = Diegesis.station(ID)
            .block(MOKA_POT)
            .schema(SCHEMA)
            .logic(MokaLogic::new)
            .orientation(StationType.Orientation.PLAYER)
            .openWhen(MokaStation::opens)
            .hidesBlock()
            .idleLogic()
            .build();

    private static RecipeManager readFrom;
    private static List<CookingPotRecipe> read = List.of();

    private MokaStation() {
    }

    /** Only Youkai's Homecoming has a moka pot (Youkai's Feasts, its food on its own, has none). */
    public static void register() {
        if (Youkai.HOMECOMING.equals(Youkai.MOD_ID) && Youkai.isLoaded()) {
            Diegesis.register(TYPE);
        }
    }

    /**
     * Sneaking keeps the pot's own use (its menu, its handle); a bottle in the hand with coffee waiting keeps its quick filling in the
     * world.
     */
    private static boolean opens(Player player, BlockPos pos, BlockState state) {
        if (player.isSecondaryUseActive()) {
            return false;
        }
        KitchenMoka moka = KitchenMoka.of(player.level().getBlockEntity(pos));
        // No moka pot of ours: a version of the mod its station does not fit, which keeps its own use.
        return moka != null && !canServe(moka, player.getMainHandItem());
    }

    /** Whether {@code stack} is filled at the spout now: the container of the coffee waiting in the pot. */
    public static boolean canServe(KitchenMoka moka, ItemStack stack) {
        ItemStack container = moka.handson$container();
        return !stack.isEmpty() && !moka.handson$meal().isEmpty() && !container.isEmpty() && ItemStack.isSameItem(stack, container);
    }

    /** The pot's recipes, in the recipe manager's order, read once for each recipe manager. */
    public static List<CookingPotRecipe> recipes(Level level) {
        if (level == null) {
            return List.of();
        }
        RecipeManager manager = level.getRecipeManager();
        if (manager == readFrom) {
            return read;
        }
        RecipeType<?> type = BuiltInRegistries.RECIPE_TYPE.get(Youkai.id("moka_pot"));
        List<CookingPotRecipe> recipes = new ArrayList<>();
        if (type != null) {
            for (Recipe<?> recipe : manager.getRecipes()) {
                if (recipe.getType() == type && recipe instanceof CookingPotRecipe coffee && !coffee.getIngredients().isEmpty()) {
                    recipes.add(coffee);
                }
            }
        }
        readFrom = manager;
        read = List.copyOf(recipes);
        return read;
    }

    /** Whether some recipe of the pot takes {@code stack}: only that goes in. */
    public static boolean isIngredient(Level level, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        for (CookingPotRecipe recipe : recipes(level)) {
            for (Ingredient ingredient : recipe.getIngredients()) {
                if (ingredient.test(stack)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Whether {@code stack} is a liquid poured into the pot rather than dropped in: water (a water bottle), milk, cream, a coffee
     * (an espresso for the other coffees), anything in a container that stays behind.
     */
    public static boolean isPoured(Level level, ItemStack stack) {
        if (stack.is(Items.POTION) || KitchenTags.is(stack, KitchenTags.POURED) || stack.getItem().hasCraftingRemainingItem()) {
            return true;
        }
        for (CookingPotRecipe recipe : recipes(level)) {
            if (level != null && ItemStack.isSameItem(recipe.getResultItem(level.registryAccess()), stack)) {
                return true;
            }
        }
        return false;
    }
}
