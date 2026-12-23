package com.pockyl.handson_delight.station;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import com.pockyl.diegesis.api.Diegesis;
import com.pockyl.diegesis.api.state.SlotRef;
import com.pockyl.diegesis.api.state.StationSchema;
import com.pockyl.diegesis.api.station.MenuBinding;
import com.pockyl.diegesis.api.station.StationType;
import com.pockyl.handson_delight.HandsOnDelight;
import com.pockyl.handson_delight.platform.Platform;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Extra Delight's dough shaping board as a station: flour on the counter, its rolling pin and its two cutters. The block has no
 * block entity: the dough lies in the slot of its own menu, a shape is one of that menu's buttons and the pieces are its result. So
 * the station works through that menu, every click here is the click its screen would send, and leaving gives the dough back as
 * closing that screen does. Sneaking keeps its own menu.
 */
public final class DoughShapingStation {
    public static final ResourceLocation ID = HandsOnDelight.id("dough_shaping");
    public static final String MOD_ID = "extradelight";
    /** Extra Delight's block, its menu and its recipe type have one id. */
    public static final ResourceLocation HOST = new ResourceLocation(MOD_ID, "dough_shaping");

    /** The dough on the board: one stack. */
    public static final String INPUT = "input";
    public static final SlotRef INPUT_REF = SlotRef.of(INPUT, 0);
    /** The menu's slots: the dough, the pieces, then the inventory with the hotbar last. */
    public static final int INPUT_SLOT = 0;
    public static final int RESULT_SLOT = 1;
    public static final int FIRST_INVENTORY = 2;

    public static final Supplier<Block> BOARD = () -> BuiltInRegistries.BLOCK.get(HOST);

    public static final StationSchema SCHEMA = StationSchema.builder().slots(INPUT, 1).build();

    /** Bound by the menu's name: Extra Delight registers it after the stations are built. */
    public static final StationType TYPE = Diegesis.station(ID)
            .block(BOARD)
            .schema(SCHEMA)
            .menu(MenuBinding.named(HOST).slots(INPUT, INPUT_SLOT, 1).build())
            .orientation(StationType.Orientation.BLOCK)
            .openWhen((player, pos, state) -> !player.isSecondaryUseActive())
            .hidesBlock()
            .build();

    private DoughShapingStation() {
    }

    /** From the client's entry point: the station is the client's own way of using the block's menu. */
    public static void register() {
        if (Platform.INSTANCE.isLoaded(MOD_ID)) {
            Diegesis.register(TYPE);
        }
    }

    /** A shape: its recipe, the dough it is cut from and what one dough gives. */
    public record Shape(ResourceLocation id, Ingredient dough, ItemStack pieces) {
    }

    /** The clicks the station makes on the menu, as the menu's own screen sends them; game tests make them on the menu itself. */
    public interface Clicks {
        /** One of the menu's buttons: a shape. */
        void button(int id);

        void click(int slot, int button, ClickType type);
    }

    /** Extra Delight's recipes are single item recipes, as the stonecutter's are; null without the mod. */
    @SuppressWarnings("unchecked")
    private static RecipeType<SingleItemRecipe> recipes() {
        return (RecipeType<SingleItemRecipe>) BuiltInRegistries.RECIPE_TYPE.get(HOST);
    }

    /** Every shape of the live recipes, in no order, each once: the 1.20.1 build ships most of its recipes twice, under two ids. */
    public static List<Shape> shapes(Level level) {
        RecipeType<SingleItemRecipe> type = recipes();
        return type == null ? List.of() : once(read(level, level.getRecipeManager().getAllRecipesFor(type)));
    }

    /** The shapes a dough can be cut into, each once. */
    public static List<Shape> shapesOf(Level level, ItemStack dough) {
        return once(buttons(level, dough));
    }

    /** The menu's buttons for a dough, in their order: the menu asks the recipes the same way. */
    private static List<Shape> buttons(Level level, ItemStack dough) {
        RecipeType<SingleItemRecipe> type = recipes();
        if (type == null || dough.isEmpty()) {
            return List.of();
        }
        return read(level, level.getRecipeManager().getRecipesFor(type, new SimpleContainer(dough), level));
    }

