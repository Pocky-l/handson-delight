package com.pockyl.handson_delight.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import vectorwing.farmersdelight.common.crafting.CookingPotRecipe;

import com.pockyl.diegesis.api.client.DiegesisParticles;
import com.pockyl.diegesis.api.client.MeshShape;
import com.pockyl.diegesis.api.client.NodeView;
import com.pockyl.diegesis.api.client.StationBehavior;
import com.pockyl.diegesis.api.client.StationView;
import com.pockyl.diegesis.api.event.SceneEvent;
import com.pockyl.diegesis.api.scene.Visual;
import com.pockyl.diegesis.api.state.StationState;
import com.pockyl.handson_delight.HandsOnDelight;
import com.pockyl.handson_delight.station.MokaLogic;
import com.pockyl.handson_delight.station.MokaStation;
import com.pockyl.handson_delight.station.StationRecipes;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What the moka pot shows while somebody works at it: its lid flipped up on its hinge, the ground coffee in its upper chamber and the
 * water, milk or espresso poured over it, the coffee coming up over the heat with steam at the spout. A bottle is filled at the spout:
 * the pot is lifted by its handle and tipped over it, as at the kettle ({@link KettleCups}).
 */
public final class MokaBehavior implements StationBehavior {
    private static final String[] ITEM_NODES = {"item_0", "item_1", "item_2", "item_3"};
    private static final String[] BADGE_PARTS = {"badge", "dial_track", "dial", "flame", "flame_lit", "preview"};
    private static final String[] SHOWN_IN_USE = {"moka", "pot", "lid", "drink", "spout", "mouth", "base", "handle", "body_north",
            "body_south", "body_west", "body_east"};
    @SuppressWarnings("removal")
    private static final ResourceLocation BADGE_TEXTURE = new ResourceLocation("minecraft", "block/white_concrete");
    private static final ResourceLocation LIQUID = HandsOnDelight.id("drink");

    /** The upper chamber, in pixels of the pot (its middle at 0, the spout to -z): its floor, where a full pot stands, its rim. */
    private static final float FLOOR = 4.0F;
    private static final float FULL = 7.5F;
    private static final float TOP = 8.0F;
    /** The pot's middle, which it is turned, tipped and made smaller about while it is in the hand; where the coffee leaves the spout. */
    private static final Vector3f MIDDLE = new Vector3f(0.0F, 4.5F, 0.0F);
    private static final Vector3f LIP = new Vector3f(0.0F, 7.7F, -4.6F);
    /** Pouring, as at the kettle: the pot hops up into the cook's hand and towards them (pixels), a little smaller, tipped over the cup. */
    private static final float LIFT = 4.0F;
    private static final float HELD_CLOSER = 6.0F;
    private static final float HOP = 1.0F;
    private static final float IN_HAND = 0.8F;
    private static final float TILT = 60.0F;
    private static final float LEAN_BACK = 10.0F;
    private static final float BOUNCE = 0.08F;
    private static final float BOUNCE_TIME = 0.25F;
    /** The way to the scene's camera and to its right, level (youkai_moka_pot.json looks as the kettle's camera does). */
    private static final Vector3f TO_CAMERA = new Vector3f(-1.0F, 0.0F, -1.0F).normalize();
    private static final Vector3f POUR_WAY = new Vector3f(-1.0F, 0.0F, 1.0F).normalize();
    /** Where a bottle on the cursor is filled: anywhere on the pot but its lid. */
    private static final List<String> CUP_AT = List.of("spout", "body_north", "body_south", "body_west", "body_east", "handle", "base",
            "mouth", "drink");
    /** Where an empty hand pours into the bottle offered under the spout: the spout, or the pot taken by its body or handle. */
    private static final List<String> OFFER_AT = List.of("spout", "body_north", "body_south", "body_west", "body_east", "handle", "base");
    /** The lid flips up on its hinge at the back, seconds each way, degrees. */
    private static final float LID_MOVE = 0.3F;
    /** Seconds the cook's model keeps its hand on the lid after it has come to rest: a hand is slower than the lid. */
    private static final float LID_IN_HAND = 0.45F;
    private static final float LID_OPEN = 105.0F;
    /** Where the things in the chamber lie, pixels from its middle. */
    private static final float[][] LIE_AT = {{-0.6F, 0.5F}, {0.6F, -0.5F}, {0.5F, 0.7F}, {-0.5F, -0.7F}};
    private static final float COLOUR_BY = 0.75F;
    private static final int WATER_ALPHA = 0x96;
    private static final int DARK_METAL = 0x2A2228;
    private static final int DRINK_ALPHA = 0xD8;
    /** How much bluer than red and green a pixel is to be the glass of a mug. */
    private static final int GLASS_BLUE = 24;
    private static final int STEAM_COLOR = 0x96FFFFFF;
    private static final Vector3f STEAM_OUT = new Vector3f(0.0F, 4.0F, 0.0F);
    private static final float ARRIVE_STAGGER = 0.16F;
    private static final float ARRIVE_TIME = 0.4F;
    private static final float ARRIVE_ARC = 3.0F;
    /** Where a liquid is poured in from, pixels over the rim, how high its container is drawn, how far over the rim its lip is held. */
    private static final float POUR_FROM_ABOVE = 7.0F;
    private static final float POUR_SIZE = 3.0F;
    private static final float POUR_OVER_TOP = 1.5F;
    /** The badge, as the kettle's. */
    private static final int PLATE_COLOR = 0x8C1E140C;
    private static final int DIAL_COLOR = 0xFFFFCB6B;
    private static final int TRACK_COLOR = 0x50FFF2DC;
    private static final int FLAME_COLOR = 0xFFFF9A3C;
    private static final int FLAME_TOP = -15;
    private static final float DONE_SWELL = 0.35F;
    private static final float DONE_TIME = 0.6F;
    private static final float READY_BREATH = 0.04F;
    private static final Vector3f ICON_MIDDLE = new Vector3f(8.0F, 8.0F, 8.0F);
    private static final int BAR_LEFT = -7;
    private static final int BAR_TOP = 10;
    private static final int BAR_LENGTH = 14;
    private static final int OFFERED = 0x8CFFFFFF;
    private static final float LEVEL_FOLLOW = 1.6F;

