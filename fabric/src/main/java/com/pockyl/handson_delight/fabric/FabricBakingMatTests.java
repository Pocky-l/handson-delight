package com.pockyl.handson_delight.fabric;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

import com.pockyl.handson_delight.gametest.BakingMatTests;

/**
 * {@link BakingMatTests} on Fabric: they run when the game starts with {@code -Dfabric-api.gametest}, and pass at once without Ube's
 * Delight ({@code -Paddons} puts it in).
 */
public final class FabricBakingMatTests {
    @GameTest(maxTicks = 100)
    public void everyBakingMatRecipeIsMade(GameTestHelper helper) {
        BakingMatTests.everyBakingMatRecipeIsMade(helper);
    }

    @GameTest(maxTicks = 100)
    public void bakingMatTakesOnlyWhatBakes(GameTestHelper helper) {
        BakingMatTests.bakingMatTakesOnlyWhatBakes(helper);
    }

    @GameTest(maxTicks = 100)
    public void bakingMatBookLaysWhatIsMissing(GameTestHelper helper) {
        BakingMatTests.bakingMatBookLaysWhatIsMissing(helper);
    }

    @GameTest(maxTicks = 100)
    public void bakingMatMakesABatch(GameTestHelper helper) {
        BakingMatTests.bakingMatMakesABatch(helper);
    }

    @GameTest(maxTicks = 100)
    public void bakingMatRollsWhatTheCookSaw(GameTestHelper helper) {
        BakingMatTests.bakingMatRollsWhatTheCookSaw(helper);
    }

    @GameTest(maxTicks = 100)
    public void bakingMatIsFedAndRolledByMachines(GameTestHelper helper) {
        BakingMatTests.bakingMatIsFedAndRolledByMachines(helper);
    }

    @GameTest(maxTicks = 100)
    public void bakingMatIsFreedWhenItsDoughIsGone(GameTestHelper helper) {
        BakingMatTests.bakingMatIsFreedWhenItsDoughIsGone(helper);
    }

    @GameTest(maxTicks = 100)
    public void bakingMatOpensForTheCook(GameTestHelper helper) {
        BakingMatTests.bakingMatOpensForTheCook(helper);
    }
}
