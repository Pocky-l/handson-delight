package com.pockyl.handson_delight.fabric;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

import com.pockyl.handson_delight.gametest.BakingMatTests;

/**
 * {@link BakingMatTests} on Fabric: they run when the game starts with {@code -Dfabric-api.gametest}, and pass at once without Ube's
 * Delight ({@code -Paddons} puts it in).
 */
public final class FabricBakingMatTests implements FabricGameTest {
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void everyBakingMatRecipeIsMade(GameTestHelper helper) {
        BakingMatTests.everyBakingMatRecipeIsMade(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void bakingMatTakesOnlyWhatBakes(GameTestHelper helper) {
        BakingMatTests.bakingMatTakesOnlyWhatBakes(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void bakingMatBookLaysWhatIsMissing(GameTestHelper helper) {
        BakingMatTests.bakingMatBookLaysWhatIsMissing(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void bakingMatMakesABatch(GameTestHelper helper) {
        BakingMatTests.bakingMatMakesABatch(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void bakingMatRollsWhatTheCookSaw(GameTestHelper helper) {
        BakingMatTests.bakingMatRollsWhatTheCookSaw(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void bakingMatIsFedAndRolledByMachines(GameTestHelper helper) {
        BakingMatTests.bakingMatIsFedAndRolledByMachines(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void bakingMatIsFreedWhenItsDoughIsGone(GameTestHelper helper) {
        BakingMatTests.bakingMatIsFreedWhenItsDoughIsGone(helper);
    }

    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void bakingMatOpensForTheCook(GameTestHelper helper) {
        BakingMatTests.bakingMatOpensForTheCook(helper);
    }
}
