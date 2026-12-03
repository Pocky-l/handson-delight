package com.pockyl.handson_delight.client;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import com.pockyl.diegesis.api.client.StationView;
import com.pockyl.handson_delight.station.DoughShapingStation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The dough board's book is its list of shapes: what each dough is cut into and how many pieces one dough gives. The page open is
 * the shape the cutter cuts; a shape picked lays its dough on the board from the inventory when another or none lies there.
 */
final class DoughShapingBook implements RecipeBook.Source {
    private final DoughShapingBehavior board;

    DoughShapingBook(DoughShapingBehavior board) {
        this.board = board;
    }

    @Override
    public List<RecipeBook.Page> pages(StationView view) {
        List<RecipeBook.Page> pages = new ArrayList<>();
        for (DoughShapingStation.Shape shape : DoughShapingStation.shapes(view.level())) {
            pages.add(new RecipeBook.Page(shape.id(), shape.pieces().copy(), List.of(shape.dough()), List.of(), null, false, kind(shape)));
        }
        return pages;
    }

    /** A shape's kind is the dough it is cut from: the first item of what its recipe takes. */
    private static String kind(DoughShapingStation.Shape shape) {
        ItemStack[] doughs = shape.dough().getItems();
        return doughs.length == 0 ? "" : BuiltInRegistries.ITEM.getKey(doughs[0].getItem()).toString();
    }

    /** A tab a dough, the one with the most shapes first, under the dough's own item and name. */
    @Override
    public List<RecipeBook.Tab> tabs(StationView view) {
        Map<String, Long> counts = new LinkedHashMap<>();
        DoughShapingStation.shapes(view.level()).forEach(shape -> counts.merge(kind(shape), 1L, Long::sum));
        if (counts.size() < 2) {
            return List.of();
        }
        List<RecipeBook.Tab> tabs = new ArrayList<>();
        tabs.add(new RecipeBook.Tab(null, new ItemStack(Items.COMPASS), Component.translatable("handson_delight.book.tab.all")));
        counts.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed()).forEach(entry -> {
            ItemStack icon = BuiltInRegistries.ITEM.getOptional(ResourceLocation.tryParse(entry.getKey())).map(ItemStack::new)
                    .orElse(ItemStack.EMPTY);
            if (!icon.isEmpty()) {
                tabs.add(new RecipeBook.Tab(entry.getKey(), icon, icon.getHoverName()));
            }
        });
        return tabs;
    }

    @Override
    public String memory() {
        return "dough_shaping";
    }

    @Override
    public void picked(StationView view, RecipeBook.Page page) {
        if (page.key() instanceof ResourceLocation shape) {
            board.shape(view, shape);
        }
    }

    @Override
    public List<ItemStack> inStation(StationView view) {
        return List.of(view.state().getItem(DoughShapingStation.INPUT_REF));
    }

    /** A page stays open while the board is empty or its dough can be cut into that shape. */
    @Override
    public boolean fits(StationView view, Object key) {
        ItemStack dough = view.state().getItem(DoughShapingStation.INPUT_REF);
        return dough.isEmpty() || DoughShapingStation.shapesOf(view.level(), dough).stream().anyMatch(shape -> shape.id().equals(key));
    }
}
