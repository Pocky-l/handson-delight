package com.pockyl.handson_delight.fabric;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

import com.pockyl.handson_delight.gametest.MealMasteryTests;

import java.util.UUID;

/** {@link MealMasteryTests} on Fabric: it passes at once without Meal Mastery ({@code -Pmealmastery} puts it in). */
public final class FabricMealMasteryTests implements FabricGameTest {
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void aDishTakenAtAStationIsMastered(GameTestHelper helper) {
        MealMasteryTests.aDishTakenAtAStationIsMastered(helper, FakePlayer.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "cook")));
    }
}
