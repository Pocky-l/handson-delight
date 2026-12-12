package com.pockyl.handson_delight.gametest;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import com.pockyl.handson_delight.platform.Platform;

/**
 * Food of the best quality, for the tests with Quality Food ({@code -Pqualityfood}): all of it diamond, a dish is diamond for certain, with
 * nothing left to chance.
 */
final class QualityFoodTests {
    private static final String MOD_ID = "quality_food";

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
        quality.putString("type", MOD_ID + ":diamond");
        quality.putInt("level", 3);
        set(stack, quality(), quality);
        return stack;
    }

    static boolean isDiamond(ItemStack stack) {
        return stack.has(quality()) && String.valueOf(stack.get(quality())).contains("diamond");
    }

    private static DataComponentType<?> quality() {
        return BuiltInRegistries.DATA_COMPONENT_TYPE.get(ResourceLocation.fromNamespaceAndPath(MOD_ID, "quality"));
    }

    private static <T> void set(ItemStack stack, DataComponentType<T> type, CompoundTag value) {
        stack.set(type, type.codecOrThrow().parse(NbtOps.INSTANCE, value).getOrThrow());
    }
}