    /** Of the shapes that cut the same pieces from the same dough only the one with the lowest id, so every list keeps the same one. */
    private static List<Shape> once(List<Shape> shapes) {
        return shapes.stream().filter(shape -> shapes.stream().noneMatch(other -> other.id().compareTo(shape.id()) < 0
                && ItemStack.matches(other.pieces(), shape.pieces()) && other.dough().toJson().equals(shape.dough().toJson()))).toList();
    }

    private static List<Shape> read(Level level, List<SingleItemRecipe> recipes) {
        List<Shape> shapes = new ArrayList<>();
        for (SingleItemRecipe recipe : recipes) {
            ItemStack pieces = recipe.getResultItem(level.registryAccess());
            if (!pieces.isEmpty() && !recipe.getIngredients().isEmpty()) {
                shapes.add(new Shape(recipe.getId(), recipe.getIngredients().get(0), pieces.copy()));
            }
        }
        return shapes;
    }

    /** Whether the board shapes this stack into anything. */
    public static boolean takes(Level level, ItemStack stack) {
        return !shapesOf(level, stack).isEmpty();
    }

    /** The menu's button for a shape of the dough that lies in it; -1 when that dough is not cut into it. */
    public static int button(Level level, AbstractContainerMenu menu, ResourceLocation shape) {
        List<Shape> shapes = buttons(level, menu.getSlot(INPUT_SLOT).getItem());
        for (int i = 0; i < shapes.size(); i++) {
            if (shapes.get(i).id().equals(shape)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Cuts the dough in the menu into a shape: the shape's button, then all the dough gives (the shift-click on the result) or one
     * dough's pieces (a click on the result, then on the inventory slot they go to, so nothing stays on the cursor). Returns the
     * menu slot the pieces went to first, or -1 when nothing was cut: no such shape of this dough, a stack on the cursor in the
     * way, or no room.
     */
    public static int cut(Level level, AbstractContainerMenu menu, ResourceLocation shape, boolean all, Clicks clicks) {
        int button = button(level, menu, shape);
        if (button < 0) {
            return -1;
        }
        clicks.button(button);
        ItemStack pieces = menu.getSlot(RESULT_SLOT).getItem();
        if (pieces.isEmpty() || !all && !menu.getCarried().isEmpty()) {
            return -1;
        }
        int landing = landing(menu, pieces, !all);
        if (landing < 0) {
            return -1;
        }
        if (all) {
            clicks.click(RESULT_SLOT, 0, ClickType.QUICK_MOVE);
        } else {
            clicks.click(RESULT_SLOT, 0, ClickType.PICKUP);
            clicks.click(landing, 0, ClickType.PICKUP);
        }
        return landing;
    }

    /**
     * The menu slot the pieces go to, as the shift-click on the result fills the inventory: a stack of them with room first, then
     * an empty slot, each from the hotbar's end back; -1 when there is none. {@code whole}: all of {@code made} must fit there
     * (one dough's pieces put by hand), else any room does (a shift-click spills over).
     */
    public static int landing(AbstractContainerMenu menu, ItemStack made, boolean whole) {
        int last = menu.slots.size() - 1;
        for (int i = last; i >= FIRST_INVENTORY; i--) {
            Slot slot = menu.getSlot(i);
            ItemStack there = slot.getItem();
            int room = Math.min(there.getMaxStackSize(), slot.getMaxStackSize(there)) - there.getCount();
            if (!there.isEmpty() && ItemStack.isSameItemSameTags(there, made) && (whole ? room >= made.getCount() : room > 0)) {
                return i;
            }
        }
        for (int i = last; i >= FIRST_INVENTORY; i--) {
            if (!menu.getSlot(i).hasItem() && menu.getSlot(i).mayPlace(made)) {
                return i;
            }
        }
        return -1;
    }
}