    private final RecipeBook book = new RecipeBook(new MokaBook());
    private final UsableCache usable = new UsableCache();
    private final KettleCups cups = new KettleCups();
    private final ItemStack[] shown = new ItemStack[ITEM_NODES.length];
    private final float[] arriveAge = new float[ITEM_NODES.length];
    private final Vector3f[] arriveFrom = new Vector3f[ITEM_NODES.length];
    private final Deque<ItemStack> toPour = new ArrayDeque<>();
    private float time;
    private float lid;
    private boolean wasOpen;
    private boolean sawLid;
    private Boolean lidAsked;
    private float lidAskedAt;
    /** The lid, or whatever else the station moves by itself, in the hand of the cook's model. */
    private final ModelHand hand = new ModelHand();
    private float level;
    private float bubbles;
    private float steam;
    private float shownTurn = Float.NaN;
    private String drawnDial = "";
    private ItemStack dish = ItemStack.EMPTY;
    private Item shownDish;
    private boolean making;
    private int servings;
    private boolean ready;
    private int lastMeal = -1;
    private float doneAt = -10.0F;
    private int liquidColor;
    private ItemStack offered = ItemStack.EMPTY;
    private Item offeredItem;
    private NodeView mokaNode;
    private KitchenMotions.Pour pour;
    private float landedAt = -10.0F;
    private float lastHold;

    public MokaBehavior(StationView view) {
        Arrays.fill(shown, ItemStack.EMPTY);
        Arrays.fill(arriveAge, Float.NaN);
    }

    @Override
    public void onSceneReady(StationView view) {
        drawnDial = "";
        shownDish = null;
        shownTurn = Float.NaN;
        if (pour != null) {
            pour.stop();
            pour = null;
        }
        toPour.clear();
        view.node("dial").ifPresent(dial -> dial.setTint(DIAL_COLOR));
        view.node("dial_track").ifPresent(track -> track.setTint(TRACK_COLOR));
        view.node("flame").ifPresent(track -> track.setTint(TRACK_COLOR));
        view.node("flame_lit").ifPresent(flame -> flame.setTint(FLAME_COLOR));
        view.node("badge").ifPresent(plate -> {
            plate.setTint(PLATE_COLOR);
            MeshShape.Builder plateShape = MeshShape.builder();
            PotBehavior.pixels(plateShape, -10, -17, 20, 36);
            PotBehavior.pixels(plateShape, -9, -18, 18, 1);
            PotBehavior.pixels(plateShape, -9, 19, 18, 1);
            plate.setShape(plateShape.build(), BADGE_TEXTURE, true);
        });
        MeshShape.Builder flame = MeshShape.builder();
        KettleBehavior.glyph(flame, PotBehavior.FLAME, -2, FLAME_TOP);
        MeshShape flameShape = flame.build();
        view.node("flame").ifPresent(node -> node.setShape(flameShape, BADGE_TEXTURE, true));
        view.node("flame_lit").ifPresent(node -> node.setShape(flameShape, BADGE_TEXTURE, true));
        for (String part : BADGE_PARTS) {
            view.node(part).ifPresent(node -> node.setOnTop(true));
        }
        view.node("book_open").ifPresent(node -> node.setPainter(book));
        view.node("offer").ifPresent(node -> node.setOnTop(true));
        cups.ready(view);
        lid = isLidOpen(view) ? 1.0F : 0.0F;
        wasOpen = lid > 0.0F;
        lastMeal = -1;
        refresh(view);
    }

