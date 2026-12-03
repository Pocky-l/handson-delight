package com.pockyl.handson_delight.gametest;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import com.pockyl.handson_delight.FarmersDelightContent;
import com.pockyl.handson_delight.KitchenTags;
import com.pockyl.handson_delight.platform.Platform;
import com.pockyl.handson_delight.station.Cutting;
import com.pockyl.handson_delight.station.KitchenMeltingPot;

import java.util.Arrays;

/** Extra Delight's box grater at the cutting board. Passes at once where Extra Delight is not there. */
public final class GraterTests {
    private GraterTests() {
    }

    /**
     * Every cut that takes the box grater is grated, not chopped as with a knife: the grater is one of {@code handson_delight:graters},
     * which the board's strokes read, and none of those cuts takes a knife (Discord, 2026-12-03: "a knife disguised as a box grater").
     */
    public static void theGratersCutsAreGrated(GameTestHelper helper) {
        if (!Platform.INSTANCE.isLoaded(KitchenMeltingPot.MOD_ID)) {
            helper.succeed();
            return;
        }
        ItemStack grater = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(KitchenMeltingPot.MOD_ID, "grater")));
        helper.assertTrue(KitchenTags.is(grater, KitchenTags.GRATERS), "the box grater is a grater");
        ItemStack knife = new ItemStack(BuiltInRegistries.ITEM.get(FarmersDelightContent.id("iron_knife")));
        long grated = Cutting.all(helper.getLevel()).stream().map(Cutting::tool).filter(tool -> tool.test(grater)).peek(tool -> {
            helper.assertTrue(!tool.test(knife), "a cut that takes the grater takes no knife");
            helper.assertTrue(Arrays.stream(tool.getItems()).anyMatch(stack -> KitchenTags.is(stack, KitchenTags.GRATERS)),
                    "a cut that takes the grater lists a grater");
        }).count();
        helper.assertTrue(grated >= 8, "Extra Delight's eight grated cuts are found, got " + grated);
        helper.succeed();
    }
}
