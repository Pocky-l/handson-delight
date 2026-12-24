package com.pockyl.handson_delight.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import com.pockyl.handson_delight.FarmersDelightContent;
import com.pockyl.handson_delight.MealMastery;
import com.pockyl.handson_delight.platform.Platform;

/** Meal Mastery credits what is cooked at a station. Passes at once where it is not there. */
public final class MealMasteryTests {
    private MealMasteryTests() {
    }

    /**
     * A stew taken from the pot counts once, long after the click that opened the station and in the second after it alike; put back in
     * and taken again it does not count again.
     */
    public static void aDishTakenAtAStationIsMastered(GameTestHelper helper, ServerPlayer cook) {
        if (!Platform.INSTANCE.isLoaded(MealMastery.MOD_ID)) {
            helper.succeed();
            return;
        }
        ResourceLocation stew = FarmersDelightContent.id("beef_stew");
        BlockPos at = new BlockPos(1, 2, 1);
        helper.setBlock(at, BuiltInRegistries.BLOCK.get(FarmersDelightContent.id("cooking_pot")));
        BlockPos pos = helper.absolutePos(at);
        click(cook, pos);
        MealMastery.opened(cook, pos);
        MealMastery.tick();
        helper.assertTrue(tracked(cook).contains("no interaction window") || tracked(cook).contains("no tracking state"),
                "its own second after the click is left out, got " + tracked(cook));
        cook.getInventory().setItem(3, new ItemStack(BuiltInRegistries.ITEM.get(stew), 2));
        MealMastery.tick();
        helper.assertTrue(prepared(cook, stew) == 2, "two stews taken are two prepared, got " + prepared(cook, stew));
        MealMastery.tick();
        ItemStack taken = cook.getInventory().removeItemNoUpdate(3);
        MealMastery.tick();
        cook.getInventory().setItem(5, taken);
        MealMastery.tick();
        helper.assertTrue(prepared(cook, stew) == 2, "put down and taken back they are not, got " + prepared(cook, stew));
        helper.runAfterDelay(60, () -> {
            cook.getInventory().setItem(6, new ItemStack(BuiltInRegistries.ITEM.get(stew)));
            MealMastery.tick();
            helper.assertTrue(prepared(cook, stew) == 3, "a stew taken three seconds later counts, got " + prepared(cook, stew));
            cook.discard();
            helper.succeed();
        });
    }

    private static void click(ServerPlayer cook, BlockPos pos) {
        call("event.CulinaryHooks", "onBlockUsed", new Class<?>[] {ServerPlayer.class, BlockPos.class, BlockState.class}, cook, pos,
                cook.level().getBlockState(pos));
    }

    private static String tracked(ServerPlayer cook) {
        return (String) call("tracking.CookingTracker", "describe", new Class<?>[] {ServerPlayer.class, long.class}, cook,
                (long) cook.getServer().getTickCount());
    }

    private static long prepared(ServerPlayer cook, ResourceLocation dish) {
        return (Long) call("api.MealMasteryApi", "timesPrepared", new Class<?>[] {ServerPlayer.class, ResourceLocation.class}, cook, dish);
    }

    private static Object call(String type, String method, Class<?>[] takes, Object... with) {
        try {
            return Class.forName("com.xirc.mealmastery." + type).getMethod(method, takes).invoke(null, with);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
