package com.pockyl.handson_delight.station;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import com.pockyl.diegesis.api.Diegesis;
import com.pockyl.diegesis.api.state.SlotRules;
import com.pockyl.diegesis.api.state.StationSchema;
import com.pockyl.diegesis.api.station.StationType;
import com.pockyl.handson_delight.HandsOnDelight;
import com.pockyl.handson_delight.KitchenRecipes;
import com.pockyl.handson_delight.platform.Platform;

import java.util.function.Supplier;

/**
 * Ube's Delight's baking mat as a station: food is laid on it (flour things down, milk poured, eggs cracked, sugar shaken out), and a
 * rolling pin is pushed to and fro over it until it is dough, then a pastry. Nothing on the mat opens: the scene draws what lies on
 * it, also for passers-by, and every roll goes through the mat's own code.
 */
public final class BakingMatStation {
    public static final String MOD_ID = "ubesdelight";
    public static final Identifier ID = HandsOnDelight.id("ubes_baking_mat");

    /** Where a stack let go over the mat is caught: one slot that never keeps anything. */
    public static final String HAND = "hand";

    /**
     * Custom actions. {@code put}: one of the stack on the cursor, or in inventory slot {@link #FROM}, goes on; with {@link #ALL} as
     * many as make a recipe.
     */
    public static final String ACTION_PUT = "put";
    /** {@code back}: the food at place {@link #PLACE} goes back to the cook. */
    public static final String ACTION_BACK = "back";
    /**
     * {@code roll}: the pin on the cursor, or the first in the inventory that rolls it, has gone over what lies there, {@link #STAGE}
     * (-1 raw); with {@link #ALL} every roll left.
     */
    public static final String ACTION_ROLL = "roll";
    /** {@code fill}: a recipe picked in the book ({@link #DISH}) is laid from the inventory; {@link #ALL} makes a batch of it. */
    public static final String ACTION_FILL = "fill";
    public static final String FROM = "from";
    public static final String ALL = "all";
    public static final String DISH = "dish";
    public static final String STAGE = "stage";
    public static final String PLACE = "place";
    /** Station data: how many sets the last roll makes, 1 when no batch was asked for. */
    public static final String BATCH = "batch";

    /** Food went on: {@link #STACKS} at the places from {@link #PLACE} on; what lay there before went back ({@link #OFF}) first. */
    public static final Identifier EFFECT_LAID = HandsOnDelight.id("ubes_baking_mat_laid");
    /** Food came off place {@link #PLACE}: {@link #STACK}. The last one lies there now. */
    public static final Identifier EFFECT_BACK = HandsOnDelight.id("ubes_baking_mat_back");
    /** Rolled: {@link #STACK} is the dough lying there now (empty: nothing), {@link #STACKS} what the cook got. */
    public static final Identifier EFFECT_ROLLED = HandsOnDelight.id("ubes_baking_mat_rolled");
    /** What the mat would not take: {@link #STACK}. */
    public static final Identifier EFFECT_REFUSED = HandsOnDelight.id("ubes_baking_mat_refused");
    public static final String STACK = "stack";
    public static final String STACKS = "stacks";
    public static final String OFF = "off";

    public static final StationSchema SCHEMA = StationSchema.builder()
            .slots(HAND, 1, SlotRules.DEFAULT)
            .build();

    @SuppressWarnings("removal")
    public static final Supplier<Block> MAT = () -> BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(MOD_ID, "baking_mat_bamboo"));

    /** The mat is the block itself; the scene turns to the side the cook comes from, the places keep the mat's facing. */
    public static final StationType TYPE = Diegesis.station(ID)
            .block(MAT)
            .schema(SCHEMA)
            .logic(BakingMatLogic::new)
            .orientation(StationType.Orientation.PLAYER)
            .openWhen(BakingMatStation::opens)
            .build();

    private BakingMatStation() {
    }

    public static boolean isLoaded() {
        return Platform.INSTANCE.isLoaded(MOD_ID);
    }

    public static void register() {
        if (isLoaded()) {
            Diegesis.register(TYPE);
            // The clients read the mat's recipes too: its book, what goes on, how many rolls are left.
            KitchenRecipes.sync(() -> BuiltInRegistries.RECIPE_TYPE.getValue(Identifier.fromNamespaceAndPath(MOD_ID, "baking_mat")));
        }
    }

    /** With an empty hand, food of some recipe, a rolling pin, or a kitchen thing it has no use for. Sneaking keeps the mat's own use. */
    public static boolean opens(Player player, BlockPos pos, BlockState state) {
        KitchenMat mat = KitchenMat.of(player.level().getBlockEntity(pos));
        if (player.isSecondaryUseActive() || mat == null) {
            return false;
        }
        ItemStack held = player.getMainHandItem();
        return held.isEmpty() || KitchenMat.isFood(mat, held) || KitchenMat.isPin(mat, held)
                || StoveStation.isKitchenThing(player.level(), held);
    }
}
