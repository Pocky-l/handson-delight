package com.pockyl.handson_delight.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import com.pockyl.handson_delight.platform.Platform;

/**
 * Food of the best quality, for the tests with Quality Food ({@code -Pqualityfood}): all of it diamond, a dish is diamond for certain, with
 * nothing left to chance.
 */
final class QualityFoodTests {
    private static final String MOD_ID = "quality_food";
    private static final int DIAMOND = 3;

    private QualityFoodTests() {
    }

    /** Without Quality Food there is nothing to test: the test has passed. */
    static boolean missing(GameTestHelper helper) {
        if (Platform.INSTANCE.isLoaded(MOD_ID)) {
            return false;
        }
        helper.succeed();
        return true;
    }

    static ItemStack diamond(Item item, int count) {
        ItemStack stack = new ItemStack(item, count);
        CompoundTag quality = new CompoundTag();
        quality.putInt("quality", DIAMOND);
        stack.getOrCreateTag().put(MOD_ID, quality);
        return stack;
    }

    static boolean isDiamond(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().getCompound(MOD_ID).getInt("quality") == DIAMOND;
    }
}
