package com.pockyl.handson_delight.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import com.pockyl.diegesis.api.client.DiegesisParticles;
import com.pockyl.diegesis.api.client.MeshShape;
import com.pockyl.diegesis.api.client.NodeView;
import com.pockyl.diegesis.api.client.StationBehavior;
import com.pockyl.diegesis.api.client.StationView;
import com.pockyl.diegesis.api.event.SceneEvent;
import com.pockyl.diegesis.api.scene.Visual;
import com.pockyl.handson_delight.FarmersDelightContent;
import com.pockyl.handson_delight.KitchenTags;
import com.pockyl.handson_delight.station.BakingMatLogic;
import com.pockyl.handson_delight.station.BakingMatStation;
import com.pockyl.handson_delight.station.KitchenMat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Ube's Delight's baking mat worked by hand. Food comes from the cook to the mat's nine places: laid down, poured into a puddle,
 * cracked, shaken into a heap. Once it is all of a recipe the rolling pin, the one on the cursor or see-through the first in the
 * inventory, hangs over it: held down and pushed to and fro it rolls the food together, then each stage of the dough into the next; a
 * short click goes over it once by itself, with shift to the end. What comes off the mat flies to the cook.
 */
public final class BakingMatBehavior implements StationBehavior {
    private static final String PIN = "pin";
    private static final String SURFACE = "surface";
    private static final int FLIERS = 6;
    /** The mat's top, and its middle, scene pixels. */
    private static final float TOP = 1.0F;
    private static final float MIDDLE = 8.0F;
    /** Food on its place, and the dough: how wide and how thick, as wide as the mat's own renderer draws them. */
    private static final float FOOD = 4.0F;
    private static final float FOOD_THICK = 0.8F;
    private static final float DOUGH = 9.6F;
    private static final float DOUGH_THICK = 1.4F;
    private static final float DOUGH_THIN = 0.7F;
    private static final float DOUGH_SPREAD = 0.14F;
    private static final float ITEM_DRAWN = 8.0F;
    /** A click takes the food whose place is this near. */
    private static final float NEAR = 2.4F;

    /** What the pin travels over the food for a roll: the first one works the food together, the others the dough. */
    private static final float FIRST_ROLL = 24.0F;
    private static final float NEXT_ROLL = 14.0F;
    private static final float PIN_LONG = 14.0F;
    private static final float PIN_RADIUS = 1.5F;
    /** Aside, at the mat's far edge behind the food, lying on it. */
    private static final float PIN_ASIDE = 15.5F;
    private static final float PIN_FRONT = 2.0F;
    private static final float PIN_BACK = 14.0F;
    private static final float PIN_HOVER = 2.0F;
    private static final float PIN_FOLLOW = 18.0F;
    /** Only what it rolls over the food counts: this far from the middle. */
    private static final float WORKED = 6.0F;
    private static final float ROLL_STEP = 4.0F;
    /** A press shorter than this that hardly moved is a click: the pin goes over the food by itself, this long. */
    private static final float CLICK = 0.25F;
    private static final float CLICK_MOVED = 3.0F;
    private static final float BY_ITSELF = 0.5F;
    private static final float SWEEP = 5.0F;

    private static final float FLY_TIME = 0.3F;
    private static final float STAGGER = 0.12F;
    private static final float POP = 0.14F;
    private static final float AWAY = 0.35F;
    private static final float RISE = 0.18F;
    private static final float HAND_SIZE = 5.0F;
    private static final int PREVIEW = 0x66FFFFFF;
    private static final int OFFERED = 0x8CFFFFFF;
    private static final Direction[] MODEL_SIDES = {null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST,
            Direction.EAST};
    private static final int FLOUR = 0xFFEDE3CC;
    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("block/white_concrete");
    /** The mat's places, from its middle, in its own renderer's order. */
    private static final float[][] PLACES = {{0, 0}, {4, 0}, {-4, 0}, {0, 4}, {0, -4}, {4, 4}, {-4, 4}, {4, -4}, {-4, -4}};

    private final RecipeBook book = new RecipeBook(new BakingMatBook(this));
    private final UsableCache usable = new UsableCache();
    private final List<Step> steps = new ArrayList<>();
    private final List<KitchenMotions.Motion> hands = new ArrayList<>();

    /** The raw food as the scene shows it, or the dough; how each place's food is drawn: scale at rest and height of its origin. */
    private List<ItemStack> shown = new ArrayList<>();
    private ItemStack dough = ItemStack.EMPTY;
    private final float[] scale = new float[KitchenMat.PLACES];
    private final float[] lift = new float[KitchenMat.PLACES];
    private int piles = 1;
    private int raised = -1;
    private Object previewFor;
    private float clock;
    private float busyUntil;
    private int flier;

    /** What can be rolled now, the pin for it, whether that pin is only offered from the inventory. */
    private KitchenMat.Rolling now;
    private ItemStack pin = ItemStack.EMPTY;
    private boolean offered;
    private ItemStack drawnPin = ItemStack.EMPTY;
    /** Drawn as a flat picture: it lies there and is not turned about its length. */
    private boolean pinIsFlat;
    /** The pin pressed down by the cook, since when, how far it went, and whether it is the one on the cursor. */
    private boolean held;
    private boolean fromCursor;
    private float since;
    private float travelled;
    /** The pin going over the food by itself: how far through, -1 when it does not; whether it asks for every roll left. */
    private float byItself = -1.0F;
    private boolean toTheEnd;
    private float startZ;
    /** How far this roll is, 0 to 1; asked of the server and waiting. */
    private float progress;
    private float drawnProgress;
    private boolean awaiting;
    private float askedAt;
    private float pinZ = PIN_ASIDE;
    private float pinY = TOP + PIN_RADIUS;
    private float pinTurn;
    private float sinceStep;
    private boolean gesturing;
    /** Food put on from the cursor: how much lay there, to put the rest away when nothing more of it goes on. */
    private int putAt = -1;
    private float putSince;

