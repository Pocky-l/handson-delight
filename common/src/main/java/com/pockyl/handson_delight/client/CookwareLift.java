package com.pockyl.handson_delight.client;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;

import com.pockyl.diegesis.api.client.DiegesisClient;
import com.pockyl.diegesis.api.client.StationBehavior;
import com.pockyl.diegesis.api.client.StationView;
import com.pockyl.handson_delight.platform.Platform;

import vectorwing.farmersdelight.common.block.CookingPotBlock;
import vectorwing.farmersdelight.common.block.CuttingBoardBlock;
import vectorwing.farmersdelight.common.block.SkilletBlock;

/**
 * Culinary Compat draws Farmer's Delight's cooking pot, skillet and cutting board, and every block of their classes, a pixel lower
 * on any block of Cooking for Blockheads but its cooking table (its counters' tops are that much lower). The scene of such a
 * station stands as low, or the cookware jumps a pixel as the player comes to it and leaves.
 */
final class CookwareLift {
    private static final String CULINARY_COMPAT = "culinarycompat";
    private static final String COOKING_FOR_BLOCKHEADS = "cookingforblockheads";
    private static final ResourceLocation COOKING_TABLE = ResourceLocation.tryParse("cookingforblockheads:cooking_table");
    /** Pixels Culinary Compat moves the cookware down. */
    private static final float DROP = -1.0F;
    private static final StationBehavior NONE = new StationBehavior() {
    };

    private CookwareLift() {
    }

    static void register() {
        if (!Platform.INSTANCE.isLoaded(CULINARY_COMPAT)) {
            return;
        }
        DiegesisClient.addBehavior(view -> isCookware(view.level().getBlockState(view.pos()).getBlock()) ? new Lift() : NONE);
    }

    private static boolean isCookware(Block block) {
        return block instanceof CookingPotBlock || block instanceof SkilletBlock || block instanceof CuttingBoardBlock;
    }

    /** Culinary Compat's own test: the block below is Cooking for Blockheads' and not its cooking table. */
    private static boolean sunk(BlockGetter level, BlockPos pos) {
        ResourceLocation below = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos.below()).getBlock());
        return COOKING_FOR_BLOCKHEADS.equals(below.getNamespace()) && !below.equals(COOKING_TABLE);
    }

    /** Follows the block under the cookware: a counter put there or taken away while the station is shown. */
    private static final class Lift implements StationBehavior {
        @Override
        public void onSceneReady(StationView view) {
            update(view);
        }

        @Override
        public void tick(StationView view) {
            update(view);
        }

        private static void update(StationView view) {
            view.setLift(sunk(view.level(), view.pos()) ? DROP : 0.0F);
        }
    }
}
