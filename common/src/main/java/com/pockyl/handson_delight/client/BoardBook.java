package com.pockyl.handson_delight.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import vectorwing.farmersdelight.common.crafting.CuttingBoardRecipe;

import com.pockyl.diegesis.api.client.StationView;
import com.pockyl.handson_delight.FarmersDelightContent;
import com.pockyl.handson_delight.RecipeParts;
import com.pockyl.handson_delight.HandsOnDelight;
import com.pockyl.handson_delight.assembly.AssemblyRecipes;
import com.pockyl.handson_delight.station.BoardLogic;
import com.pockyl.handson_delight.station.ChoppingBlockStation;
import com.pockyl.handson_delight.station.Cutting;
import com.pockyl.handson_delight.station.CuttingBoardStation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The board's book: what can be cut, listed by what comes off (a cabbage leaf: a cabbage and a knife, with everything else the cut
 * gives at the foot), and the dishes put together on it, what goes down first first. The dishes come from the station's data: a
 * dedicated server
 * sends their recipes nowhere else. A tree's stump ({@code stump}) puts no dish together and splits logs with an axe: its book has
 * no dishes, and a page per log to split instead of Farmer's Delight's stripping.
 */
final class BoardBook implements RecipeBook.Source {
    /** The dishes' recipes as the server last sent them ({@code CuttingBoardStation.EFFECT_BOOK}): the same for every board. */
    private static ListTag received = new ListTag();
    private static final String DISHES = "dishes";
    private static final String KNIFE = "knife";
    /** Cuts made with anything but a knife: an axe, shears, an addon's rolling pin, all under one tab. */
    private static final String TOOLS = "tools";
    /** The pages are read once and shared by every board: a pack's thousand dishes read at each opening froze the game. */
    private static ListTag readFrom;
    private static List<RecipeBook.Page> dishes = List.of();
    /** What goes into the dishes without a page: Modest Meals' meals of free fillings. */
    private static List<Ingredient> unlisted = List.of();
    /** Goes up each time the dishes are read anew: what the drawer shows depends on them. */
    private static int version;
    /** The cuts of the board and, apart, of the stump, and the recipes each was read from. */
    private static final Cuts BOARD = new Cuts();
    private static final Cuts STUMP = new Cuts();
    private final boolean stump;

    BoardBook(boolean stump) {
        this.stump = stump;
    }

    /** The cuts as last read; {@code version} goes up each time they are read anew. */
    private static final class Cuts {
        private Object from;
        private List<RecipeBook.Page> pages = List.of();
        private int version;
    }

    @Override
    public List<RecipeBook.Page> pages(StationView view) {
        List<RecipeBook.Page> pages = new ArrayList<>(dishes(view));
        pages.addAll(cuts(view.level()).pages);
        return pages;
    }

    @Override
    public Object version(StationView view) {
        dishes(view);
        return List.of(version, cuts(view.level()).version);
    }