    @Override
    public void onOpen(StationView view) {
        usable.clear();
        view.setInventoryFilter(stack -> usable.test(stack, it -> usable(view, it)));
        book.opened(view);
        // What the cook came with is meant for the pot: one of it goes in, the lid flipped up for it.
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && view.openedByUse() && player.inventoryMenu.getCarried().isEmpty()
                && MokaStation.isIngredient(view.level(), player.getMainHandItem())) {
            CompoundTag how = new CompoundTag();
            how.putInt(MokaStation.FROM, player.getInventory().selected);
            view.sendAction(MokaStation.ACTION_PUT, how);
        }
        refresh(view);
    }

    @Override
    public void onClose(StationView view) {
        book.shut(view);
        cups.clear(view);
        refresh(view);
    }

    @Override
    public void onStateChanged(StationView view, StationState.Changes changes) {
        refresh(view);
    }

    /** The lid still on its way, or a bottle still being filled, after the last one left: the scene keeps standing in for the block. */
    @Override
    public boolean holdsBlock(StationView view) {
        return !view.isInUse() && (lid > 0.0F && lid < 1.0F || cups.hold() > 0.0F);
    }

    /** What the inventory at the pot shows: what goes into it, and the bottles its coffees are poured into. */
    private boolean usable(StationView view, ItemStack stack) {
        if (MokaStation.isIngredient(view.level(), stack)) {
            return true;
        }
        return MokaStation.recipes(view.level()).stream().anyMatch(recipe -> ItemStack.isSameItem(recipe.getOutputContainer(), stack));
    }

    @Override
    public void onEvent(StationView view, SceneEvent event) {
        if (!(event instanceof SceneEvent.Click click)) {
            return;
        }
        if (click.node().equals("lid") && click.button() == 0) {
            toggleLid(view);
        } else if (click.node().equals("book_open")) {
            book.click(view, click.button());
        } else if (OFFER_AT.contains(click.node()) && click.button() <= 1 && !offered.isEmpty()) {
            boolean all = Screen.hasShiftDown();
            pourOut(view, offered, false, all);
            CompoundTag how = new CompoundTag();
            how.putBoolean(MokaStation.FROM_INVENTORY, true);
            how.putBoolean(MokaStation.ALL, all);
            view.sendAction(MokaStation.ACTION_USE, how);
        } else if (click.node().equals("drink") && click.button() == 0 && isLidOpen(view)) {
            // An empty hand in the liquid takes back the last thing poured in.
            view.sendAction(MokaStation.ACTION_TAKE_BACK, new CompoundTag());
        }
    }

    @Override
    public boolean onKey(StationView view, int keyCode, int scanCode, int modifiers) {
        return book.key(view, keyCode, modifiers);
    }

    @Override
    public boolean onChar(StationView view, char character, int modifiers) {
        return book.typed(view, character);
    }

    @Override
    public boolean onScroll(StationView view, String node, double amount) {
        return "book_open".equals(node) && book.scroll(amount);
    }

    /** A bottle brought onto the pot is filled at the spout; the book and the lid take their clicks; the rest drops in at the opening. */
    @Override
    public boolean onItemClick(StationView view, String node, ItemStack stack, int button, boolean shift) {
        if ("book_open".equals(node)) {
            book.click(view, button);
            return true;
        }
        if ("lid".equals(node)) {
            toggleLid(view);
            return true;
        }
        if (CUP_AT.contains(node) && canServe(view, stack) && !MokaStation.isIngredient(view.level(), stack)) {
            pourOut(view, stack, true, shift);
            CompoundTag how = new CompoundTag();
            how.putBoolean(MokaStation.ALL, shift);
            view.sendAction(MokaStation.ACTION_USE, how);
            return true;
        }
        return ("mouth".equals(node) || "drink".equals(node)) && isLidOpen(view) && FullZone.offer(view, MokaStation.INGREDIENTS, stack, button);
    }

    /** Shift + click on a bottle in the inventory fills it, or the whole stack, at the spout. */
    @Override
    public boolean onInventoryShiftClick(StationView view, int slot, ItemStack stack) {
        if (!canServe(view, stack) || MokaStation.isIngredient(view.level(), stack)) {
            return false;
        }
        pourOut(view, stack, false, true);
        CompoundTag how = new CompoundTag();
        how.putBoolean(MokaStation.ALL, true);
        how.putInt(MokaStation.FROM, slot);
        view.sendAction(MokaStation.ACTION_USE, how);
        return true;
    }

    /** Whether {@code stack} is filled at the spout now, as the station tells it: coffee waits, and it is that coffee's bottle. */
    private static boolean canServe(StationView view, ItemStack stack) {
        ItemStack meal = view.state().getItems(MokaStation.MEAL)[0];
        String container = view.state().data().getString(MokaStation.CONTAINER);
        return !stack.isEmpty() && !meal.isEmpty() && !container.isEmpty()
                && container.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }

    private boolean isLidOpen(StationView view) {
        boolean open = view.isInUse() && view.state().getControl(MokaStation.LID) > 0.5F;
        if (lidAsked != null && (lidAsked == open || time - lidAskedAt > 1.0F)) {
            lidAsked = null;
        }
        return lidAsked != null ? lidAsked : open;
    }

    private void toggleLid(StationView view) {
        if (cups.busy()) {
            return;
        }
        boolean open = !isLidOpen(view);
        lidAsked = open;
        lidAskedAt = time;
        CompoundTag data = new CompoundTag();
        data.putBoolean(MokaStation.OPEN, open);
        view.sendAction(MokaStation.ACTION_LID, data);
        hand.take(view, "lid", LID_MOVE + LID_IN_HAND);
    }

    /** The cook pours coffee into {@code vessel}: the bottle comes to the spout at the click, before the pot answers. */
    private void pourOut(StationView view, ItemStack vessel, boolean fromHand, boolean all) {
        ItemStack meal = view.state().getItems(MokaStation.MEAL)[0];
        if (meal.isEmpty()) {
            return;
        }
        cups.pour(view, vessel, meal.copyWithCount(1), LIQUID, drinkColour(meal), fromHand, all);
    }

    @Override
    public void onEffect(StationView view, ResourceLocation effect, String node, CompoundTag data) {
        if (!MokaStation.EFFECT_SERVED.equals(effect)) {
            return;
        }
        Item vessel = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(data.getString(MokaStation.VESSEL)));
        Item filled = BuiltInRegistries.ITEM.get(ResourceLocation.tryParse(data.getString(MokaStation.FILLED)));
        if (vessel == Items.AIR || filled == Items.AIR) {
            return;
        }
        ItemStack drink = new ItemStack(filled);
        cups.served(new ItemStack(vessel), drink, LIQUID, drinkColour(drink), data.getInt(MokaStation.COUNT));
    }

    private static int drinkColour(ItemStack drink) {
        return DRINK_ALPHA << 24 | coffeeColour(drink) & 0xFFFFFF;
    }

    /**
     * What a drink looks like poured. Homecoming draws its coffees in a glass mug, not in the bottle they are poured into, so the
     * pixels that differ from the bottle are mostly the mug's glass: the coffee is then the commonest colour that is not glass.
     */
    private static int coffeeColour(ItemStack drink) {
        int colour = KitchenLooks.liquidColor(drink);
        if (!isGlass(colour)) {
            return colour;
        }
        return ItemVoxels.icon(drink).map(icon -> {
            Map<Integer, Integer> counts = new HashMap<>();
            for (int row = 0; row < icon.height(); row++) {
                for (int column = 0; column < icon.width(); column++) {
                    int pixel = icon.color(column, row);
                    if (icon.solid(column, row) && !isGlass(pixel)) {
                        counts.merge(pixel | 0xFF000000, 1, Integer::sum);
                    }
                }
            }
            return counts.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(colour);
        }).orElse(colour);
    }

    /** Whether a colour is glass: clearly bluer than it is red or green, as no coffee, milk or cream is. */
    private static boolean isGlass(int colour) {
        int red = colour >> 16 & 0xFF;
        int green = colour >> 8 & 0xFF;
        int blue = colour & 0xFF;
        return blue - Math.max(red, green) > GLASS_BLUE;
    }

    private float surfaceY() {
        return FLOOR + (FULL - FLOOR) * level;
    }

    /** A point in the pot's own frame (pixels from its middle, the spout to -z), in the scene: turned with the pot. */
    private Vector3f potPoint(float x, float y, float z) {
        Vector3f local = new Vector3f(x, y, z);
        return mokaNode == null ? local.add(8.0F, 0.0F, 8.0F) : mokaNode.sceneMatrix().transformPosition(local);
    }

    private Vector3f heldOffset(float hold) {
        Vector3f closer = new Vector3f(TO_CAMERA).mul(HELD_CLOSER * hold);
        if (mokaNode != null) {
            new Matrix4f(mokaNode.sceneMatrix()).invert().transformDirection(closer);
        }
        return closer.add(0.0F, LIFT * hold + HOP * Mth.sin(Mth.PI * hold), 0.0F);
    }

    private static float lean(float hold, float tip) {
        return -TILT * tip + LEAN_BACK * Mth.sin(Mth.PI * hold) * (1.0F - tip);
    }

    private float scaleOf(float hold) {
        float bounce = time - landedAt < BOUNCE_TIME ? BOUNCE * Mth.sin(Mth.PI * (time - landedAt) / BOUNCE_TIME) : 0.0F;
        return Mth.lerp(hold, 1.0F, IN_HAND) * (1.0F + bounce);
    }

    /** How far the pot is turned about its middle to stand side on to the cook as it is picked up, degrees, the shorter way. */
    private float turnTo(float hold) {
        if (mokaNode == null || hold <= 0.0F) {
            return 0.0F;
        }
        Vector3f way = new Matrix4f(mokaNode.sceneMatrix()).invert().transformDirection(new Vector3f(POUR_WAY));
        return (float) Mth.atan2(-way.x, -way.z) * Mth.RAD_TO_DEG * hold;
    }

    private Matrix4f tipped(float hold, float tip) {
        Vector3f off = heldOffset(hold).add(MIDDLE);
        return new Matrix4f().translate(off).rotateY(turnTo(hold) * Mth.DEG_TO_RAD).rotateX(lean(hold, tip) * Mth.DEG_TO_RAD)
                .scale(scaleOf(hold)).translate(-MIDDLE.x, -MIDDLE.y, -MIDDLE.z);
    }

    private Vector3f lipAt(float hold, float tip) {
        Vector3f local = tipped(hold, tip).transformPosition(new Vector3f(LIP));
        return potPoint(local.x, local.y, local.z);
    }

    private Vector3f spoutFacing() {
        if (mokaNode == null) {
            return new Vector3f(0.0F, 0.0F, -1.0F);
        }
        Vector3f way = mokaNode.sceneMatrix().transformDirection(new Vector3f(0.0F, 0.0F, -1.0F));
        return way.set(way.x, 0.0F, way.z).normalize();
    }

    private void refresh(StationView view) {
        ItemStack[] items = view.state().getItems(MokaStation.INGREDIENTS);
        List<Integer> arrivals = new ArrayList<>();
        for (int i = 0; i < ITEM_NODES.length && i < items.length; i++) {
            boolean came = !items[i].isEmpty() && (shown[i].isEmpty() || !ItemStack.isSameItem(shown[i], items[i])
                    || items[i].getCount() > shown[i].getCount());
            if (came && view.isFocused()) {
                if (MokaStation.isPoured(view.level(), items[i])) {
                    // A liquid is poured in from its container, never dropped in whole.
                    toPour.add(items[i].copyWithCount(1));
                } else if (shown[i].isEmpty()) {
                    arrivals.add(i);
                }
            }
            if (items[i].isEmpty()) {
                arriveAge[i] = Float.NaN;
            }
            shown[i] = items[i].copy();
        }
        if (arrivals.size() > 1) {
            float height = TOP + POUR_FROM_ABOVE;
            for (int k = 0; k < arrivals.size(); k++) {
                int index = arrivals.get(k);
                arriveAge[index] = -k * ARRIVE_STAGGER;
                arriveFrom[index] = FromPlayer.point(view, height, k, arrivals.size()).orElse(new Vector3f(8.0F, height, 8.0F));
            }
        } else {
            arrivals.forEach(index -> dropIn(view, index));
        }
        colour(view);
    }

    private void dropIn(StationView view, int index) {
        if (view.state().getTank(MokaStation.DRINK).amount() > 0) {
            view.playSound(PotSounds.PLOP, ITEM_NODES[index], 0.3F, 1.3F + 0.05F * index);
        } else {
            view.playSound(SoundEvents.LANTERN_HIT, ITEM_NODES[index], 0.2F, 1.7F);
        }
    }

    /**
     * The liquid's colour: the coffee waiting in the pot, else what was poured in (water as the biome's, darkened in the pot), moving
     * towards the coffee it becomes as it comes up.
     */
    private void colour(StationView view) {
        ItemStack meal = view.state().getItems(MokaStation.MEAL)[0];
        ItemStack[] items = view.state().getItems(MokaStation.INGREDIENTS);
        CookingPotRecipe recipe = recipeOf(view, items);
        int colour;
        if (!meal.isEmpty()) {
            colour = drinkColour(meal);
        } else {
            colour = 0;
            int mixed = 0;
            for (ItemStack stack : items) {
                if (stack.isEmpty() || !MokaStation.isPoured(view.level(), stack)) {
                    continue;
                }
                int one = stack.is(Items.POTION) ? WATER_ALPHA << 24 | KettleBehavior.blend(BiomeColors.getAverageWaterColor(view.level(), view.pos()),
                        DARK_METAL, 0.5F) & 0xFFFFFF : drinkColour(stack);
                colour = mixed == 0 ? one : KettleBehavior.blend(colour, one, 1.0F / (mixed + 1));
                mixed++;
            }
            if (mixed == 0) {
                colour = WATER_ALPHA << 24;
            }
        }
        float progress = view.state().getControl(MokaStation.PROGRESS);
        making = recipe != null;
        if (recipe != null && progress > 0.0F) {
            colour = KettleBehavior.blend(colour, drinkColour(recipe.getResultItem(view.level().registryAccess())),
                    KitchenMotions.smooth(progress / COLOUR_BY));
        }
        liquidColor = colour & 0xFFFFFF;
        int shownColour = colour;
        view.node("drink").ifPresent(node -> node.setLiquidColor(shownColour));
        boolean wasReady = ready;
        ready = recipe == null && !meal.isEmpty();
        servings = meal.getCount();
        dish = recipe != null ? recipe.getResultItem(view.level().registryAccess()) : meal.copyWithCount(1);
        if (lastMeal >= 0 && servings > lastMeal && view.isInUse()) {
            done(view);
        } else if (ready && !wasReady && lastMeal == 0) {
            done(view);
        }
        lastMeal = servings;
    }

    /** The recipe what lies in the pot makes, as the station lays it out. */
    private static CookingPotRecipe recipeOf(StationView view, ItemStack[] items) {
        if (Arrays.stream(items).allMatch(ItemStack::isEmpty)) {
            return null;
        }
        StationRecipes.Candidate<CookingPotRecipe> found = StationRecipes.reads(MokaLogic.candidates(view.level()), List.of(items));
        return found == null ? null : found.recipe();
    }

    @Override
    public void frame(StationView view, float dt) {
        time += dt;
        hand.frame(view, dt);
        mokaNode = view.node("moka").orElse(null);
        boolean inUse = view.isInUse();
        boolean lidOpen = isLidOpen(view);
        boolean shownHere = view.isBlockHidden();
        if (lidOpen != wasOpen && sawLid && shownHere) {
            view.playSound(SoundEvents.LANTERN_HIT, "lid", 0.3F, lidOpen ? 1.7F : 1.5F);
        }
        sawLid = true;
        wasOpen = lidOpen;
        for (String id : SHOWN_IN_USE) {
            view.node(id).ifPresent(node -> node.setVisible(shownHere));
        }
        String standsOn = support(view.level().getBlockState(view.pos()));
        view.node("tray").ifPresent(node -> node.setVisible(shownHere && standsOn.equals("tray")));
        turnToBlock(view);
        float tip = cups.tip();
        float hold = cups.hold();
        if (hold > 0.0F && lastHold <= 0.0F) {
            view.playSound(SoundEvents.LANTERN_HIT, "spout", 0.25F, 1.6F);
        } else if (hold <= 0.0F && lastHold > 0.0F) {
            landedAt = time;
            view.playSound(SoundEvents.LANTERN_PLACE, "spout", 0.3F, 1.5F);
        }
        lastHold = hold;
        // The cook's model has the pot by its handle from the moment it leaves the stove until it stands again, its eyes on the cup.
        hand.hold(view, "pot", hold > 0.0F, "pour");
        float scale = scaleOf(hold);
        float leaning = lean(hold, tip);
        float turning = turnTo(hold);
        Vector3f off = tipped(hold, tip).transformPosition(new Vector3f());
        view.node("pot").ifPresent(pot -> {
            pot.moveTo(off.x, off.y, off.z, 0.0F);
            pot.rotateTo(leaning, turning, 0.0F, 0.0F);
            pot.scaleTo(scale, 0.0F);
        });
        moveLid(view, dt, lidOpen);
        boolean open = lidOpen && lid >= 1.0F && hold <= 0.0F;
        view.node("mouth").ifPresent(node -> node.setEnabled(open));
        level = Mth.lerp(Math.min(1.0F, dt * LEVEL_FOLLOW), level, view.state().getTank(MokaStation.DRINK).amount() / 100.0F);
        float progress = view.state().getControl(MokaStation.PROGRESS);
        lying(view, dt, shownHere && hold <= 0.0F, open, progress);
        pourIn(view, dt);
        book.frame(view, dt);
        heat(view, dt, shownHere, lidOpen, inUse, progress);
        cups.frame(view, dt, lipAt(1.0F, 1.0F), lipAt(hold, tip), POUR_WAY, view.node("drink").orElse(null));
        offerCup(view, inUse);
        float appear = RecipeBook.appear(view);
        badge(view, inUse && RecipeBook.isWorkedAt(view) && appear > RecipeBook.SPECK, progress);
        float swell = badgeSwell();
        for (String part : BADGE_PARTS) {
            view.node(part).ifPresent(node -> node.scaleTo(appear * swell, 0.0F));
        }
    }

    /** What the pot stands on: Farmer's Delight's {@code support} of its block, "none", "tray" or "handle". */
    private static String support(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (property.getName().equals("support")) {
                return state.getValue(property).toString().toLowerCase(java.util.Locale.ROOT);
            }
        }
        return "none";
    }

    /** The pot stands as the block faces, whichever way the scene turned to the player. */
    private void turnToBlock(StationView view) {
        BlockState state = view.level().getBlockState(view.pos());
        if (!state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return;
        }
        Direction block = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        float turn = view.facing().toYRot() - block.toYRot();
        if (turn != shownTurn) {
            shownTurn = turn;
            view.node("moka").ifPresent(node -> node.rotateTo(0.0F, turn, 0.0F, 0.0F));
        }
    }

    /** The lid swings up on its hinge at the back, and down again. */
    private void moveLid(StationView view, float dt, boolean open) {
        float before = lid;
        lid = Mth.clamp(lid + (open ? dt : -dt) / LID_MOVE, 0.0F, 1.0F);
        if (before > 0.0F && lid <= 0.0F) {
            view.playSound(SoundEvents.LANTERN_PLACE, "lid", 0.35F, 1.6F);
        }
        float angle = LID_OPEN * KitchenMotions.smooth(lid);
        view.node("lid").ifPresent(node -> node.rotateTo(angle, 0.0F, 0.0F, 0.0F));
    }

    /**
     * What lies in the upper chamber: the ground coffee and the rest on the floor, afloat once a liquid is in, sinking as the coffee
     * comes up; liquids are not shown whole, they are the liquid. Seen and taken only with the lid up.
     */
    private void lying(StationView view, float dt, boolean shownHere, boolean open, float progress) {
        boolean wet = view.state().getTank(MokaStation.DRINK).amount() > 0;
        float sunk = wet ? KitchenMotions.smooth(progress * 1.6F) : 1.0F;
        for (int i = 0; i < ITEM_NODES.length; i++) {
            int index = i;
            boolean poured = MokaStation.isPoured(view.level(), shown[i]);
            boolean there = shownHere && !shown[i].isEmpty() && !poured;
            float bob = wet && sunk < 1.0F ? Mth.sin(time * 1.1F + i * 1.7F) * 0.06F * (1.0F - sunk) : 0.0F;
            float y = Mth.lerp(sunk, surfaceY() - 0.4F, FLOOR + 0.15F) + bob;
            float spin = time * (wet ? 6.0F : 0.0F) * (1.0F - sunk) + i * 140.0F;
            Vector3f at = potPoint(LIE_AT[i][0], y, LIE_AT[i][1]).sub(8.0F, 0.0F, 8.0F);
            boolean waiting = arrive(view, i, dt, at);
            view.node(ITEM_NODES[i]).ifPresent(node -> {
                node.setVisible(there && !waiting);
                node.setEnabled(there && !waiting && open);
                node.moveTo(at.x, at.y, at.z, 0.0F);
                node.rotateTo(80.0F * sunk, spin, 0.0F, 0.0F);
            });
        }
    }

    private boolean arrive(StationView view, int index, float dt, Vector3f at) {
        if (Float.isNaN(arriveAge[index])) {
            return false;
        }
        arriveAge[index] += dt;
        if (arriveAge[index] < 0.0F) {
            return true;
        }
        float k = arriveAge[index] / ARRIVE_TIME;
        if (k >= 1.0F) {
            arriveAge[index] = Float.NaN;
            dropIn(view, index);
            return false;
        }
        Vector3f from = new Vector3f(arriveFrom[index]).sub(8.0F, 0.0F, 8.0F);
        float eased = KitchenMotions.smooth(k);
        at.set(Mth.lerp(eased, from.x, at.x), Mth.lerp(k, from.y, at.y) + ARRIVE_ARC * Mth.sin(k * Mth.PI), Mth.lerp(eased, from.z, at.z));
        return false;
    }

    /** Liquids that came in are poured one after the other from their containers, the level waiting for each. */
    private void pourIn(StationView view, float dt) {
        if (pour != null && !pour.frame(view, dt)) {
            pour = null;
        }
        if (pour != null || toPour.isEmpty()) {
            return;
        }
        ItemStack full = toPour.poll();
        NodeView hand = view.node("pour_hand").orElse(null);
        Vector3f opening = potPoint(0.0F, FULL, 0.0F);
        if (hand == null || !view.isFocused()) {
            view.spawnOnLiquid(DiegesisParticles.SPLASH, "drink", 3, 0xFF000000 | liquidColor, new Vector3f(0.0F, 2.0F, 0.0F));
            view.playSound(SoundEvents.BOTTLE_EMPTY, "drink", 0.5F, 1.1F);
            return;
        }
        Vector3f from = view.cursorOn(TOP + POUR_FROM_ABOVE).orElse(new Vector3f(opening.x, TOP + POUR_FROM_ABOVE, opening.z - 3.0F));
        pour = new KitchenMotions.Pour(hand, "moka_pour", full, from, opening, this::surfaceY, "drink", POUR_SIZE, -1.0F, 0.0F)
                .lipAtLeast(TOP + POUR_OVER_TOP);
        float before = pour.pouredBy() - pour.flowTime();
        float flow = pour.flowTime();
        view.node("drink").ifPresent(drink -> drink.holdLevel(before, flow));
    }

    /**
     * A pot over heat with something to make: it bubbles, steam comes from the spout (from the opening with the lid up), more as the
     * coffee comes up, and it is heard. Coffee waiting on the fire keeps steaming. Seen by whoever is near.
     */
    private void heat(StationView view, float dt, boolean shownHere, boolean lidOpen, boolean inUse, float progress) {
        boolean heated = view.state().getControl(MokaStation.HEATED) > 0.5F;
        boolean wet = view.state().getTank(MokaStation.DRINK).amount() > 0;
        boolean brewing = heated && making;
        float strength = !heated || !wet ? 0.0F : brewing ? 0.3F + 0.7F * progress : 0.4F;
        view.node("drink").ifPresent(node -> {
            node.setAgitation(heated && wet ? 0.02F + 0.08F * strength : 0.005F);
            node.setEdgeBoil(heated && wet ? 0.1F + 0.4F * strength : 0.0F);
        });
        boolean onFire = heated && wet && cups.hold() <= 0.0F;
        steam += dt * (onFire ? 0.3F + 2.0F * strength : 0.0F);
        if (steam >= 1.0F) {
            int puffs = (int) steam;
            steam -= puffs;
            if (lidOpen && shownHere) {
                view.spawnOnLiquid(DiegesisParticles.STEAM, "drink", puffs, STEAM_COLOR, STEAM_OUT);
            } else {
                Vector3f lip = lipAt(cups.hold(), cups.tip());
                view.spawnParticles(DiegesisParticles.STEAM, lip, new Vector3f(spoutFacing()).mul(2.0F).add(0.0F, 3.5F, 0.0F), 0.25F, puffs,
                        STEAM_COLOR);
            }
        }
        if (shownHere && onFire && brewing) {
            bubbles += dt * (1.5F + 6.0F * strength);
            if (bubbles >= 1.0F) {
                view.spawnInLiquid(DiegesisParticles.BUBBLE, "drink", (int) bubbles, 0xE0FFFFFF, new Vector3f(0.0F, 2.5F, 0.0F));
                bubbles -= (int) bubbles;
            }
        }
        view.loopSound("simmer", PotSounds.BODY, onFire ? 0.1F + 0.3F * strength : 0.0F, 1.5F);
    }

    /** With an empty hand at the spout, a bottle from the inventory hangs see-through under it while coffee waits: a click fills it. */
    private void offerCup(StationView view, boolean inUse) {
        offered = ItemStack.EMPTY;
        NodeView node = view.node("offer").orElse(null);
        LocalPlayer player = Minecraft.getInstance().player;
        boolean hovered = OFFER_AT.stream().anyMatch(id -> view.node(id).map(NodeView::isHovered).orElse(false));
        if (node == null || player == null || !inUse || !view.isFocused() || !hovered || !player.inventoryMenu.getCarried().isEmpty()
                || cups.busy()) {
            if (node != null) {
                node.setVisible(false);
            }
            return;
        }
        int slot = containerSlot(view, player.getInventory());
        node.setVisible(slot >= 0);
        if (slot < 0) {
            return;
        }
        offered = player.getInventory().getItem(slot);
        if (offeredItem != offered.getItem()) {
            offeredItem = offered.getItem();
            node.setVisual(Visual.ofItem(offeredItem).withAnchor(new Vector3f(8.0F, 0.0F, 8.0F)));
            node.setTint(OFFERED);
            node.scaleTo(KettleCups.HEIGHT / 16.0F / 0.35F, 0.0F);
        }
        Vector3f lip = lipAt(1.0F, 1.0F);
        node.moveTo(lip.x + POUR_WAY.x * 0.6F - 8.0F, lip.y - 1.6F - KettleCups.HEIGHT, lip.z + POUR_WAY.z * 0.6F - 8.0F, 0.0F);
    }

    /** The bottle the coffee would go into for an empty hand: the one in hand first, then any; -1 without one. */
    private static int containerSlot(StationView view, Inventory inventory) {
        if (canServe(view, inventory.getSelected())) {
            return inventory.selected;
        }
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            if (canServe(view, inventory.getItem(slot))) {
                return slot;
            }
        }
        return -1;
    }

    /** The coffee has come up: a gurgle and a puff of steam for whoever is near; at the station the badge swells with a chime too. */
    private void done(StationView view) {
        if (view.state().getControl(MokaStation.HEATED) < 0.5F) {
            return;
        }
        doneAt = time;
        view.playSound(SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, "spout", 0.4F, 1.4F);
        Vector3f lip = lipAt(cups.hold(), cups.tip());
        view.spawnParticles(DiegesisParticles.STEAM, lip, new Vector3f(spoutFacing()).mul(4.0F).add(0.0F, 4.0F, 0.0F), 0.4F, 10, 0xC0FFFFFF);
        if (view.isInUse()) {
            view.playSound(SoundEvents.NOTE_BLOCK_CHIME.value(), "badge", 0.35F, 1.26F);
            view.playSound(SoundEvents.NOTE_BLOCK_CHIME.value(), "badge", 0.3F, 1.5F);
        }
    }

    private float badgeSwell() {
        float since = time - doneAt;
        if (since >= 0.0F && since < DONE_TIME) {
            return 1.0F + DONE_SWELL * Mth.sin(Mth.PI * since / DONE_TIME);
        }
        return ready ? 1.0F + READY_BREATH * (0.5F - 0.5F * Mth.cos(time * 2.4F)) : 1.0F;
    }

    /** The badge while a coffee comes up or waits: what it is, whether it is heated, how far along and the time left, or how many bottles. */
    private void badge(StationView view, boolean cookHere, float progress) {
        boolean shown = cookHere && !dish.isEmpty();
        view.node("badge").ifPresent(plate -> plate.setVisible(shown));
        int left = view.state().data().getInt(MokaStation.LEFT);
        boolean heated = view.state().getControl(MokaStation.HEATED) > 0.5F;
        int seconds = making && progress > 0.0F && left > 0 ? Math.max(1, Mth.ceil(left / 20.0F)) : 0;
        int bar = making ? Math.round(progress * BAR_LENGTH) : ready ? BAR_LENGTH : 0;
        String text = seconds >= 60 ? seconds / 60 + ":" + String.format("%02d", seconds % 60) : seconds > 0 ? Integer.toString(seconds)
                : ready && servings > 0 ? "x" + Math.min(servings, 99) : "";
        String dial = bar + "/" + text;
        if (!dial.equals(drawnDial)) {
            drawnDial = dial;
            MeshShape.Builder track = MeshShape.builder();
            PotBehavior.pixels(track, BAR_LEFT, BAR_TOP, BAR_LENGTH, 1);
            view.node("dial_track").ifPresent(node -> node.setShape(track.build(), BADGE_TEXTURE, true));
            MeshShape.Builder lit = MeshShape.builder();
            if (bar > 0) {
                PotBehavior.pixels(lit, BAR_LEFT, BAR_TOP, bar, 1);
            }
            KettleBehavior.text(lit, text);
            view.node("dial").ifPresent(node -> node.setShape(bar > 0 || !text.isEmpty() ? lit.build() : null, BADGE_TEXTURE, true));
        }
        view.node("dial_track").ifPresent(node -> node.setVisible(shown));
        view.node("dial").ifPresent(node -> node.setVisible(shown));
        // The flame: lit over a fire; grey and blinking while a coffee waits for heat; none for one that only waits to be poured.
        view.node("flame").ifPresent(node -> node.setVisible(shown && making && !heated && Mth.sin(time * 6.0F) > 0.0F));
        view.node("flame_lit").ifPresent(node -> node.setVisible(shown && making && heated));
        view.node("preview").ifPresent(node -> {
            node.setVisible(shown);
            if (!shown) {
                return;
            }
            if (shownDish != dish.getItem()) {
                shownDish = dish.getItem();
                node.setVisual(Visual.ofItem(shownDish).withAnchor(ICON_MIDDLE));
            }
            node.setTooltip(seconds > 0 ? Component.translatable("handson_delight.pot.cooking", dish.getHoverName(), seconds) : dish.getHoverName());
        });
    }
}
