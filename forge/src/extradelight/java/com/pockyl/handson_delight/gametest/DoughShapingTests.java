package com.pockyl.handson_delight.gametest;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.pockyl.handson_delight.platform.Platform;
import com.pockyl.handson_delight.station.DoughShapingStation;

import java.util.List;
import java.util.OptionalInt;
import java.util.UUID;

/**
 * Extra Delight's dough shaping board at the station, on a server: the station is the client's way of clicking that block's own
 * menu, so the tests open the menu and make the station's clicks on it. Each test passes at once where Extra Delight is not there.
 */
public final class DoughShapingTests {
    /** The menu's first hotbar slot: the dough, the result, 27 inventory slots, then the hotbar. */
    private static final int HOTBAR = 29;

    private DoughShapingTests() {
    }

    private static Item item(String namespace, String path) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation(namespace, path));
    }

    /** The board placed in the test, and its menu opened for a player as the block opens it. */
    private static AbstractContainerMenu open(GameTestHelper helper, Player player) {
        BlockPos at = new BlockPos(1, 2, 1);
        helper.setBlock(at.below(), Blocks.OAK_PLANKS);
        helper.setBlock(at, DoughShapingStation.BOARD.get());
        BlockPos pos = helper.absolutePos(at);
        BlockState state = helper.getLevel().getBlockState(pos);
        MenuProvider provider = state.getMenuProvider(helper.getLevel(), pos);
        helper.assertTrue(provider != null, "the board opens a menu");
        AbstractContainerMenu menu = provider.createMenu(7, player.getInventory(), player);
        player.containerMenu = menu;
        return menu;
    }

    /** The station's clicks, made on the menu as the server makes a player's. */
    private static DoughShapingStation.Clicks clicks(AbstractContainerMenu menu, Player player) {
        return new DoughShapingStation.Clicks() {
            @Override
            public void button(int id) {
                menu.clickMenuButton(player, id);
            }

            @Override
            public void click(int slot, int button, ClickType type) {
                menu.clicked(slot, button, type, player);
            }
        };
    }

    private static int count(Inventory inventory, Item item) {
        int count = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).is(item)) {
                count += inventory.getItem(i).getCount();
            }
        }
        return count;
    }

    /** Its shapes are read from the live recipes: cookie doughs into eight shapes of eight pieces, bread dough into the pastas. */
    public static void theDoughBoardReadsItsShapes(GameTestHelper helper) {
        if (!Platform.INSTANCE.isLoaded(DoughShapingStation.MOD_ID)) {
            helper.succeed();
            return;
        }
        List<DoughShapingStation.Shape> all = DoughShapingStation.shapes(helper.getLevel());
        helper.assertTrue(all.size() >= 21, "the board's shapes are read, got " + all.size());
        List<DoughShapingStation.Shape> sugar = DoughShapingStation.shapesOf(helper.getLevel(),
                new ItemStack(item(DoughShapingStation.MOD_ID, "sugar_cookie_dough")));
        helper.assertTrue(sugar.size() == 8 && sugar.stream().allMatch(shape -> shape.pieces().getCount() == 8),
                "sugar cookie dough is cut into eight shapes of eight, got " + sugar.size());
        List<DoughShapingStation.Shape> pasta = DoughShapingStation.shapesOf(helper.getLevel(), new ItemStack(item("farmersdelight", "wheat_dough")));
        helper.assertTrue(pasta.size() == 4 && pasta.stream().anyMatch(shape -> shape.pieces().is(item("farmersdelight", "raw_pasta"))),
                "bread dough is cut into four pastas, got " + pasta.size());
        helper.assertTrue(!DoughShapingStation.takes(helper.getLevel(), new ItemStack(Items.COBBLESTONE)), "a stone is no dough");
        helper.succeed();
    }

    /**
     * Every shape, as the book makes it: the dough goes onto the board by the shift-click, one dough is cut (the shape's button, a
     * click on the result, a click on the slot it goes to) and nothing stays on the cursor, then all the rest (the shift-click on
     * the result).
     */
    public static void everyShapeIsCutThroughTheBoardsMenu(GameTestHelper helper) {
        if (!Platform.INSTANCE.isLoaded(DoughShapingStation.MOD_ID)) {
            helper.succeed();
            return;
        }
        List<DoughShapingStation.Shape> shapes = DoughShapingStation.shapes(helper.getLevel());
        helper.assertTrue(!shapes.isEmpty(), "there are shapes to cut");
        for (DoughShapingStation.Shape shape : shapes) {
            Player player = helper.makeMockSurvivalPlayer();
            AbstractContainerMenu menu = open(helper, player);
            helper.assertTrue(DoughShapingStation.TYPE.menuBinding().accepts(menu.getType()), "the station takes the board's menu");
            Item dough = shape.dough().getItems()[0].getItem();
            Item piece = shape.pieces().getItem();
            int each = shape.pieces().getCount();
            player.getInventory().setItem(0, new ItemStack(dough, 3));
            menu.clicked(HOTBAR, 0, ClickType.QUICK_MOVE, player);
            helper.assertTrue(menu.getSlot(DoughShapingStation.INPUT_SLOT).getItem().is(dough)
                    && menu.getSlot(DoughShapingStation.INPUT_SLOT).getItem().getCount() == 3, shape.id() + ": its dough lies on the board");
            int landed = DoughShapingStation.cut(helper.getLevel(), menu, shape.id(), false, clicks(menu, player));
            helper.assertTrue(landed >= DoughShapingStation.FIRST_INVENTORY, shape.id() + ": one dough is cut");
            helper.assertTrue(count(player.getInventory(), piece) == each, shape.id() + ": one dough gives " + each + ", got "
                    + count(player.getInventory(), piece));
            helper.assertTrue(menu.getCarried().isEmpty(), shape.id() + ": nothing stays on the cursor");
            helper.assertTrue(menu.getSlot(DoughShapingStation.INPUT_SLOT).getItem().getCount() == 2, shape.id() + ": two doughs are left");
            DoughShapingStation.cut(helper.getLevel(), menu, shape.id(), true, clicks(menu, player));
            helper.assertTrue(count(player.getInventory(), piece) == 3 * each, shape.id() + ": the rest is cut at once, got "
                    + count(player.getInventory(), piece));
            helper.assertTrue(menu.getSlot(DoughShapingStation.INPUT_SLOT).getItem().isEmpty(), shape.id() + ": no dough is left");
        }
        helper.succeed();
    }

    /** A shape its dough is not cut into, and pieces with nowhere to go, cut nothing; leaving gives the dough back, as the menu does. */
    public static void nothingIsCutWithoutRoomAndTheDoughComesBack(GameTestHelper helper) {
        if (!Platform.INSTANCE.isLoaded(DoughShapingStation.MOD_ID)) {
            helper.succeed();
            return;
        }
        Item dough = item(DoughShapingStation.MOD_ID, "sugar_cookie_dough");
        DoughShapingStation.Shape cookie = DoughShapingStation.shapesOf(helper.getLevel(), new ItemStack(dough)).get(0);
        DoughShapingStation.Shape pasta = DoughShapingStation.shapesOf(helper.getLevel(), new ItemStack(item("farmersdelight", "wheat_dough"))).get(0);
        // A player of the server's: the menu gives its dough back only to one.
        Player player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "cook"));
        AbstractContainerMenu menu = open(helper, player);
        player.getInventory().setItem(0, new ItemStack(dough, 2));
        menu.clicked(HOTBAR, 0, ClickType.QUICK_MOVE, player);
        helper.assertTrue(DoughShapingStation.cut(helper.getLevel(), menu, pasta.id(), false, clicks(menu, player)) < 0,
                "cookie dough is not cut into pasta");
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
            player.getInventory().setItem(i, new ItemStack(Items.COBBLESTONE, 64));
        }
        helper.assertTrue(DoughShapingStation.cut(helper.getLevel(), menu, cookie.id(), false, clicks(menu, player)) < 0
                && DoughShapingStation.cut(helper.getLevel(), menu, cookie.id(), true, clicks(menu, player)) < 0, "a full inventory takes no pieces");
        helper.assertTrue(menu.getSlot(DoughShapingStation.INPUT_SLOT).getItem().getCount() == 2 && menu.getCarried().isEmpty(),
                "the dough stays whole on the board");
        player.getInventory().setItem(3, ItemStack.EMPTY);
        menu.removed(player);
        helper.assertTrue(count(player.getInventory(), dough) == 2, "leaving gives the dough back");
        helper.succeed();
    }

    /** A use of the board opens its menu the vanilla way: the station hears only that packet, not Forge's own. */
    public static void aUseOpensTheMenuTheVanillaWay(GameTestHelper helper) {
        if (!Platform.INSTANCE.isLoaded(DoughShapingStation.MOD_ID)) {
            helper.succeed();
            return;
        }
        BlockPos at = new BlockPos(1, 2, 1);
        helper.setBlock(at, DoughShapingStation.BOARD.get());
        BlockPos pos = helper.absolutePos(at);
        boolean[] opened = new boolean[1];
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "cook")) {
            @Override
            public OptionalInt openMenu(MenuProvider provider) {
                opened[0] = provider != null;
                return OptionalInt.empty();
            }
        };
        helper.getLevel().getBlockState(pos).use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        helper.assertTrue(opened[0], "the board's menu opens through the player");
        helper.succeed();
    }
}