    /** The cuts, read anew when the recipes are. */
    private Cuts cuts(Level level) {
        Cuts cuts = stump ? STUMP : BOARD;
        List<CuttingBoardRecipe> recipes = Cutting.all(level);
        if (recipes == cuts.from) {
            return cuts;
        }
        List<RecipeBook.Page> pages = new ArrayList<>();
        for (CuttingBoardRecipe recipe : recipes) {
            List<ItemStack> results = RecipeParts.results(recipe);
            if (results.isEmpty() || stump && splitHere(level, recipe)) {
                continue;
            }
            List<Ingredient> ingredients = List.of(RecipeParts.ingredients(recipe).get(0), Cutting.tool(recipe));
            List<ItemStack> foot = results.size() > 1 ? results : List.of();
            pages.add(new RecipeBook.Page(Cutting.id(level, recipe), results.get(0).copy(), ingredients, foot, null, false,
                    toolKind(recipe)));
        }
        if (stump) {
            for (Holder<Item> log : BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.LOGS)) {
                ItemStack planks = ChoppingBlockStation.planks(level, new ItemStack(log));
                if (!planks.isEmpty()) {
                    List<Ingredient> takes = List.of(Ingredient.of(log.value()), Ingredient.of(BuiltInRegistries.ITEM.getOrThrow(ItemTags.AXES)));
                    pages.add(new RecipeBook.Page(splitKey(log.value()), planks, takes, List.of(), null, false, TOOLS));
                }
            }
        }
        cuts.from = recipes;
        cuts.pages = pages;
        cuts.version++;
        return cuts;
    }

    /** Whether the stump splits what {@code recipe} cuts (a log Farmer's Delight strips): the axe splits it there instead. */
    private static boolean splitHere(Level level, CuttingBoardRecipe recipe) {
        for (ItemStack input : RecipeParts.items(RecipeParts.ingredients(recipe).get(0))) {
            if (ChoppingBlockStation.splits(level, input)) {
                return true;
            }
        }
        return false;
    }

    /** The page of a log split on the stump. */
    private static Identifier splitKey(Item log) {
        Identifier id = BuiltInRegistries.ITEM.getKey(log);
        return HandsOnDelight.id("split/" + id.getNamespace() + "/" + id.getPath());
    }

    /**
     * The tabs: everything, the dishes, the knife's cuts, and the cuts of every other tool under one tab, shown by the tool most of
     * them take. One tab per tool overflowed the page with addons, which bring axes, shears, pickaxes and their own tools.
     */
    @Override
    public List<RecipeBook.Tab> tabs(StationView view) {
        List<RecipeBook.Tab> tabs = new ArrayList<>();
        // Everything under a compass, as in vanilla's recipe book.
        tabs.add(new RecipeBook.Tab(null, new ItemStack(Items.COMPASS), Component.translatable("handson_delight.book.tab.all")));
        if (!dishes(view).isEmpty()) {
            tabs.add(new RecipeBook.Tab(DISHES, new ItemStack(BuiltInRegistries.ITEM.getValue(FarmersDelightContent.id("hamburger"))),
                    Component.translatable("handson_delight.book.tab.dishes")));
        }
        Map<Item, Integer> others = new HashMap<>();
        boolean knife = false;
        for (RecipeBook.Page cut : cuts(view.level()).pages) {
            if (KNIFE.equals(cut.kind())) {
                knife = true;
            } else {
                // A cut's page lists its food, then its tool; every log is split with an axe.
                boolean split = cut.key() instanceof Identifier key && key.getPath().startsWith("split/");
                others.merge(split ? Items.IRON_AXE : RecipeParts.items(cut.ingredients().get(1))[0].getItem(), 1, Integer::sum);
            }
        }
        if (knife) {
            tabs.add(new RecipeBook.Tab(KNIFE, new ItemStack(BuiltInRegistries.ITEM.getValue(FarmersDelightContent.id("iron_knife"))),
                    Component.translatable("handson_delight.book.tab.knife")));
        }
        others.entrySet().stream().max(Map.Entry.<Item, Integer>comparingByValue()
                        .thenComparing(entry -> BuiltInRegistries.ITEM.getKey(entry.getKey()).toString(), Comparator.reverseOrder()))
                .ifPresent(most -> tabs.add(new RecipeBook.Tab(TOOLS, new ItemStack(most.getKey()), Component.translatable("handson_delight.book.tab.tools"))));
        return tabs;
    }

    @Override
    public String memory() {
        return (stump ? ChoppingBlockStation.ID : CuttingBoardStation.ID).toString();
    }

    /** What a cut is made with: the knife, or another tool. */
    private static String toolKind(CuttingBoardRecipe recipe) {
        ItemStack knife = new ItemStack(BuiltInRegistries.ITEM.getValue(FarmersDelightContent.id("iron_knife")));
        Ingredient tool = Cutting.tool(recipe);
        if (tool.test(knife)) {
            return KNIFE;
        }
        return RecipeParts.items(tool).length == 0 ? KNIFE : TOOLS;
    }

    static void received(ListTag book) {
        // Sent at every opening: the same recipes keep the pages read from them.
        if (!book.equals(received)) {
            received = book;
        }
    }

    private List<RecipeBook.Page> dishes(StationView view) {
        if (stump) {
            return List.of();
        }
        ListTag book = received;
        if (book != readFrom) {
            readFrom = book;
            List<RecipeBook.Page> read = new ArrayList<>();
            List<Ingredient> others = new ArrayList<>();
            for (AssemblyRecipes.Assembly dish : AssemblyRecipes.read(book)) {
                if (!dish.inBook()) {
                    others.addAll(dish.ingredients());
                    continue;
                }
                List<Ingredient> ingredients = new ArrayList<>(dish.ingredients());
                // What goes down first is listed first.
                ingredients.add(0, ingredients.remove(dish.base()));
                ItemStack result = dish.result().copy();
                read.add(new RecipeBook.Page(dish.id(), result, ingredients, List.of(), null, false, DISHES));
            }
            dishes = read;
            unlisted = List.copyOf(others);
            version++;
        }
        return dishes;
    }

    /** The dishes as last read, a new number each time they change. */
    int dishesVersion(StationView view) {
        dishes(view);
        return version;
    }

    /** Whether {@code stack} goes into one of the dishes put together on the board. */
    boolean goesIntoADish(StationView view, ItemStack stack) {
        return dishes(view).stream().anyMatch(page -> page.ingredients().stream().anyMatch(ingredient -> ingredient.test(stack)))
                || unlisted.stream().anyMatch(ingredient -> ingredient.test(stack));
    }

    /**
     * A dish picked in the book is the one the board makes as soon as the layers make it, even if they could grow into more; what it
     * takes is laid from the inventory, one set or, with shift, a batch. A cut picked is the one the board makes of its food from now
     * on (two mods' sliced bread from one bread); onto an empty board its food comes from the inventory, one or, with shift, the stack.
     */
    @Override
    public void picked(StationView view, RecipeBook.Page page) {
        CompoundTag pick = new CompoundTag();
        // By its recipe: the dishes are read anew when the server sends them, the page may be of the list before.
        if (dishes(view).stream().anyMatch(dish -> dish.key().equals(page.key()))) {
            pick.putString(CuttingBoardStation.DISH, page.key().toString());
        } else if (Cutting.all(view.level()).stream().anyMatch(recipe -> page.key().equals(Cutting.id(view.level(), recipe)))) {
            pick.putString(CuttingBoardStation.CUT, page.key().toString());
        } else {
            return;
        }
        pick.putBoolean(CuttingBoardStation.ALL, Minecraft.getInstance().hasShiftDown());
        view.sendAction(CuttingBoardStation.ACTION_PICK, pick);
    }

    /** The dish the layers make, else what lies on the board to be cut. */
    @Override
    public Object current(StationView view) {
        String dish = view.state().data().getStringOr(CuttingBoardStation.DISH, "");
        if (!dish.isEmpty()) {
            for (RecipeBook.Page page : dishes(view)) {
                if (BuiltInRegistries.ITEM.getKey(page.dish().getItem()).toString().equals(dish)) {
                    return page.key();
                }
            }
        }
        ItemStack onBoard = view.state().getItem(CuttingBoardStation.BOARD_SLOT);
        if (stump && ChoppingBlockStation.splits(view.level(), onBoard)) {
            return splitKey(onBoard.getItem());
        }
        return Cutting.recipesFor(view.level(), onBoard, chosenCut(view)).stream().findFirst().map(recipe -> Cutting.id(view.level(), recipe))
                .orElse(null);
    }

    /** The cut picked in the book for what lies on the board, as the server tells it; null for none. */
    static Identifier chosenCut(StationView view) {
        String cut = view.state().data().getStringOr(CuttingBoardStation.CUT, "");
        return cut.isEmpty() ? null : Identifier.tryParse(cut);
    }

    @Override
    public List<ItemStack> inStation(StationView view) {
        List<ItemStack> there = new ArrayList<>(BoardLogic.layers(view.state()));
        there.add(view.state().getItem(CuttingBoardStation.BOARD_SLOT));
        return there;
    }
}