    private record Step(float at, Runnable run) {
    }

    public BakingMatBehavior(StationView view) {
    }

    static KitchenMat mat(StationView view) {
        return KitchenMat.of(view.level().getBlockEntity(view.pos()));
    }

    /** The raw food on the mat, as the scene shows it. */
    List<ItemStack> shown() {
        return shown;
    }

    @Override
    public void onSceneReady(StationView view) {
        steps.clear();
        hands.forEach(KitchenMotions.Motion::stop);
        hands.clear();
        busyUntil = 0.0F;
        previewFor = null;
        letGo(view);
        view.node("book_open").ifPresent(node -> node.setPainter(book));
        showMat(view, false);
    }

    @Override
    public void onOpen(StationView view) {
        book.opened(view);
        KitchenMat mat = mat(view);
        if (mat == null) {
            return;
        }
        usable.clear();
        view.setInventoryFilter(stack -> usable.test(stack, it -> KitchenMat.isFood(mat, it) || KitchenMat.isPin(mat, it)));
        // Food the cook came with is meant for the mat: it goes on. A pin stays in its slot, offered over the food.
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && view.openedByUse() && player.inventoryMenu.getCarried().isEmpty()
                && KitchenMat.takes(mat, player.getMainHandItem())) {
            CompoundTag how = new CompoundTag();
            how.putInt(BakingMatStation.FROM, player.getInventory().selected);
            view.sendAction(BakingMatStation.ACTION_PUT, how);
        }
    }

    @Override
    public void onClose(StationView view) {
        book.shut(view);
        letGo(view);
        now = null;
        view.node(PIN).ifPresent(node -> node.setVisible(false));
        if (progress > 0.0F) {
            // A roll left half way is not done: the food lies as it did.
            progress = 0.0F;
            settle(view);
        }
    }

    private void letGo(StationView view) {
        held = false;
        fromCursor = false;
        byItself = -1.0F;
        toTheEnd = false;
        awaiting = false;
        gesture(view, false);
    }

    @Override
    public void tick(StationView view) {
        KitchenMat mat = mat(view);
        if (mat == null) {
            return;
        }
        boolean still = clock >= busyUntil && steps.isEmpty() && !awaiting;
        if (still && changed(mat)) {
            // Changed by somebody's own click, a hopper or a dispenser: drawn as it lies.
            progress = 0.0F;
            showMat(view, true);
        }
        int sets = Math.max(1, view.state().data().getInt(BakingMatStation.BATCH));
        if (still && sets != piles) {
            piles = sets;
            settle(view);
        }
        LocalPlayer player = Minecraft.getInstance().player;
        ItemStack carried = player == null ? ItemStack.EMPTY : player.inventoryMenu.getCarried();
        if (!view.isFocused() || player == null) {
            now = null;
        } else if (still) {
            now = KitchenMat.rolling(mat, book.pickedKey() instanceof ResourceLocation id ? id : null);
        }
        if (now == null) {
            byItself = -1.0F;
            toTheEnd = false;
            pin = ItemStack.EMPTY;
            offered = false;
        } else if (now.baking().pin().test(carried)) {
            pin = carried;
            offered = false;
        } else {
            int slot = carried.isEmpty() ? BakingMatLogic.pinSlot(player.getInventory(), now.baking()) : -1;
            pin = slot >= 0 ? player.getInventory().getItem(slot) : ItemStack.EMPTY;
            offered = slot >= 0;
        }
        putRestAway(view, mat, carried);
        preview(view, mat, carried);
        raise(view, still && carried.isEmpty() && pin.isEmpty() && dough.isEmpty() && over(view, SURFACE) ? placeUnderCursor(view) : -1);
        for (int i = 0; i < FLIERS; i++) {
            view.node("fly_" + i).filter(node -> node.isVisible() && !node.isMoving() && still).ifPresent(node -> node.setVisible(false));
        }
    }

    private boolean changed(KitchenMat mat) {
        KitchenMat.Rolling lying = KitchenMat.dough(mat);
        List<ItemStack> food = mat.handson$food();
        if (lying != null) {
            return !shown.isEmpty() || !ItemStack.isSameItemSameComponents(dough, food.get(0));
        }
        if (!dough.isEmpty() || food.size() != shown.size()) {
            return true;
        }
        for (int i = 0; i < food.size(); i++) {
            if (!ItemStack.matches(food.get(i), shown.get(i))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void frame(StationView view, float dt) {
        clock += dt;
        if (!steps.isEmpty()) {
            List<Step> due = steps.stream().filter(step -> step.at() <= clock).toList();
            steps.removeAll(due);
            due.forEach(step -> step.run().run());
        }
        hands.removeIf(hand -> !hand.frame(view, dt));
        pin(view, dt);
        if (progress != drawnProgress && (progress == 0.0F || progress >= 1.0F || Math.abs(progress - drawnProgress) > 0.04F)) {
            // In steps: the dough's shape is built anew for each.
            settle(view);
        }
        book.frame(view, dt);
    }

    private void after(float seconds, Runnable run) {
        steps.add(new Step(clock + seconds, run));
    }

    // ---- What lies on the mat ------------------------------------------------------------------------------------------------

    /** Draws what lies on the mat now; with {@code pop} what is new comes up out of it. */
    private void showMat(StationView view, boolean pop) {
        KitchenMat mat = mat(view);
        List<ItemStack> food = mat == null ? new ArrayList<>() : mat.handson$food();
        boolean isDough = mat != null && KitchenMat.dough(mat) != null;
        dough = isDough ? food.get(0) : ItemStack.EMPTY;
        int before = shown.size();
        shown = isDough ? new ArrayList<>() : food;
        for (int i = 0; i < shown.size(); i++) {
            dress(view, i, shown.get(i));
        }
        settle(view);
        if (pop) {
            for (int i = before; i < shown.size(); i++) {
                popUp(view, i);
            }
        }
    }

    /** Every piece in its place, drawn in towards the middle as far as this roll is; the dough as wide and thin as it is rolled. */
    private void settle(StationView view) {
        drawnProgress = progress;
        float in = 1.0F - 0.75F * KitchenMotions.smooth(progress);
        for (int i = 0; i < KitchenMat.PLACES; i++) {
            int index = i;
            boolean there = i < shown.size();
            boolean piled = there && piles > 1 && !isLoose(shown.get(i));
            view.node("food_" + i).ifPresent(node -> {
                node.setVisible(there);
                if (there) {
                    Vector3f at = at(view, index).mul(in);
                    node.moveTo(at.x, lift[index], at.z, 0.0F);
                    node.scaleTo(scale[index] * (0.6F + 0.4F * in), 0.0F);
                }
            });
            view.node("pile_" + i).ifPresent(node -> {
                node.setVisible(piled);
                if (piled) {
                    Vector3f at = at(view, index).mul(in);
                    draw(node, shown.get(index), FOOD);
                    node.moveTo(at.x + 0.3F, lift[index] + FOOD_THICK * (lift[index] > 0.0F ? 5.0F : 1.0F), at.z - 0.3F, 0.0F);
                    node.rotateTo(0.0F, 25.0F, 0.0F, 0.0F);
                    node.scaleTo(scale[index] * (0.6F + 0.4F * in), 0.0F);
                }
            });
        }
        view.node("dough").ifPresent(node -> {
            node.setVisible(!dough.isEmpty());
            if (dough.isEmpty()) {
                return;
            }
            Optional<ItemVoxels.Icon> icon = ItemVoxels.icon(dough);
            float size = DOUGH * (1.0F + DOUGH_SPREAD * progress);
            if (icon.isPresent()) {
                node.setVisual(null);
                node.setShape(ItemVoxels.slab(icon.get(), size, doughThick(), null), icon.get().sprite());
                node.scaleTo(1.0F, 0.0F);
                node.moveTo(0.0F, 0.0F, 0.0F, 0.0F);
            } else {
                float drawn = draw(node, dough, size);
                node.scaleTo(drawn, 0.0F);
                node.moveTo(0.0F, size / 2.0F, 0.0F, 0.0F);
            }
        });
    }

    private float doughThick() {
        return Mth.lerp(progress, DOUGH_THICK, DOUGH_THIN);
    }

    private void popUp(StationView view, int place) {
        view.node("food_" + place).ifPresent(node -> {
            node.scaleTo(scale[place] * 0.7F, 0.0F);
            node.scaleTo(scale[place], POP);
        });
    }

    private void dress(StationView view, int place, ItemStack stack) {
        view.node("food_" + place).ifPresent(node -> scale[place] = draw(node, stack, FOOD));
        lift[place] = standing(stack) ? FOOD / 2.0F : 0.0F;
    }

    /** A thing drawn as a block stands on the mat, its origin in its middle. */
    private static boolean standing(ItemStack stack) {
        return !isLoose(stack) && ItemVoxels.icon(stack).isEmpty();
    }

    /** What does not lie there as a thing: a puddle, a raw egg, a heap of sugar. */
    private static boolean isLoose(ItemStack stack) {
        return KitchenLooks.isPoured(stack) || KitchenLooks.isCracked(stack) || KitchenTags.is(stack, KitchenTags.DISSOLVES);
    }

    /** Draws {@code stack} lying flat on {@code node}, {@code size} pixels across, as it lies out of its container; the scale it needs. */
    private static float draw(NodeView node, ItemStack stack, float size) {
        node.rotateTo(0.0F, 0.0F, 0.0F, 0.0F);
        node.setTint(0xFFFFFFFF);
        if (KitchenLooks.isPoured(stack)) {
            node.setVisual(null);
            node.setShape(round(size, 0.25F, 0), WHITE);
            node.setTint(KitchenLooks.liquidColor(stack));
            return 1.0F;
        }
        if (!KitchenLooks.isCracked(stack) && KitchenTags.is(stack, KitchenTags.DISSOLVES)) {
            node.setVisual(null);
            node.setShape(round(size * 0.8F, 0.35F, 2), WHITE);
            node.setTint(grains(stack));
            return 1.0F;
        }
        Optional<ItemVoxels.Icon> icon = ItemVoxels.icon(KitchenLooks.opened(stack));
        if (icon.isPresent()) {
            node.setVisual(null);
            node.setShape(ItemVoxels.slab(icon.get(), size, KitchenLooks.isCracked(stack) ? 0.4F : FOOD_THICK, null), icon.get().sprite());
            if (KitchenLooks.isCracked(stack)) {
                node.setTint(KitchenLooks.RAW_EGG);
            }
            return 1.0F;
        }
        node.setShape(null, null);
        node.setVisual(Visual.ofItem(stack.getItem()).withAnchor(new Vector3f(8.0F, 8.0F, 8.0F)));
        return size / ITEM_DRAWN;
    }

    /** The colour of a heap of {@code stack}: the lighter half of its icon, whose darker pixels are only shading. */
    private static int grains(ItemStack stack) {
        ItemVoxels.Icon icon = ItemVoxels.icon(stack).orElse(null);
        if (icon == null) {
            return 0xFF000000 | FoodColors.main(stack);
        }
        List<Integer> colors = new ArrayList<>();
        for (int i = 0; i < icon.colors().length; i++) {
            if (icon.solid()[i]) {
                colors.add(icon.colors()[i]);
            }
        }
        colors.sort(Comparator.comparingInt(color -> -((color >> 16 & 0xFF) + (color >> 8 & 0xFF) + (color & 0xFF))));
        int half = Math.max(1, colors.size() / 2);
        int[] sum = new int[3];
        for (int color : colors.subList(0, Math.min(half, colors.size()))) {
            for (int k = 0; k < 3; k++) {
                sum[k] += color >> (16 - 8 * k) & 0xFF;
            }
        }
        return 0xFF000000 | sum[0] / half << 16 | sum[1] / half << 8 | sum[2] / half;
    }

    /** A round patch in steps of pixels, {@code size} across and {@code thick} high, {@code heaped} smaller ones on top of it. */
    private static MeshShape round(float size, float thick, int heaped) {
        MeshShape.Builder shape = MeshShape.builder();
        int across = 8;
        float pixel = size / across;
        for (int layer = 0; layer <= heaped; layer++) {
            float radius = across / 2.0F - layer * 1.2F;
            float bottom = layer * thick;
            for (int row = 0; row < across; row++) {
                float middle = row + 0.5F - across / 2.0F;
                int half = Math.round((float) Math.sqrt(Math.max(0.0F, radius * radius - middle * middle)));
                if (half > 0) {
                    slice(shape, half * pixel, bottom, bottom + thick, (middle - 0.5F) * pixel, (middle + 0.5F) * pixel);
                }
            }
        }
        return shape.build();
    }

    /** A strip of a patch from {@code -x} to {@code x}: its top and four sides. */
    private static void slice(MeshShape.Builder shape, float x, float bottom, float top, float near, float far) {
        shape.corner(-x, top, near, 0.6F, 0.6F, 0, 1, 0).corner(-x, top, far, 0.6F, 0.4F, 0, 1, 0)
                .corner(x, top, far, 0.4F, 0.4F, 0, 1, 0).corner(x, top, near, 0.4F, 0.6F, 0, 1, 0);
        shape.corner(x, bottom, near, 0.4F, 0.4F, 1, 0, 0).corner(x, top, near, 0.4F, 0.6F, 1, 0, 0)
                .corner(x, top, far, 0.6F, 0.6F, 1, 0, 0).corner(x, bottom, far, 0.6F, 0.4F, 1, 0, 0);
        shape.corner(-x, bottom, far, 0.4F, 0.4F, -1, 0, 0).corner(-x, top, far, 0.4F, 0.6F, -1, 0, 0)
                .corner(-x, top, near, 0.6F, 0.6F, -1, 0, 0).corner(-x, bottom, near, 0.6F, 0.4F, -1, 0, 0);
        shape.corner(-x, bottom, near, 0.4F, 0.4F, 0, 0, -1).corner(-x, top, near, 0.4F, 0.6F, 0, 0, -1)
                .corner(x, top, near, 0.6F, 0.6F, 0, 0, -1).corner(x, bottom, near, 0.6F, 0.4F, 0, 0, -1);
        shape.corner(x, bottom, far, 0.4F, 0.4F, 0, 0, 1).corner(x, top, far, 0.4F, 0.6F, 0, 0, 1)
                .corner(-x, top, far, 0.6F, 0.6F, 0, 0, 1).corner(-x, bottom, far, 0.6F, 0.4F, 0, 0, 1);
    }

    /**
     * Where place {@code index} is, from the mat's middle: the mat's own places, which turn with its facing, seen from the side the
     * cook stands at.
     */
    private static Vector3f at(StationView view, int index) {
        BlockState state = view.level().getBlockState(view.pos());
        Direction facing = state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.getValue(BlockStateProperties.HORIZONTAL_FACING)
                : view.facing();
        float turn = -facing.getOpposite().toYRot() + yaw(view.facing());
        Vector3f at = new Vector3f(PLACES[index][0], 0.0F, PLACES[index][1]).rotateY(turn * Mth.DEG_TO_RAD);
        return new Vector3f(Math.round(at.x), 0.0F, Math.round(at.z));
    }

    /** A facing as the scene is turned to it, degrees: north 0, east 90, south 180, west 270. */
    private static float yaw(Direction facing) {
        return Math.floorMod((int) facing.toYRot() + 180, 360);
    }

    private static boolean over(StationView view, String node) {
        return view.node(node).map(NodeView::isHovered).orElse(false);
    }

    /** The food under the cursor, -1 for none. */
    private int placeUnderCursor(StationView view) {
        Optional<Vector3f> cursor = view.cursorOn(TOP + FOOD_THICK);
        int best = -1;
        float nearest = NEAR * NEAR;
        for (int i = 0; cursor.isPresent() && i < shown.size(); i++) {
            Vector3f at = at(view, i);
            float dx = cursor.get().x - MIDDLE - at.x;
            float dz = cursor.get().z - MIDDLE - at.z;
            if (dx * dx + dz * dz < nearest) {
                nearest = dx * dx + dz * dz;
                best = i;
            }
        }
        return best;
    }

    /** The food a click would take rises a little. */
    private void raise(StationView view, int place) {
        if (place == raised) {
            return;
        }
        int before = raised;
        raised = place;
        for (int i : new int[] {before, place}) {
            if (i >= 0 && i < shown.size()) {
                Vector3f at = at(view, i);
                view.node("food_" + i).ifPresent(node -> node.moveTo(at.x, lift[i] + (i == place ? 0.5F : 0.0F), at.z, 0.1F));
            }
        }
    }

    /** Held over the mat, the food on the cursor stands see-through where it would go. */
    private void preview(StationView view, KitchenMat mat, ItemStack carried) {
        boolean shows = view.isFocused() && clock >= busyUntil && !carried.isEmpty() && (over(view, "mouth") || over(view, SURFACE))
                && KitchenMat.takes(mat, carried);
        Object key = shows ? List.of(carried.getItem(), shown.size()) : null;
        if (java.util.Objects.equals(key, previewFor)) {
            return;
        }
        previewFor = key;
        view.node("preview").ifPresent(node -> {
            node.setVisible(shows);
            if (shows) {
                Vector3f at = at(view, shown.size());
                node.scaleTo(draw(node, carried, FOOD), 0.0F);
                node.setTint(node.visual().isPresent() || !isLoose(carried) ? PREVIEW
                        : PREVIEW & 0xFF000000 | KitchenLooks.liquidColor(carried) & 0xFFFFFF);
                node.moveTo(at.x, standing(carried) ? FOOD / 2.0F : 0.02F, at.z, 0.0F);
            }
        });
    }

    /** After food from the cursor went on, the rest of the stack goes back into the inventory when none of it goes on any more. */
    private void putRestAway(StationView view, KitchenMat mat, ItemStack carried) {
        if (putAt < 0) {
            return;
        }
        if (mat.handson$food().size() != putAt || clock - putSince > 2.0F) {
            boolean went = mat.handson$food().size() != putAt;
            putAt = -1;
            if (went && !carried.isEmpty() && !KitchenMat.takes(mat, carried)) {
                view.putAwayCarried();
            }
        }
    }

    // ---- The pin -------------------------------------------------------------------------------------------------------------

    private void pin(StationView view, float dt) {
        if (fromCursor && held && !mouseDown()) {
            release(view);
        }
        if (awaiting && clock - askedAt > 1.0F) {
            // No answer: somebody else rolled it meanwhile.
            awaiting = false;
            toTheEnd = false;
            progress = 0.0F;
        }
        Optional<Vector3f> cursor = view.isFocused() ? view.cursorOn(TOP + PIN_RADIUS) : Optional.empty();
        boolean over = cursor.filter(at -> at.x > 0.0F && at.x < 16.0F && at.z > 0.0F && at.z < 16.0F).isPresent();
        boolean working = held || byItself >= 0.0F || awaiting;
        boolean drawn = view.isFocused() && !pin.isEmpty() && (offered || over || working);
        view.setCarriedHidden(drawn && !offered);
        NodeView node = view.node(PIN).orElse(null);
        if (node == null) {
            return;
        }
        node.setVisible(drawn);
        gesture(view, drawn && (byItself >= 0.0F || held && fromCursor));
        if (!drawn) {
            return;
        }
        showPin(view);
        float before = pinZ;
        float follow = 1.0F - (float) Math.exp(-dt * PIN_FOLLOW);
        boolean ready = now != null && clock >= busyUntil && !awaiting;
        if (byItself >= 0.0F) {
            if (ready) {
                byItself += dt / BY_ITSELF;
            }
            float t = Math.min(1.0F, byItself);
            // To the back, over to the front and to the middle again, from where it was.
            pinZ = Mth.lerp(KitchenMotions.smooth(t / 0.25F), startZ, MIDDLE + SWEEP * Mth.sin(t * Mth.TWO_PI));
            if (ready) {
                progress = Math.max(progress, t);
            }
        } else {
            float want = over || held ? Mth.clamp(cursor.map(at -> at.z).orElse(pinZ), PIN_FRONT, PIN_BACK) : PIN_ASIDE;
            pinZ += (want - pinZ) * follow;
        }
        float top = TOP + (dough.isEmpty() ? FOOD_THICK * (1.0F + 0.5F * progress) : doughThick());
        boolean down = held || byItself >= 0.0F;
        // Lifted over the food it is about to roll, lying aside.
        float bottom = down ? top : over ? top + PIN_HOVER : TOP;
        pinY += (bottom + PIN_RADIUS - pinY) * follow;
        float moved = pinZ - before;
        if (down) {
            pinTurn = (pinTurn + moved / PIN_RADIUS * Mth.RAD_TO_DEG) % 360.0F;
        }
        node.moveTo(0.0F, pinY, pinZ - MIDDLE, 0.0F);
        view.node("pin_turn").ifPresent(turn -> turn.rotateTo(pinIsFlat ? 0.0F : pinTurn, 0.0F, 0.0F, 0.0F));
        if (!down || !ready) {
            return;
        }
        if (held) {
            travelled += Math.abs(moved);
            if (Math.abs(pinZ - MIDDLE) < WORKED) {
                progress = Math.min(1.0F, progress + Math.abs(moved) / (now.stage() < 0 ? FIRST_ROLL : NEXT_ROLL));
            }
        }
        sinceStep += Math.abs(moved);
        if (sinceStep >= ROLL_STEP) {
            sinceStep = 0.0F;
            view.playSound(SoundEvents.WOOD_STEP, PIN, 0.22F, 1.2F + 0.2F * view.level().getRandom().nextFloat());
            view.spawnParticles(DiegesisParticles.DUST, new Vector3f(MIDDLE, top, pinZ), new Vector3f(0.0F, 1.2F, 0.0F), 3.0F, 2, FLOUR);
        }
        if (progress >= 1.0F) {
            ask(view);
        }
    }

    /** The pin has gone over it all: the mat rolls it. */
    private void ask(StationView view) {
        CompoundTag how = new CompoundTag();
        how.putInt(BakingMatStation.STAGE, now.stage());
        how.putBoolean(BakingMatStation.ALL, toTheEnd);
        view.sendAction(BakingMatStation.ACTION_ROLL, how);
        awaiting = true;
        askedAt = clock;
        byItself = -1.0F;
        toTheEnd = false;
    }

    private void press(StationView view, boolean cursor) {
        if (now == null || byItself >= 0.0F) {
            return;
        }
        held = true;
        fromCursor = cursor;
        since = clock;
        travelled = 0.0F;
        if (view.isShiftDown()) {
            held = false;
            goOver(true);
        }
    }

    private void release(StationView view) {
        if (!held) {
            return;
        }
        held = false;
        if (clock - since < CLICK && travelled < CLICK_MOVED) {
            goOver(false);
        }
    }

    /** The pin goes over the food by itself. */
    private void goOver(boolean all) {
        if (now != null && !awaiting) {
            byItself = 0.0F;
            startZ = pinZ;
            toTheEnd = all;
        }
    }

    /** Whether the left button is down: a stack on the cursor makes no stroke, only the click that pressed it. */
    private static boolean mouseDown() {
        return GLFW.glfwGetMouseButton(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
    }

    /** For the players around: the cook's model rolls while no stroke of the library's says so. */
    private void gesture(StationView view, boolean on) {
        if (on == gesturing) {
            return;
        }
        gesturing = on;
        if (on) {
            view.playGesture("roll");
        } else {
            view.stopGesture();
        }
    }

    /** The pin itself, lying across the mat whatever way its model stands. */
    private void showPin(StationView view) {
        view.node("pin_wood").ifPresent(node -> {
            if (!ItemStack.isSameItem(pin, drawnPin) || node.visual().isEmpty()) {
                drawnPin = pin.copyWithCount(1);
                layPin(node, Minecraft.getInstance().getItemRenderer().getModel(pin, view.level(), null, 0));
            }
            node.setTint(offered && !held && byItself < 0.0F && !awaiting ? OFFERED : 0xFFFFFFFF);
        });
    }

    /**
     * Lays the pin with its length along the mat's width, {@link #PIN_LONG} pixels of it, about its own middle. Which way it is long is
     * read off the model: Ube's Delight's stand upright in theirs. One drawn flat has its handles in two corners of its picture.
     * The model is drawn as it is made, not as in an item frame, where these stand askew and half as big again.
     */
    private void layPin(NodeView node, BakedModel model) {
        Vector3f from = new Vector3f(Float.MAX_VALUE);
        Vector3f to = new Vector3f(-Float.MAX_VALUE);
        RandomSource random = RandomSource.create(42L);
        for (Direction side : MODEL_SIDES) {
            for (BakedQuad quad : model.getQuads(null, side, random)) {
                int[] data = quad.getVertices();
                int stride = data.length / 4;
                for (int corner = 0; corner < 4; corner++) {
                    Vector3f at = new Vector3f(Float.intBitsToFloat(data[corner * stride]), Float.intBitsToFloat(data[corner * stride + 1]),
                            Float.intBitsToFloat(data[corner * stride + 2])).mul(16.0F);
                    from.min(at);
                    to.max(at);
                }
            }
        }
        if (from.x > to.x) {
            // Drawn by code of its own: taken for a flat picture.
            from.set(0.0F, 0.0F, 7.5F);
            to.set(16.0F, 16.0F, 8.5F);
        }
        Vector3f size = new Vector3f(to).sub(from);
        float length = Math.max(size.x, Math.max(size.y, size.z));
        pinIsFlat = size.x > length * 0.8F && size.y > length * 0.8F;
        if (pinIsFlat) {
            length *= Mth.SQRT_OF_TWO;
            node.rotateTo(90.0F, 0.0F, -45.0F, 0.0F);
        } else if (size.y == length) {
            node.rotateTo(0.0F, 0.0F, 90.0F, 0.0F);
        } else {
            node.rotateTo(0.0F, size.z == length ? 90.0F : 0.0F, 0.0F, 0.0F);
        }
        node.setVisual(Visual.ofItem(pin.getItem()).withItemDisplay(ItemDisplayContext.NONE).withAnchor(from.add(to).mul(0.5F)));
        node.scaleTo(PIN_LONG / length, 0.0F);
    }

    // ---- Clicks --------------------------------------------------------------------------------------------------------------

    @Override
    public void onEvent(StationView view, SceneEvent event) {
        if (event instanceof SceneEvent.Stroke stroke && PIN.equals(stroke.node())) {
            if (stroke.button() == 1) {
                if (stroke.phase() == SceneEvent.Stroke.Phase.START) {
                    takeBack(view);
                }
            } else if (stroke.phase() == SceneEvent.Stroke.Phase.START) {
                press(view, false);
            } else if (stroke.phase() == SceneEvent.Stroke.Phase.END) {
                release(view);
            }
        } else if (event instanceof SceneEvent.Click click) {
            if ("book_open".equals(click.node())) {
                book.click(view, click.button());
            } else if (SURFACE.equals(click.node()) || "mouth".equals(click.node())) {
                takeBack(view);
            }
        }
    }

    /** The food under the cursor goes back to the cook. */
    private void takeBack(StationView view) {
        int place = placeUnderCursor(view);
        if (place < 0 || !dough.isEmpty() || clock < busyUntil || awaiting) {
            return;
        }
        progress = 0.0F;
        CompoundTag which = new CompoundTag();
        which.putInt(BakingMatStation.PLACE, place);
        view.sendAction(BakingMatStation.ACTION_BACK, which);
    }

    /** A pin over what it rolls is pressed down on it; food goes on, with shift as much as makes a recipe. */
    @Override
    public boolean onItemClick(StationView view, String node, ItemStack stack, int button, boolean shift) {
        if ("book_open".equals(node)) {
            book.click(view, button);
            return true;
        }
        KitchenMat mat = mat(view);
        if (mat == null) {
            return false;
        }
        if (KitchenMat.isPin(mat, stack)) {
            if (button == 1) {
                view.putAwayCarried();
            } else if (now != null && !pin.isEmpty()) {
                press(view, true);
            } else {
                view.playSound(SoundEvents.WOOD_HIT, SURFACE, 0.25F, 1.4F);
            }
            return true;
        }
        CompoundTag how = new CompoundTag();
        how.putBoolean(BakingMatStation.ALL, shift);
        view.sendAction(BakingMatStation.ACTION_PUT, how);
        putAt = mat.handson$food().size();
        putSince = clock;
        return true;
    }

    /** Shift + click in the inventory: a pin rolls what lies there to the end, food goes on, as much as makes a recipe. */
    @Override
    public boolean onInventoryShiftClick(StationView view, int slot, ItemStack stack) {
        KitchenMat mat = mat(view);
        if (stack.isEmpty() || mat == null) {
            return false;
        }
        if (KitchenMat.isPin(mat, stack)) {
            goOver(true);
            return true;
        }
        if (!KitchenMat.isFood(mat, stack)) {
            return false;
        }
        CompoundTag how = new CompoundTag();
        how.putInt(BakingMatStation.FROM, slot);
        how.putBoolean(BakingMatStation.ALL, true);
        view.sendAction(BakingMatStation.ACTION_PUT, how);
        return true;
    }

    /** Keys go to the book first: its search while it is typed, its page keys. */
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

    // ---- What happened -------------------------------------------------------------------------------------------------------

    @Override
    public void onEffect(StationView view, ResourceLocation effect, String node, CompoundTag data) {
        if (BakingMatStation.EFFECT_LAID.equals(effect)) {
            laid(view, data);
        } else if (BakingMatStation.EFFECT_BACK.equals(effect)) {
            back(view, data);
        } else if (BakingMatStation.EFFECT_ROLLED.equals(effect)) {
            rolled(view, data);
        } else if (BakingMatStation.EFFECT_REFUSED.equals(effect)) {
            putAt = -1;
            refused(view, ItemStack.parseOptional(view.level().registryAccess(), data.getCompound(BakingMatStation.STACK)));
        }
    }

    /** Food goes on, one after the other; what lay there and does not belong to it goes back first. */
    private void laid(StationView view, CompoundTag data) {
        finish(view);
        now = null;
        List<ItemStack> off = stacks(view, data.getList(BakingMatStation.OFF, Tag.TAG_COMPOUND));
        List<ItemStack> on = stacks(view, data.getList(BakingMatStation.STACKS, Tag.TAG_COMPOUND));
        progress = 0.0F;
        dough = ItemStack.EMPTY;
        raised = -1;
        for (int i = 0; i < off.size(); i++) {
            fly(view, off.get(i), at(view, Math.min(i, KitchenMat.PLACES - 1)), 0.0F);
        }
        int place = Math.min(off.isEmpty() ? data.getInt(BakingMatStation.PLACE) : 0, shown.size());
        shown = new ArrayList<>(shown.subList(0, off.isEmpty() ? place : 0));
        float longest = 0.0F;
        int first = shown.size();
        for (ItemStack stack : on) {
            if (shown.size() < KitchenMat.PLACES) {
                shown.add(stack);
            }
        }
        for (int i = first; i < shown.size(); i++) {
            dress(view, i, shown.get(i));
        }
        settle(view);
        for (int i = first; i < shown.size(); i++) {
            int index = i;
            float begins = (i - first) * STAGGER + (off.isEmpty() ? 0.0F : 0.2F);
            view.node("food_" + i).ifPresent(node -> node.setVisible(false));
            after(begins, () -> arrive(view, index, shown.size() - first));
            longest = Math.max(longest, begins + arriving(shown.get(i)));
        }
        busyUntil = clock + longest;
    }

    /** What is still on its way is there, before something else is shown. */
    private void finish(StationView view) {
        if (steps.isEmpty() && hands.isEmpty()) {
            return;
        }
        steps.clear();
        hands.forEach(KitchenMotions.Motion::stop);
        hands.clear();
        settle(view);
    }

    private static float arriving(ItemStack stack) {
        if (KitchenLooks.isPoured(stack)) {
            return KitchenMotions.Pour.pouredBy(stack) + 0.05F;
        }
        if (KitchenLooks.isCracked(stack)) {
            return KitchenMotions.Crack.landsBy() + 0.05F;
        }
        return isLoose(stack) ? 1.25F : FLY_TIME + 0.05F;
    }

    private void arrive(StationView view, int place, int count) {
        NodeView food = view.node("food_" + place).orElse(null);
        NodeView hand = view.node("hand_" + place).orElse(null);
        if (food == null || hand == null || place >= shown.size()) {
            return;
        }
        ItemStack stack = shown.get(place);
        Vector3f at = at(view, place);
        Vector3f onto = new Vector3f(MIDDLE + at.x, TOP, MIDDLE + at.z);
        float high = TOP + 5.0F;
        Vector3f from = FromPlayer.point(view, high, place, Math.max(1, count))
                .map(point -> new Vector3f(point.x, high, point.z)).orElse(new Vector3f(onto.x, high + 6.0F, onto.z));
        if (KitchenLooks.isPoured(stack)) {
            KitchenMotions.Pour pour = new KitchenMotions.Pour(hand, "ubes_mat_" + place, stack, from, onto, () -> TOP, null, HAND_SIZE, -1.0F,
                    0.0F);
            pour.onFlow(() -> grow(food, place, pour.flowTime()));
            hands.add(pour);
        } else if (KitchenLooks.isCracked(stack) && view.node("spill_" + place).isPresent()) {
            hands.add(new KitchenMotions.Crack(hand, view.node("spill_" + place).get(), stack, from, new Vector3f(2.5F, TOP, onto.z - 1.5F), onto,
                    () -> TOP, null, HAND_SIZE * 0.8F, FOOD, false, 0.0F).onLanded(() -> {
                        food.setVisible(true);
                        view.playSound(FarmersDelightContent.BOARD_PLACE, SURFACE, 0.4F, 1.4F);
                    }));
        } else if (isLoose(stack)) {
            hands.add(new KitchenMotions.Shake(hand, stack, from, onto, () -> TOP, null, HAND_SIZE, -1.0F, 0.0F));
            after(0.5F, () -> grow(food, place, 0.6F));
        } else {
            food.moveTo(from.x - MIDDLE, high, from.z - MIDDLE, 0.0F);
            food.scaleTo(scale[place] * 0.6F, 0.0F);
            food.setVisible(true);
            food.hopTo(at.x, lift[place], at.z, 2.5F, FLY_TIME);
            food.scaleTo(scale[place], FLY_TIME * 0.7F);
            after(FLY_TIME, () -> view.playSound(FarmersDelightContent.BOARD_PLACE, SURFACE, 0.4F,
                    1.1F + view.level().getRandom().nextFloat() * 0.2F));
        }
    }

    private void grow(NodeView food, int place, float seconds) {
        food.scaleTo(scale[place] * 0.25F, 0.0F);
        food.setVisible(true);
        food.scaleTo(scale[place], seconds);
    }

    /** {@code stack} goes from the mat to the cook: up first when {@code rises}, then away. */
    private void fly(StationView view, ItemStack stack, Vector3f at, float rises) {
        flier = (flier + 1) % FLIERS;
        view.node("fly_" + flier).ifPresent(node -> {
            Optional<ItemVoxels.Icon> icon = ItemVoxels.icon(stack);
            float drawn = 1.0F;
            node.rotateTo(0.0F, 0.0F, 0.0F, 0.0F);
            node.setTint(0xFFFFFFFF);
            if (icon.isPresent()) {
                node.setVisual(null);
                node.setShape(ItemVoxels.slab(icon.get(), HAND_SIZE, FOOD_THICK, null), icon.get().sprite());
            } else {
                node.setShape(null, null);
                node.setVisual(Visual.ofItem(stack.getItem()).withAnchor(new Vector3f(8.0F, 8.0F, 8.0F)));
                drawn = HAND_SIZE / ITEM_DRAWN;
            }
            float full = drawn;
            Vector3f away = FromPlayer.offset(view, TOP + 6.0F, 0, 1);
            node.moveTo(at.x, 1.0F, at.z, 0.0F);
            node.scaleTo(rises > 0.0F ? full * 0.5F : full, 0.0F);
            node.setVisible(true);
            if (rises > 0.0F) {
                node.moveTo(at.x, 3.5F, at.z, rises);
                node.scaleTo(full, rises);
            }
            Runnable leave = () -> {
                node.hopTo(away.x, 5.0F, away.z, 2.0F, AWAY);
                node.scaleTo(0.0F, AWAY);
            };
            if (rises > 0.0F) {
                after(rises + 0.15F, leave);
            } else {
                leave.run();
            }
        });
    }

    /** Food came off: it goes to the cook, the last one hops into its place. */
    private void back(StationView view, CompoundTag data) {
        finish(view);
        int place = data.getInt(BakingMatStation.PLACE);
        int last = shown.size() - 1;
        if (place < 0 || place > last) {
            return;
        }
        now = null;
        progress = 0.0F;
        raised = -1;
        fly(view, ItemStack.parseOptional(view.level().registryAccess(), data.getCompound(BakingMatStation.STACK)), at(view, place), 0.0F);
        ItemStack moved = shown.remove(last);
        if (place < last) {
            shown.set(place, moved);
            dress(view, place, moved);
        }
        settle(view);
        if (place < last) {
            Vector3f from = at(view, last);
            Vector3f to = at(view, place);
            view.node("food_" + place).ifPresent(node -> {
                node.moveTo(from.x, lift[place], from.z, 0.0F);
                node.hopTo(to.x, lift[place], to.z, 1.0F, 0.2F);
            });
        }
        view.playSound(SoundEvents.ITEM_PICKUP, SURFACE, 0.3F, 1.5F);
        busyUntil = clock + AWAY;
    }

    /** A roll is done: the food is dough, or the dough the next stage of itself, or the dish, which goes to the cook. */
    private void rolled(StationView view, CompoundTag data) {
        finish(view);
        awaiting = false;
        progress = 0.0F;
        raised = -1;
        shown = new ArrayList<>();
        dough = ItemStack.parseOptional(view.level().registryAccess(), data.getCompound(BakingMatStation.STACK));
        settle(view);
        boolean done = dough.isEmpty();
        if (!done) {
            view.node("dough").ifPresent(node -> {
                node.scaleTo(0.9F, 0.0F);
                node.scaleTo(1.0F, POP);
            });
        }
        List<ItemStack> got = stacks(view, data.getList(BakingMatStation.STACKS, Tag.TAG_COMPOUND));
        for (int i = 0; i < Math.min(FLIERS, got.size()); i++) {
            fly(view, got.get(i), new Vector3f((i - (Math.min(FLIERS, got.size()) - 1) / 2.0F) * 3.0F, 0.0F, 0.0F), RISE);
        }
        if (!got.isEmpty()) {
            after(RISE + 0.15F, () -> view.playSound(SoundEvents.ITEM_PICKUP, SURFACE, 0.35F, 1.4F));
        }
        view.spawnParticles(DiegesisParticles.DUST, new Vector3f(MIDDLE, TOP + 0.5F, MIDDLE), new Vector3f(0.0F, 1.5F, 0.0F), 4.0F, 5, FLOUR);
        busyUntil = clock + (done ? RISE + 0.15F + AWAY : POP);
        if (done) {
            now = null;
        } else if (now != null) {
            // The next roll can start before the block's own change arrives.
            now = new KitchenMat.Rolling(now.baking(), now.baking().stageOf(dough));
        }
    }

    /** What the mat would not take comes down from the hand and bounces back. */
    private void refused(StationView view, ItemStack stack) {
        awaiting = false;
        view.node("refused").ifPresent(node -> {
            float drawn = draw(node, stack, FOOD);
            node.scaleTo(drawn, 0.0F);
            node.moveTo(0.0F, 5.0F, 0.0F, 0.0F);
            node.setVisible(true);
            node.moveTo(0.0F, 2.0F, 0.0F, 0.09F);
            after(0.09F, () -> node.hopTo(0.0F, 5.0F, -6.0F, 1.2F, 0.22F));
            after(0.31F, () -> node.setVisible(false));
        });
        view.playSound(SoundEvents.WOOD_HIT, SURFACE, 0.4F, 0.8F);
    }

    private static List<ItemStack> stacks(StationView view, ListTag list) {
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            stacks.add(ItemStack.parseOptional(view.level().registryAccess(), list.getCompound(i)));
        }
        return stacks;
    }
}
