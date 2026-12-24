package com.pockyl.handson_delight.gametest;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import com.pockyl.handson_delight.station.BowlLogic;

/**
 * Extra Delight's stations, run with {@code -Pextradelight} only: with Extra Delight the other tests that make Farmer's Delight's
 * stews, hot cocoa, apple pie or dough fail by design, so these have a namespace of their own.
 */
@GameTestHolder("handson_extradelight")
@PrefixGameTestTemplate(false)
public final class ExtraDelightGameTests {
    private ExtraDelightGameTests() {
    }

    @GameTest(template = "empty")
    public static void everyMixingFromItsFoodDroppedIn(GameTestHelper helper) {
        BowlTests.everyMixingFromItsFoodDroppedIn(helper);
    }

    @GameTest(template = "empty")
    public static void theBowlReadsItsRecipes(GameTestHelper helper) {
        BowlTests.theBowlReadsItsRecipes(helper);
    }

    @GameTest(template = "empty")
    public static void aLiquidIsPouredAndDrawnBack(GameTestHelper helper) {
        BowlTests.aLiquidIsPouredAndDrawnBack(helper);
    }

    @GameTest(template = "empty")
    public static void anEggIsCrackedForItsWhite(GameTestHelper helper) {
        BowlTests.anEggIsCrackedForItsWhite(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void eggMixIsStirredByCircles(GameTestHelper helper) {
        BowlTests.eggMixIsStirredByCircles(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 160)
    public static void aBowlfulIsStirredAtOnceAndWaitsForItsBowls(GameTestHelper helper) {
        BowlTests.aBowlfulIsStirredAtOnceAndWaitsForItsBowls(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void theWrongUtensilStirsNothing(GameTestHelper helper) {
        BowlTests.theWrongUtensilStirsNothing(helper);
    }

    @GameTest(template = "empty")
    public static void theBookFillsFoodAndLiquids(GameTestHelper helper) {
        BowlTests.theBookFillsFoodAndLiquids(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void creamGoesOnToTheButterPicked(GameTestHelper helper) {
        BowlTests.creamGoesOnToTheButterPicked(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void waitingCreamGoesOnToTheFrostingPicked(GameTestHelper helper) {
        BowlTests.waitingCreamGoesOnToTheFrostingPicked(helper);
    }

    @GameTest(template = "empty")
    public static void everyEdAgingFromItsFoodDroppedIn(GameTestHelper helper) {
        EdVatTests.everyEdAgingFromItsFoodDroppedIn(helper);
    }

    @GameTest(template = "empty")
    public static void theEdVatReadsItsRecipes(GameTestHelper helper) {
        EdVatTests.theEdVatReadsItsRecipes(helper);
    }

    @GameTest(template = "empty")
    public static void liquidIsPouredAndDrawnBack(GameTestHelper helper) {
        EdVatTests.liquidIsPouredAndDrawnBack(helper);
    }

    @GameTest(template = "empty")
    public static void sauerkrautAgesInItsStagesAndIsDrawnIntoBowls(GameTestHelper helper) {
        EdVatTests.sauerkrautAgesInItsStagesAndIsDrawnIntoBowls(helper);
    }

    @GameTest(template = "empty")
    public static void theEdLidIsABlockOnTheVat(GameTestHelper helper) {
        EdVatTests.theEdLidIsABlockOnTheVat(helper);
    }

    @GameTest(template = "empty")
    public static void aLidComesOnlyWhenTheCookBringsIt(GameTestHelper helper) {
        EdVatTests.aLidComesOnlyWhenTheCookBringsIt(helper);
    }

    @GameTest(template = "empty")
    public static void aLidSetAsideDropsWhenItsPlaceIsTaken(GameTestHelper helper) {
        EdVatTests.aLidSetAsideDropsWhenItsPlaceIsTaken(helper);
    }

    @GameTest(template = "empty")
    public static void edContainersInTheirSlotWorkAsBefore(GameTestHelper helper) {
        EdVatTests.edContainersInTheirSlotWorkAsBefore(helper);
    }

    @GameTest(template = "empty")
    public static void everyEdBakingFromItsFoodLaidIn(GameTestHelper helper) {
        EdOvenTests.everyEdBakingFromItsFoodLaidIn(helper);
    }

    @GameTest(template = "empty")
    public static void theEdOvenReadsItsRecipes(GameTestHelper helper) {
        EdOvenTests.theEdOvenReadsItsRecipes(helper);
    }

    @GameTest(template = "empty")
    public static void bakewareStandsInTheOvenAndComesBack(GameTestHelper helper) {
        EdOvenTests.bakewareStandsInTheOvenAndComesBack(helper);
    }

    @GameTest(template = "empty")
    public static void doughWithoutItsSheetWaitsForIt(GameTestHelper helper) {
        EdOvenTests.doughWithoutItsSheetWaitsForIt(helper);
    }

    @GameTest(template = "empty")
    public static void aRightClickLaysOneAndTheDoughBringsItsSheet(GameTestHelper helper) {
        EdOvenTests.aRightClickLaysOneAndTheDoughBringsItsSheet(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 700)
    public static void cookiesBakeWithTheSheetPushedIn(GameTestHelper helper) {
        EdOvenTests.cookiesBakeWithTheSheetPushedIn(helper);
    }

    @GameTest(template = "empty")
    public static void theMeltingPotReadsItsRecipes(GameTestHelper helper) {
        MeltingPotTests.theMeltingPotReadsItsRecipes(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void chocolateMeltsAndIsDrawnIntoABottle(GameTestHelper helper) {
        MeltingPotTests.chocolateMeltsAndIsDrawnIntoABottle(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void aBlockMeltsIntoFourBottlesAllDrawn(GameTestHelper helper) {
        MeltingPotTests.aBlockMeltsIntoFourBottlesAllDrawn(helper);
    }

    @GameTest(template = "empty")
    public static void theGratersCutsAreGrated(GameTestHelper helper) {
        GraterTests.theGratersCutsAreGrated(helper);
    }

    @GameTest(template = "empty")
    public static void everyChillingFromItsThingsLaidIn(GameTestHelper helper) {
        ChillerTests.everyChillingFromItsThingsLaidIn(helper);
    }

    @GameTest(template = "empty")
    public static void theChillerReadsItsRecipes(GameTestHelper helper) {
        ChillerTests.theChillerReadsItsRecipes(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void aBarSetsByHand(GameTestHelper helper) {
        ChillerTests.aBarSetsByHand(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 1000)
    public static void iceCreamSetsFromTheBook(GameTestHelper helper) {
        ChillerTests.iceCreamSetsFromTheBook(helper);
    }

    @GameTest(template = "empty")
    public static void aContainerGoesWhereWhatIsSetUpWantsIt(GameTestHelper helper) {
        ChillerTests.aContainerGoesWhereWhatIsSetUpWantsIt(helper);
    }

    @GameTest(template = "empty")
    public static void milkIsPouredForABowlAndLaidInForATray(GameTestHelper helper) {
        ChillerTests.milkIsPouredForABowlAndLaidInForATray(helper);
    }

    @GameTest(template = "empty")
    public static void aLiquidGoesIntoTheTankAndBackOut(GameTestHelper helper) {
        ChillerTests.aLiquidGoesIntoTheTankAndBackOut(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 700)
    public static void aFullPanStopsTheColdUntilItIsEmptied(GameTestHelper helper) {
        ChillerTests.aFullPanStopsTheColdUntilItIsEmptied(helper);
    }

    @GameTest(template = "empty")
    public static void theDoughBoardReadsItsShapes(GameTestHelper helper) {
        DoughShapingTests.theDoughBoardReadsItsShapes(helper);
    }

    @GameTest(template = "empty")
    public static void everyShapeIsCutThroughTheBoardsMenu(GameTestHelper helper) {
        DoughShapingTests.everyShapeIsCutThroughTheBoardsMenu(helper);
    }

    @GameTest(template = "empty")
    public static void nothingIsCutWithoutRoomAndTheDoughComesBack(GameTestHelper helper) {
        DoughShapingTests.nothingIsCutWithoutRoomAndTheDoughComesBack(helper);
    }

    @GameTest(template = "empty")
    public static void aUseOpensTheMenuTheVanillaWay(GameTestHelper helper) {
        DoughShapingTests.aUseOpensTheMenuTheVanillaWay(helper);
    }

    /** Extra Delight sifts an ingredient's items once, not at every look: a book of a thousand dishes froze the game. */
    @GameTest(template = "empty")
    public static void anIngredientsItemsAreSiftedOnce(GameTestHelper helper) {
        Ingredient eggs = Ingredient.of(BowlLogic.EGGS);
        ItemStack[] first = eggs.getItems();
        helper.assertTrue(first.length > 0 && first == eggs.getItems(), "the sifted list is kept");
        helper.assertTrue(eggs.test(new ItemStack(Items.EGG)) && !eggs.test(new ItemStack(Items.STONE)), "an egg is one of the eggs, a stone is not");
        Ingredient.invalidateAll();
        helper.assertTrue(eggs.test(new ItemStack(Items.EGG)), "an egg is one of the eggs after the tags are read again");
        helper.succeed();
    }
}
