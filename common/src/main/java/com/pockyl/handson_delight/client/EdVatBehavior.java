package com.pockyl.handson_delight.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.joml.Vector3f;

import com.pockyl.diegesis.api.client.DiegesisParticles;
import com.pockyl.diegesis.api.client.MeshShape;
import com.pockyl.diegesis.api.client.NodeView;
import com.pockyl.diegesis.api.client.StationBehavior;
import com.pockyl.diegesis.api.client.StationView;
import com.pockyl.diegesis.api.event.SceneEvent;
import com.pockyl.diegesis.api.scene.Visual;
import com.pockyl.diegesis.api.state.StationState;
import com.pockyl.handson_delight.HandsOnDelight;
import com.pockyl.handson_delight.station.EdVatLogic;
import com.pockyl.handson_delight.station.EdVatStation;
import com.pockyl.handson_delight.station.KitchenEdVat;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * What Extra Delight's vat shows: its lid lifted off and laid down beside the crock, on the cook's left, the
 * liquid poured into it in its colour, what was dropped in floating round on it (lying on the floor while it is dry), the thing of a
 * stage shaken in. As it ages the liquid turns towards what it makes; done, that waits in the vat until it is drawn into its
 * containers. All that shows in the world too while nobody works there; the crock is the block itself then, and the lid its own block
 * while it is on. The lid goes off and on in one motion: up, over and down.
 * The badge shows what it makes, a pip for each stage, the thing and the lid the stage under way wants, the bar and the time left.
 */
public final class EdVatBehavior implements StationBehavior {
    /** The six places and the stage place. */
    private static final int SLOTS = KitchenEdVat.INGREDIENTS + 1;
    private static final String[] BADGE_PARTS = {"badge", "dial_track", "dial", "thermo", "thermo_now", "preview", "column"};
    /** The parts of the badge's column: children of {@code column}, they grow with it. */
    private static final String[] COLUMN_PARTS = {"cells", "want_item", "want_lid", "want_ok", "want_missing", "want_open"};
    /** The middle of Extra Delight's lid model, its own pixels: the lid icon turns about it. */
    private static final Vector3f LID_MIDDLE = new Vector3f(8.0F, 2.75F, 8.0F);
    private static final ResourceLocation BADGE_TEXTURE = new ResourceLocation("minecraft", "block/white_concrete");
    /** The crock's models, one for each of Extra Delight's looks of it, in the order of its {@code style}. */
    private static final String[] STYLES = {"copper_block", "white_terracotta", "light_gray_terracotta", "gray_terracotta",
            "black_terracotta", "brown_terracotta", "red_terracotta", "orange_terracotta", "yellow_terracotta", "lime_terracotta",
            "green_terracotta", "cyan_terracotta", "light_blue_terracotta", "blue_terracotta", "magenta_terracotta", "pink_terracotta",
            "purple_terracotta"};
    /**
     * Where a lid lifted off is laid flat, the middle of its underside in scene pixels, the first of these that is free: on the ground
     * at the crock's foot, left of the cook, else right; on the block beside the crock, right of the cook (the book hangs on the left),
     * else left.
     */
    private static final Vector3f[] LID_BESIDE = {new Vector3f(24.0F, 0.0F, 7.0F), new Vector3f(-8.0F, 0.0F, 7.0F),
            new Vector3f(-8.0F, 16.0F, 7.0F), new Vector3f(24.0F, 16.0F, 7.0F)};
    /**
     * With no room beside the crock the lid leans on the far rim, its knob towards the cook: this far turned from lying flat, degrees, and where the
     * middle of its underside is then, scene pixels. Its lower edge is let 2.5 px into the mouth, between the side rims, and its
     * underside lies on the inner edge of the far rim (y 16, z 13): held, not balanced. Its top reaches z 15.5: never into the block
     * behind, whatever stands there, and it hides neither the floor nor the liquid from the cook's camera.
     */
    private static final float LID_LEANS = -75.0F;
    private static final Vector3f LID_ASIDE_AT = new Vector3f(8.0F, 19.381F, 13.906F);
    /** Where the lid lies on the vat: the middle of its underside, on the rim; the scene's place of the {@code hinge} node. */
    private static final Vector3f LID_ON_AT = new Vector3f(8.0F, 16.0F, 8.0F);
    /** The lid's way: up, over, down, in this many seconds, this high over the higher end; the parts of the time each takes. */
    private static final float LID_TIME = 1.0F;
    private static final float LID_RISE = 2.5F;
    private static final float LID_UP_BY = 0.45F;
    private static final float LID_DOWN_FROM = 0.6F;
    private static final float LID_OVER_FROM = 0.25F;
    private static final float LID_OVER_TIME = 0.5F;
    /** Seconds the cook's model keeps its hand on the lid after it has come to rest: a hand is slower than the lid. */
    private static final float LID_IN_HAND = 0.35F;
    /** The inside: its floor, how deep it is to the rim, the rim, pixels (the scene's tank box). */
    private static final float FLOOR = 9.0F;
    private static final float DEPTH = 7.0F;
    private static final float RIM = 16.0F;
    private static final float CURRENT = 0.22F;
    /** A container drawing what waits in the vat, or the liquid back out, this high; dipped in on the right of the middle. */
    private static final float DIP_SIZE = 3.6F;
    private static final Vector3f DIP_AT = new Vector3f(6.0F, 0.0F, 8.6F);
    private static final float DISH_ITEM = 5.2F;
    private static final float ITEM_PIXELS = 8.0F;
    private static final Vector3f ICON_MIDDLE = new Vector3f(8.0F, 8.0F, 8.0F);
    /** How much darker a liquid looks in the crock than on its icon; how far it has turned to what it makes once it is done. */
    private static final float IN_SHADE = 0.85F;
    private static final float TURNING = 0.8F;
    private static final int WATER = 0xFF3F76E4;
    private static final float AGING_BUBBLES = 1.0F;
    private static final int BUBBLE_COLOR = 0x90FFFFFF;
    private static final Vector3f RISE = new Vector3f(0.0F, 3.5F, 0.0F);
    /** The badge, as the other vat's: a plate, stage pips over the icon, the bar and the time under it, what the stage wants beside it. */
    private static final int PLATE_COLOR = 0x8C1E140C;
    private static final int DIAL_COLOR = 0xFFFFCB6B;
    private static final int WAITING_COLOR = 0xFFA8A49C;
    private static final int TRACK_COLOR = 0x50FFF2DC;
    private static final int PIP_DONE = 0xFFFFCB6B;
    private static final int PIP_NOW = 0xFFFFF4D8;
    /** Stage dots over the icon: each this wide, this far apart (joined by a line), their top. */
    private static final int PIP_SIZE = 5;
    private static final int PIP_STEP = 9;
    private static final int PIP_TOP = -15;
    /** The column right of the icon for what the stage under way wants: its left edge, its places' size and their tops. */
    private static final int COLUMN_LEFT = 11;
    private static final int CELL = 11;
    private static final int ITEM_CELL_TOP = -13;
    private static final int LID_CELL_TOP = 0;
    /** The plate's right edge, narrow and with the column. */
    private static final int PLATE_RIGHT = 10;
    private static final int PLATE_WIDE_RIGHT = COLUMN_LEFT + CELL + 2;
    private static final int CELL_COLOR = 0x66000000;
    private static final int OK_COLOR = 0xFF8FD16A;
    private static final int MISSING_COLOR = 0xFFFFB347;
    private static final int OPEN_COLOR = 0xFFFF5A4A;
    private static final String[] TICK = {"....#", "...##", "#.##.", "###..", ".#..."};
    private static final int BAR_LEFT = -7;
    private static final int BAR_TOP = 10;
    private static final int BAR_LENGTH = 14;
    /** The lid of a stage that ages open, struck through: dimmed under the stroke. */
    private static final int LID_STRUCK = 0xFFB0A8A0;
    private static final float DONE_SWELL = 0.35F;
    private static final float DONE_TIME = 0.6F;
    private static final float READY_BREATH = 0.04F;
    private static final float NEED_TIME = 1.6F;
    private static final int DAY = 24000;

    private final RecipeBook book = new RecipeBook(new EdVatBook());
    private final UsableCache usable = new UsableCache();
    private final VatContents contents = new VatContents(SLOTS, FLOOR, RIM, this::surface);
    private List<KitchenEdVat.Aging> recipes = List.of();
    private float time;
    /** Where the station's lid was last told to be, -1 before the first look at it, and where it is shown now. */
    private int lidShown = -1;
    private Pose lidAt = new Pose(LID_ON_AT, 0.0F, 0.0F, 0.0F);
    /** The way it is on (none while {@code lidTo} is null) and how far along, 0 to 1. */
    private Pose lidFrom;
    private Pose lidTo;
    private float lidGone;
    /** The side the scene was turned to in the last frame. */
    private Direction turnedTo;
    /** The lid in the hand of the cook's model while it goes off or on. */
    private final ModelHand hand = new ModelHand();
    private BlockState lidLook;
    private String bodyModel = "";
    private float level;
    private int shownColor;
    private float turned;
    private float bubbles;
    private int amountBefore = -1;
    /** What waits in the vat and how much liquid is in it, as the last state change told it. */
    private ItemStack lastWaiting = ItemStack.EMPTY;
    private int lastAmount;
    private KitchenMotions.Motion pour;
    private KitchenMotions.Dip dip;
    private String drawnDial = "";
    private String drawnPips = "";
    private String drawnColumn = "";
    private String drawnPlate = "";
    private Item shownIcon;
    private Item shownWant;
    private Item drawnDish;
    private ItemStack dish = ItemStack.EMPTY;
    private Optional<KitchenEdVat.Aging> making = Optional.empty();
    private int servings;
    private boolean ready;
    private boolean sawAging;
    private int doneBefore;
    private float doneAt = -10.0F;
    private float needUntil = -10.0F;
    private Item needed;

    public EdVatBehavior(StationView view) {
    }

    /**
     * How the lid is held: the middle of its underside in scene pixels, turned about the up by {@code turn}, tipped by {@code tip}
     * (0 lying flat), and turned in its own plane by {@code spin}, degrees.
     */
    private record Pose(Vector3f at, float turn, float tip, float spin) {
        /** The same place in the world once the scene has been turned by {@code degrees}. */
        Pose sceneTurned(float degrees) {
            Vector3f from = new Vector3f(at).sub(8.0F, 0.0F, 8.0F).rotateY(degrees * Mth.DEG_TO_RAD).add(8.0F, 0.0F, 8.0F);
            // Lying flat, the turn is one about its own middle.
            return tip == 0.0F ? new Pose(from, turn, tip, Mth.wrapDegrees(spin + degrees))
                    : new Pose(from, Mth.wrapDegrees(turn + degrees), tip, spin);
        }

        /** Whether the lid rests in the same place: how it is turned in its own plane does not matter. */
        boolean sameAs(Pose other) {
            return at.distance(other.at) < 0.05F && Math.abs(Mth.wrapDegrees(turn - other.turn)) < 0.5F
                    && Math.abs(tip - other.tip) < 0.5F;
        }

        /** On the way to {@code to}, {@code k} of the time gone: up, over, down. */
        Pose towards(Pose to, float k) {
            float over = KitchenMotions.smooth((k - LID_OVER_FROM) / LID_OVER_TIME);
            // Never lower than over the rim: the way leads past the crock or across it.
            float top = Math.max(LID_ON_AT.y, Math.max(at.y, to.at.y)) + LID_RISE;
            Vector3f there = new Vector3f(at).lerp(to.at, over);
            there.y = k < LID_DOWN_FROM ? Mth.lerp(KitchenMotions.smooth(k / LID_UP_BY), at.y, top)
                    : Mth.lerp(KitchenMotions.smooth((k - LID_DOWN_FROM) / (1.0F - LID_DOWN_FROM)), top, to.at.y);
            return new Pose(there, turn + Mth.wrapDegrees(to.turn - turn) * over, Mth.lerp(over, tip, to.tip),
                    spin + Mth.wrapDegrees(to.spin - spin) * over);
        }
    }

    @Override
    public void onSceneReady(StationView view) {
        drawnDial = "";
        drawnPips = "";
        drawnColumn = "";
        drawnPlate = "";
        shownIcon = null;
        shownWant = null;
        drawnDish = null;
        shownColor = 0;
        bodyModel = "";
        lidLook = null;
        contents.sceneReady();
        recipes = KitchenEdVat.recipes(view.level());
        turnedTo = null;
        view.node("dial").ifPresent(dial -> dial.setTint(DIAL_COLOR));
        view.node("dial_track").ifPresent(track -> track.setTint(TRACK_COLOR));
        view.node("thermo").ifPresent(track -> track.setTint(TRACK_COLOR));
        view.node("badge").ifPresent(plate -> plate.setTint(PLATE_COLOR));
        view.node("cells").ifPresent(node -> node.setTint(CELL_COLOR));
        view.node("want_ok").ifPresent(node -> node.setTint(OK_COLOR));
        view.node("want_missing").ifPresent(node -> node.setTint(MISSING_COLOR));
        view.node("want_open").ifPresent(node -> node.setTint(OPEN_COLOR));
        for (String part : BADGE_PARTS) {
            view.node(part).ifPresent(node -> node.setOnTop(true));
        }
        for (String part : COLUMN_PARTS) {
            view.node(part).ifPresent(node -> node.setOnTop(true));
        }
        view.node("book_open").ifPresent(node -> node.setPainter(book));
        view.node("brew").ifPresent(brew -> {
            brew.setWakeLook(1.8F, 0.45F);
            brew.setFloatingWake(0.0F);
        });
        view.node("want_lid").ifPresent(node -> node.setVisual(Visual.ofBlock(KitchenEdVat.lid().defaultBlockState()).withAnchor(LID_MIDDLE)));
        lidShown = -1;
        refresh(view);
    }

    /**
     * The turn about the vertical that undoes the scene's own turn towards the cook: Diegesis turns a scene facing {@code facing} into
     * the world by minus its yaw (north 0, east 90, south 180, west 270), so a node turned by plus that yaw lies as in the world.
     */
    private static float lidTurn(Direction facing) {
        return Mth.wrapDegrees(facing.toYRot() + 180.0F);
    }

    /**
     * The turn about the vertical that shows the crock as the block stands in the world, whichever side the scene is turned to:
     * Extra Delight turns its model by its {@code facing}, east unturned.
     */
    private static float bodyTurn(Direction scene, BlockState block) {
        Direction facing = block.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                ? block.getValue(BlockStateProperties.HORIZONTAL_FACING) : Direction.EAST;
        return Mth.wrapDegrees(lidTurn(scene) - (facing.toYRot() + 90.0F));
    }

    @Override
    public void onOpen(StationView view) {
        recipes = KitchenEdVat.recipes(view.level());
        usable.clear();
        view.setInventoryFilter(stack -> usable.test(stack, this::usable));
        book.opened(view);
        doneBefore = doneCount(view.state());
        // What the cook came with is what they meant to put in, draw into or put on: a right click with it does it.
        LocalPlayer player = Minecraft.getInstance().player;
        // Except the empty bucket or bottle left in the hand by pouring: while something ages in the liquid, coming back with it is
        // no wish to draw the liquid out and spoil the batch. A click with it at the station still does.
        ItemStack held = player == null ? ItemStack.EMPTY : player.getMainHandItem();
        boolean drainsBatch = isEmptyContainer(held) && !KitchenEdVat.draws(recipes, waiting(view), held)
                && Arrays.stream(view.state().getItems(EdVatStation.INGREDIENTS)).anyMatch(stack -> !stack.isEmpty());
        // Nor does a second lid move the one that is there.
        boolean spareLid = KitchenEdVat.isLid(held)
                && Math.round(view.state().getControl(EdVatStation.LID)) != EdVatStation.LID_NONE;
        if (player != null && view.openedByUse() && player.inventoryMenu.getCarried().isEmpty() && usable(held) && !drainsBatch
                && !spareLid) {
            use(view, player.getInventory().selected, held, false);
        }
        refresh(view);
    }

    @Override
    public void onClose(StationView view) {
        book.shut(view);
        refresh(view);
    }

    @Override
    public void onStateChanged(StationView view, StationState.Changes changes) {
        refresh(view);
    }

    /** The lid is still on its way back onto the vat after the last one left: the scene stands in for the blocks until it is there. */
    @Override
    public boolean holdsBlock(StationView view) {
        return !view.isInUse() && KitchenEdVat.lidOn(view.level(), view.pos())
                && (lidShown == EdVatStation.LID_ASIDE || lidShown == EdVatStation.LID_ON && lidTo != null);
    }

    // What the cook uses.

    private KitchenEdVat.Access access() {
        return KitchenEdVat.access();
    }

    private boolean isLiquid(ItemStack stack) {
        return access() != null && access().liquidOf(stack).isPresent();
    }

    private boolean isEmptyContainer(ItemStack stack) {
        return stack.is(Items.BUCKET) || stack.is(Items.GLASS_BOTTLE);
    }

    /**
     * What the inventory at the vat shows: what goes into any recipe (its things, its liquids, the things its stages want), the lid,
     * the containers of what waits in it, and an empty bucket or bottle while there is liquid to draw back out.
     */
    private boolean usable(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (KitchenEdVat.isLid(stack)) {
            return true;
        }
        ItemStack waiting = lastWaiting;
        if (KitchenEdVat.isContainer(recipes, stack) || isEmptyContainer(stack)) {
            return KitchenEdVat.draws(recipes, waiting, stack) || waiting.isEmpty() && isEmptyContainer(stack) && lastAmount > 0;
        }
        if (isLiquid(stack)) {
            Fluid fluid = access().liquidOf(stack).get().fluid();
            return recipes.stream().anyMatch(recipe -> recipe.fluids().stream().anyMatch(wanted -> wanted.isSame(fluid)));
        }
        return recipes.stream().anyMatch(recipe -> recipe.isStageItem(stack)
                || recipe.ingredients().stream().anyMatch(ingredient -> ingredient.test(stack)));
    }

    /** A shift click in the inventory: the whole stack goes in, or draws as many servings as it holds containers. */
    @Override
    public boolean onInventoryShiftClick(StationView view, int slot, ItemStack stack) {
        if (!usable(stack)) {
            return false;
        }
        use(view, slot, stack, true);
        return true;
    }

    /** {@code stack}, in inventory slot {@code slot} (-1: on the cursor), is used on the vat. */
    private void use(StationView view, int slot, ItemStack stack, boolean all) {
        CompoundTag how = new CompoundTag();
        how.putInt(EdVatStation.FROM, slot);
        how.putBoolean(EdVatStation.ALL, all);
        if (KitchenEdVat.isLid(stack)) {
            // Brought to the vat it goes on; it never lifts the one that is there.
            view.sendAction(EdVatStation.ACTION_PUT, how);
            takeLid(view);
        } else if (KitchenEdVat.draws(recipes, waiting(view), stack)) {
            draw(view, all, slot);
        } else if (isEmptyContainer(stack) && !isLiquid(stack)) {
            scoop(view, slot, stack);
        } else if (!KitchenEdVat.isContainer(recipes, stack)) {
            view.sendAction(EdVatStation.ACTION_PUT, how);
        }
    }

    @Override
    public void onEvent(StationView view, SceneEvent event) {
        if (event instanceof SceneEvent.Click click && click.node().equals("book_open")) {
            book.click(view, click.button());
        } else if (event instanceof SceneEvent.Click click && click.button() == 0) {
            clicked(view, click.node());
        }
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

    /** Whatever the cook carries, clicked over the vat or its lid, is used on it: the left button the whole stack, the right one. */
    @Override
    public boolean onItemClick(StationView view, String node, ItemStack stack, int button, boolean shift) {
        if ("book_open".equals(node)) {
            book.click(view, button);
            return true;
        }
        if ("mouth".equals(node) || "served".equals(node) || "lid".equals(node) || "want_lid".equals(node)
                || node.startsWith("item_")) {
            use(view, -1, stack, button == 0 || shift);
            return true;
        }
        return false;
    }

    /** The lid goes off or on in the cook's hand: a hand is slower than the lid. */
    private void takeLid(StationView view) {
        hand.take(view, "lid", LID_TIME + LID_IN_HAND);
    }

    private boolean clicked(StationView view, String node) {
        switch (node) {
            case "lid", "want_lid" -> {
                CompoundTag data = new CompoundTag();
                // A click on the badge's lid with none at the vat puts on one from the inventory.
                data.putInt(EdVatStation.FROM, -2);
                view.sendAction(EdVatStation.ACTION_LID, data);
                takeLid(view);
            }
            case "served" -> draw(view, Screen.hasShiftDown(), -1);
            default -> {
                return false;
            }
        }
        return true;
    }

    private static ItemStack waiting(StationView view) {
        return view.state().getItem(EdVatStation.SERVINGS_SLOT);
    }

    /**
     * The cook takes what was made. What waits in the vat is drawn into the container they bring, on their cursor or from inventory
     * slot {@code from}: it is dipped in and comes up full. With nothing to draw it into, the badge shows the container it wants.
     * What lies in the output is taken as it lies.
     */
    private void draw(StationView view, boolean all, int from) {
        ItemStack drink = waiting(view);
        ItemStack served = view.state().getItem(EdVatStation.SERVED_SLOT);
        if (drink.isEmpty() && served.isEmpty()) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (!drink.isEmpty()) {
            ItemStack brought = player == null ? ItemStack.EMPTY
                    : from < 0 ? player.inventoryMenu.getCarried() : player.getInventory().getItem(from);
            if (!KitchenEdVat.draws(recipes, drink, brought)) {
                needUntil = time + NEED_TIME;
                needed = KitchenEdVat.bottling(recipes, drink).stream().findFirst().map(recipe -> recipe.container().getItem())
                        .orElse(null);
                view.playSound(SoundEvents.NOTE_BLOCK_BASS.value(), "badge", 0.3F, 0.7F);
                return;
            }
            if (dip == null) {
                dipFrom(view, brought.getItem(), drink.getItem());
            }
        } else {
            view.playSound(SoundEvents.ITEM_PICKUP, "served", 0.35F, 1.2F);
        }
        CompoundTag take = new CompoundTag();
        take.putBoolean(EdVatStation.ALL, all);
        take.putInt(EdVatStation.FROM, from);
        view.sendAction(EdVatStation.ACTION_TAKE, take);
    }

    /** An empty bucket or bottle draws the liquid back out: dipped in, it comes up full of it. */
    private void scoop(StationView view, int from, ItemStack empty) {
        Fluid fluid = fluid(view);
        if (fluid == Fluids.EMPTY || access() == null) {
            return;
        }
        Item full = empty.is(Items.BUCKET) ? fluid.getBucket()
                : access().containersOf(fluid).stream().filter(stack -> !stack.is(fluid.getBucket())).findFirst().map(ItemStack::getItem)
                .orElse(Items.AIR);
        if (full != Items.AIR && dip == null) {
            dipFrom(view, empty.getItem(), full);
        }
        CompoundTag data = new CompoundTag();
        data.putInt(EdVatStation.FROM, from);
        view.sendAction(EdVatStation.ACTION_SCOOP, data);
    }

    private void dipFrom(StationView view, Item empty, Item full) {
        Optional<NodeView> node = view.node("dipper");
        if (node.isEmpty()) {
            return;
        }
        Vector3f over = new Vector3f(DIP_AT.x, surface() + 3.0F, DIP_AT.z);
        Vector3f away = FromPlayer.point(view, RIM + VatContents.ARRIVE_FROM, 0, 1).orElse(new Vector3f(8.0F, RIM + 8.0F, 0.0F));
        KitchenMotions.showItem(node.get(), empty, DIP_SIZE, 0xFFFFFFFF);
        node.get().moveTo(over.x, over.y, over.z, 0.0F);
        node.get().rotateTo(0.0F, 0.0F, 0.0F, 0.0F);
        dip = new KitchenMotions.Dip(node.get(), full, over, new Vector3f(), away, this::surface, view.node("brew").orElse(null),
                DIP_SIZE / ITEM_PIXELS, DIP_SIZE, 0xFF000000 | shownColor,
                () -> view.playSound(SoundEvents.BOTTLE_FILL, "brew", 0.45F, 1.0F));
    }

    // What the vat shows.

    private static Fluid fluid(StationView view) {
        String id = view.state().data().getString(EdVatStation.FLUID);
        ResourceLocation key = id.isEmpty() ? null : ResourceLocation.tryParse(id);
        return key == null ? Fluids.EMPTY : BuiltInRegistries.FLUID.get(key);
    }

    private void refresh(StationView view) {
        StationState state = view.state();
        // They may come after the scene of a vat nobody has worked at yet.
        recipes = KitchenEdVat.recipes(view.level());
        ItemStack waitingNow = waiting(view);
        if (!ItemStack.isSameItem(waitingNow, lastWaiting)) {
            usable.clear();
        }
        lastWaiting = waitingNow.copy();
        int amount = state.data().getInt(EdVatStation.AMOUNT);
        if ((amount > 0) != (lastAmount > 0)) {
            usable.clear();
        }
        lastAmount = amount;
        ItemStack[] places = state.getItems(EdVatStation.INGREDIENTS);
        ItemStack[] items = Arrays.copyOf(places, SLOTS);
        items[SLOTS - 1] = state.getItem(EdVatStation.STAGE_SLOT);
        contents.update(view, items);
        poured(view, amount);
        dish(view);
        badgeState(view, places);
    }

    /** More liquid in the vat while the cook watches: it is poured from its container, a bucket for a bucketful, else a bottle. */
    private void poured(StationView view, int amount) {
        int before = amountBefore;
        amountBefore = amount;
        if (before < 0 || amount <= before || !view.isFocused() || access() == null) {
            return;
        }
        Fluid fluid = fluid(view);
        List<ItemStack> containers = access().containersOf(fluid);
        boolean bucketful = amount - before >= 1000;
        Optional<ItemStack> container = containers.stream().filter(stack -> stack.is(fluid.getBucket()) == bucketful).findFirst()
                .or(() -> containers.stream().findFirst());
        Optional<NodeView> hand = view.node("hand_liquid");
        Optional<Vector3f> from = FromPlayer.point(view, RIM + VatContents.ARRIVE_FROM, 0, 1);
        if (container.isEmpty() || hand.isEmpty() || from.isEmpty()) {
            return;
        }
        if (pour != null) {
            pour.stop();
        }
        view.node("brew").ifPresent(brew -> brew.holdLevel(KitchenMotions.Pour.pouredBy(container.get()) - 0.5F, 0.6F));
        pour = new KitchenMotions.Pour(hand.get(), "pour_liquid", container.get(), from.get(),
                new Vector3f(VatContents.POUR_X, 0.0F, VatContents.POUR_Z), this::surface, "brew", VatContents.HAND_SIZE, -1.0F, 0.0F)
                .lipAtLeast(RIM + 1.0F);
    }

    /** What was made lying in the vat: in its output (made Extra Delight's way), or waiting as servings of solid food (not bottled). */
    private void dish(StationView view) {
        ItemStack served = view.state().getItem(EdVatStation.SERVED_SLOT);
        ItemStack waiting = waiting(view);
        Item item = !served.isEmpty() ? served.getItem() : !waiting.isEmpty() && !bottled(waiting) ? waiting.getItem() : null;
        if (item != drawnDish) {
            drawnDish = item;
            view.node("dish").ifPresent(node -> {
                node.setVisible(item != null);
                if (item != null) {
                    node.setVisual(Visual.ofItem(item).withAnchor(ICON_MIDDLE));
                    node.scaleTo(DISH_ITEM / ITEM_PIXELS, 0.0F);
                }
            });
        }
        boolean any = item != null || !waiting.isEmpty();
        view.node("served").ifPresent(node -> node.setVisible(any));
    }

    /** Whether what waits in the vat is drawn into bottles: a sauce, a vinegar, a brine of pickles; it shows as the liquid alone. */
    private boolean bottled(ItemStack waiting) {
        return KitchenEdVat.bottling(recipes, waiting).stream().anyMatch(recipe -> recipe.container().is(Items.GLASS_BOTTLE));
    }

    private static int doneCount(StationState state) {
        return state.getItem(EdVatStation.SERVED_SLOT).getCount() + state.getItem(EdVatStation.SERVINGS_SLOT).getCount();
    }

    private void badgeState(StationView view, ItemStack[] places) {
        StationState state = view.state();
        float progress = state.getControl(EdVatStation.PROGRESS);
        ItemStack waiting = waiting(view);
        ItemStack served = state.getItem(EdVatStation.SERVED_SLOT);
        String id = state.data().getString(EdVatStation.MAKING);
        making = id.isEmpty() ? KitchenEdVat.matchingPlaces(recipes, places)
                : recipes.stream().filter(recipe -> recipe.id().toString().equals(id)).findFirst();
        servings = 0;
        ready = false;
        if (making.isPresent()) {
            dish = making.get().result();
        } else if (!waiting.isEmpty() || !served.isEmpty()) {
            dish = waiting.isEmpty() ? served : waiting;
            servings = dish.getCount();
            ready = true;
        } else {
            dish = ItemStack.EMPTY;
        }
        if (progress > 0.0F || state.data().getInt(EdVatStation.STAGE_NOW) > 0) {
            sawAging = true;
        }
        int done = doneCount(state);
        if (done > doneBefore && sawAging) {
            sawAging = false;
            done(view);
        }
        doneBefore = done;
    }

    private void done(StationView view) {
        doneAt = time;
        view.node("brew").ifPresent(brew -> brew.ripple(8.0F, 8.0F, 0.6F));
        if (view.isInUse()) {
            view.playSound(SoundEvents.NOTE_BLOCK_CHIME.value(), "badge", 0.35F, 1.26F);
            view.playSound(SoundEvents.NOTE_BLOCK_CHIME.value(), "badge", 0.3F, 1.5F);
            view.spawnOnLiquid(DiegesisParticles.GLINT, "brew", 6, 0xFFFFE6A0, new Vector3f(0.0F, 2.0F, 0.0F));
        }
    }

    @Override
    public void frame(StationView view, float dt) {
        time += dt;
        hand.frame(view, dt);
        boolean inUse = view.isInUse();
        boolean whole = view.isBlockHidden();
        sceneTurned(view);
        body(view, whole);
        lid(view, dt, whole);
        // The crock in the world is open as the scene's is: what is in it shows at any time, but under the lid's own block.
        boolean inside = whole || lidShown != EdVatStation.LID_ON || lidTo != null;
        boolean wet = view.state().getTank(EdVatStation.BREW).amount() > 0;
        liquid(view, dt, inside, wet);
        turned += dt * (wet ? CURRENT : 0.0F);
        view.node("brew").ifPresent(brew -> brew.setCurrent(wet ? CURRENT : 0.0F));
        boolean reachable = inUse && (lidShown == EdVatStation.LID_NONE || lidShown == EdVatStation.LID_ASIDE && lidTo == null);
        contents.frame(view, dt, time, turned, level, shownColor, inside, wet, whole && wet, reachable);
        if (pour != null && !pour.frame(view, dt)) {
            pour = null;
        }
        if (dip != null && !dip.frame(view, dt)) {
            dip = null;
        }
        view.node("dish").ifPresent(node -> {
            node.setVisible(inside && drawnDish != null);
            float swing = contents.swing();
            Vector3f back = new Vector3f(0.0F, 0.0F, VatContents.PILE_BACK).rotateY(swing * Mth.DEG_TO_RAD);
            node.moveTo(back.x, surface() - FLOOR + 0.15F, back.z, 0.0F);
            node.rotateTo(-90.0F, swing, 0.0F, 0.0F);
        });
        view.node("served").ifPresent(node -> node.setEnabled(reachable));
        view.node("mouth").ifPresent(node -> node.setEnabled(inUse));
        book.frame(view, dt);
        float appear = RecipeBook.appear(view);
        badge(view, inUse && RecipeBook.isWorkedAt(view) && appear > RecipeBook.SPECK);
        float swell = badgeSwell();
        for (String part : BADGE_PARTS) {
            view.node(part).ifPresent(node -> node.scaleTo(appear * swell, 0.0F));
        }
    }

    /** The open crock, in the look of the block (its style), turned as the block stands; drawn only while the block is hidden. */
    private void body(StationView view, boolean whole) {
        BlockState block = view.level().getBlockState(view.pos());
        int style = 0;
        for (Property<?> property : block.getProperties()) {
            if (property.getName().equals("style") && block.getValue(property) instanceof Integer value) {
                style = Mth.clamp(value, 0, STYLES.length - 1);
            }
        }
        String model = style == 0 ? "body" : "body_" + STYLES[style];
        Optional<NodeView> body = view.node("body");
        if (body.isPresent() && !model.equals(bodyModel)) {
            bodyModel = model;
            body.get().setVisual(Visual.ofModel(HandsOnDelight.id("diegesis/ed_vat/" + model)).asLitAsBlock());
        }
        float turn = bodyTurn(view.facing(), block);
        body.ifPresent(node -> {
            node.rotateTo(0.0F, turn, 0.0F, 0.0F);
            node.setVisible(whole);
        });
    }

    /** The scene was turned to a cook at another side: the lid and what is in the vat stay where they are in the world. */
    private void sceneTurned(StationView view) {
        Direction facing = view.facing();
        if (turnedTo != null && turnedTo != facing) {
            float by = Mth.wrapDegrees(lidTurn(facing) - lidTurn(turnedTo));
            contents.sceneTurned(by);
            lidAt = lidAt.sceneTurned(by);
            if (lidTo != null) {
                lidFrom = lidFrom.sceneTurned(by);
                lidTo = lidTo.sceneTurned(by);
            }
        }
        turnedTo = facing;
    }

    /** Where the lid rests when it is {@code where}: on the vat as its block stands, or beside it for a cook at the scene's front. */
    private static Pose lidRest(StationView view, int where) {
        return where == EdVatStation.LID_ASIDE ? lidBeside(view, 0.0F) : new Pose(LID_ON_AT, 0.0F, 0.0F, lidTurn(view.facing()));
    }

    /** Where a lid set aside lies for a cook at the side {@code turned} degrees from the scene's front. */
    private static Pose lidBeside(StationView view, float turned) {
        float spin = Mth.wrapDegrees(lidTurn(view.facing()) - turned);
        for (Vector3f place : LID_BESIDE) {
            Pose lying = new Pose(place, 0.0F, 0.0F, spin).sceneTurned(turned);
            if (hasRoom(view, lying.at)) {
                return lying;
            }
        }
        return new Pose(LID_ASIDE_AT, 0.0F, LID_LEANS, spin).sceneTurned(turned);
    }

    /** Whether the lid can lie at {@code at}: nothing in the way there, and something firm under it. */
    private static boolean hasRoom(StationView view, Vector3f at) {
        BlockPos there = BlockPos.containing(view.toWorld(at.x, at.y + 4.0F, at.z));
        BlockState in = view.level().getBlockState(there);
        return in.getCollisionShape(view.level(), there).isEmpty() && in.getFluidState().isEmpty()
                && view.level().getBlockState(there.below()).isFaceSturdy(view.level(), there.below(), Direction.UP);
    }

    /** Where a lid set aside lies before anybody has worked here in sight of this client: as for a cook at the block's front. */
    private static Pose lidAsFound(StationView view) {
        BlockState block = view.level().getBlockState(view.pos());
        Direction front = block.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                ? block.getValue(BlockStateProperties.HORIZONTAL_FACING) : view.facing();
        return lidBeside(view, Mth.wrapDegrees(lidTurn(view.facing()) - lidTurn(front)));
    }

    /** Where a lid from the cook's inventory comes from, and one that goes to it goes. */
    private static Pose lidAtTheCook(StationView view) {
        return new Pose(FromPlayer.point(view, RIM + VatContents.ARRIVE_FROM, 0, 1).orElse(new Vector3f(8.0F, RIM + 10.0F, -4.0F)), 0.0F,
                0.0F, lidTurn(view.facing()));
    }

    private void moveLid(StationView view, Pose to) {
        lidFrom = lidAt;
        lidTo = to;
        lidGone = 0.0F;
        view.playSound(SoundEvents.COPPER_STEP, "lid", 0.5F, 1.2F);
    }

    /**
     * The lid, exactly where the station has it: on the rim, laid beside the crock, or nowhere. It goes from one to the other,
     * and from and to the cook, up, over and down. Set aside it lies there in the world too, while nobody works here; on the vat it
     * is its own block then. A cook at another side has it put on their left; where something
     * was built in its place it goes to the next free one.
     */
    private void lid(StationView view, float dt, boolean whole) {
        boolean inUse = view.isInUse();
        // Nobody here: as the world has it at this moment, so that the lid is never there twice or not at all.
        int now = inUse ? Math.round(view.state().getControl(EdVatStation.LID))
                : EdVatLogic.lid(view.level(), view.pos(), KitchenEdVat.of(view.level().getBlockEntity(view.pos())));
        Optional<NodeView> node = view.node("lid");
        if (node.isEmpty()) {
            return;
        }
        BlockState look = lidLook(view, now);
        if (look != null && look != lidLook) {
            lidLook = look;
            node.get().setVisual(Visual.ofBlock(look).asLitAsBlock());
            // The badge's lid is the lid of this vat, in its look.
            view.node("want_lid").ifPresent(icon -> icon.setVisual(Visual.ofBlock(look).withAnchor(LID_MIDDLE)));
        }
        Pose rest = lidRest(view, now);
        boolean none = now == EdVatStation.LID_NONE;
        if (lidShown < 0 || !inUse && now != lidShown && (none || lidShown == EdVatStation.LID_NONE)) {
            // As it is found; or a lid put on or taken by hand in the world, where nothing flies.
            lidAt = now == EdVatStation.LID_ASIDE && !inUse ? lidAsFound(view) : rest;
            lidTo = null;
        } else if (now != lidShown) {
            if (lidShown == EdVatStation.LID_NONE && lidTo == null) {
                lidAt = lidAtTheCook(view);
            }
            moveLid(view, none ? lidAtTheCook(view) : rest);
        } else if (lidTo == null && now == EdVatStation.LID_ON) {
            lidAt = rest;
        } else if (lidTo == null && inUse && !none && !lidAt.sameAs(rest)) {
            moveLid(view, rest);
        } else if (lidTo == null && !inUse && now == EdVatStation.LID_ASIDE && (lidAt.tip == 0.0F ? !hasRoom(view, lidAt.at)
                : lidAsFound(view).tip == 0.0F)) {
            moveLid(view, lidAsFound(view));
        }
        lidShown = now;
        if (lidTo != null) {
            lidGone = Math.min(1.0F, lidGone + dt / LID_TIME);
            lidAt = lidFrom.towards(lidTo, lidGone);
            if (lidGone >= 1.0F) {
                lidAt = lidTo;
                lidTo = null;
                if (!none) {
                    view.playSound(now == EdVatStation.LID_ON ? SoundEvents.COPPER_PLACE : SoundEvents.COPPER_HIT, "lid", 0.45F, 1.1F);
                }
            }
        }
        view.node("hinge").ifPresent(hinge -> {
            // A flight moves the node by its offset from its own place (moveTo).
            hinge.moveTo(lidAt.at.x - LID_ON_AT.x, lidAt.at.y - LID_ON_AT.y, lidAt.at.z - LID_ON_AT.z, 0.0F);
            hinge.rotateTo(0.0F, lidAt.turn, 0.0F, 0.0F);
        });
        view.node("tilt").ifPresent(tilt -> tilt.rotateTo(lidAt.tip, 0.0F, 0.0F, 0.0F));
        node.get().rotateTo(0.0F, lidAt.spin, 0.0F, 0.0F);
        node.get().setVisible(lidTo != null || now == EdVatStation.LID_ASIDE || whole && now == EdVatStation.LID_ON);
        node.get().setEnabled(inUse && !none && lidTo == null);
    }

    /** The look of the lid: the block on the vat, the one set aside as its item says, or Extra Delight's first look. */
    private BlockState lidLook(StationView view, int now) {
        BlockState above = view.level().getBlockState(view.pos().above());
        if (KitchenEdVat.isLid(above)) {
            return above;
        }
        KitchenEdVat vat = KitchenEdVat.of(view.level().getBlockEntity(view.pos()));
        if (vat != null && !vat.handson$lidAside().isEmpty()) {
            return EdVatLogic.asBlock(vat.handson$lidAside());
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            int slot = EdVatLogic.lidSlot(player.getInventory());
            if (slot >= 0) {
                return EdVatLogic.asBlock(player.getInventory().getItem(slot));
            }
        }
        return lidLook != null ? lidLook : KitchenEdVat.lid().defaultBlockState();
    }

    /**
     * The liquid: as high as what was poured or waits to be drawn, in its colour, turning towards what it makes as it ages through its
     * stages; what ages sends up a bubble now and then.
     */
    private void liquid(StationView view, float dt, boolean inside, boolean wet) {
        Optional<NodeView> brew = view.node("brew");
        if (brew.isEmpty()) {
            return;
        }
        NodeView node = brew.get();
        float wanted = view.state().getTank(EdVatStation.BREW).amount() / 100.0F;
        level = Mth.lerp(Math.min(1.0F, dt * 3.0F), level, wanted);
        int target = baseColor(view);
        int stages = Math.max(1, view.state().data().getInt(EdVatStation.STAGES));
        float progress = view.state().getControl(EdVatStation.PROGRESS);
        int stage = view.state().data().getInt(EdVatStation.STAGE_NOW);
        boolean aging = making.isPresent() && (progress > 0.0F || stage > 0);
        if (aging) {
            float along = Mth.clamp((stage + progress) / stages, 0.0F, 1.0F);
            target = KitchenLooks.mix(target, made(making.get().result()), TURNING * KitchenMotions.smooth(along));
        }
        if (target != shownColor) {
            shownColor = target;
            node.setLiquidColor(target);
        }
        node.setVisible(inside);
        node.setMottle(wet ? 0.02F : 0.0F);
        if (view.isBlockHidden() && wet && aging && progress > 0.0F) {
            bubbles += dt * AGING_BUBBLES;
            if (bubbles >= 1.0F) {
                view.spawnInLiquid(DiegesisParticles.BUBBLE, "brew", (int) bubbles, BUBBLE_COLOR, RISE);
                bubbles -= (int) bubbles;
            }
        }
    }

    /** The colour of the liquid in the vat, or of what waits in it: a sauce, a vinegar, a brine. */
    private int baseColor(StationView view) {
        ItemStack waiting = waiting(view);
        if (!waiting.isEmpty() && fluid(view) == Fluids.EMPTY) {
            return made(waiting);
        }
        Fluid fluid = fluid(view);
        if (fluid == Fluids.EMPTY) {
            return WATER;
        }
        if (fluid.isSame(Fluids.WATER)) {
            return WATER;
        }
        int color = access() == null ? WATER
                : access().containersOf(fluid).stream().findFirst().map(KitchenLooks::liquidColor).orElse(WATER);
        return 0xFF000000 | Math.round((color >> 16 & 0xFF) * IN_SHADE) << 16 | Math.round((color >> 8 & 0xFF) * IN_SHADE) << 8
                | Math.round((color & 0xFF) * IN_SHADE);
    }

    /** A colour as a liquid shows it in bulk: more saturated than the few pixels of an icon, as beer is amber and not beige. */
    private static int vivid(int rgb) {
        float[] hsb = java.awt.Color.RGBtoHSB(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF, null);
        return 0xFF000000 | java.awt.Color.HSBtoRGB(hsb[0], Math.min(1.0F, hsb[1] * 1.6F + 0.1F), Math.min(1.0F, hsb[2] * 0.95F));
    }

    /** The colour of what the vat makes, as it shows in bulk. */
    private static int made(ItemStack result) {
        return vivid(FoodColors.main(result));
    }

    private float surface() {
        return FLOOR + DEPTH * level;
    }

    private float badgeSwell() {
        float since = time - doneAt;
        if (since >= 0.0F && since < DONE_TIME) {
            return 1.0F + DONE_SWELL * Mth.sin(Mth.PI * since / DONE_TIME);
        }
        return ready ? 1.0F + READY_BREATH * (0.5F - 0.5F * Mth.cos(time * 2.4F)) : 1.0F;
    }

    /**
     * The badge while something ages or waits: what it makes; a dot for each stage on a line, those done filled, the one under way a
     * ring; the bar and the time left of that stage (days, or minutes and seconds under a day), grey while it waits; in a column right
     * of the icon the thing the stage wants and the lid, each ticked or framed blinking, the lid struck through for a stage that ages
     * open.
     */
    private void badge(StationView view, boolean cookHere) {
        boolean shown = cookHere && !dish.isEmpty();
        view.node("badge").ifPresent(plate -> plate.setVisible(shown));
        StationState state = view.state();
        float progress = state.getControl(EdVatStation.PROGRESS);
        int left = state.data().getInt(EdVatStation.LEFT);
        int stage = state.data().getInt(EdVatStation.STAGE_NOW);
        int stages = making.map(recipe -> recipe.stages().size()).orElse(0);
        boolean aging = making.isPresent();
        Optional<KitchenEdVat.Stage> now = making.flatMap(recipe -> recipe.stage(stage));
        boolean itemFits = now.map(wanted -> wanted.fits(state.getItem(EdVatStation.STAGE_SLOT))).orElse(true);
        int lidNow = Math.round(state.getControl(EdVatStation.LID));
        boolean lidFits = now.map(wanted -> wanted.lid() == (lidNow == EdVatStation.LID_ON)).orElse(true);
        boolean liquidFits = making.map(recipe -> recipe.takes(fluid(view), state.data().getInt(EdVatStation.AMOUNT))).orElse(true);
        boolean waiting = aging && (!itemFits || !lidFits || !liquidFits);
        int bar = aging ? Math.round(progress * BAR_LENGTH) : ready ? BAR_LENGTH : 0;
        String text = aging && left > 0 ? duration(left) : !aging && servings > 0 ? "x" + Math.min(servings, 99) : "";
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
        view.node("dial").ifPresent(node -> node.setTint(waiting ? WAITING_COLOR : DIAL_COLOR));
        String pips = stages + "/" + stage;
        if (!pips.equals(drawnPips)) {
            drawnPips = pips;
            // A dot for each stage on a line: those done filled, the one under way a ring, those to come dim.
            int width = stages * PIP_SIZE + (stages - 1) * (PIP_STEP - PIP_SIZE);
            int first = -width / 2;
            MeshShape.Builder dim = MeshShape.builder();
            MeshShape.Builder lit = MeshShape.builder();
            for (int cell = 0; cell < stages; cell++) {
                int x = first + cell * PIP_STEP;
                if (cell > 0) {
                    PotBehavior.pixels(cell <= stage ? lit : dim, x - (PIP_STEP - PIP_SIZE) + 1, PIP_TOP + PIP_SIZE / 2,
                            PIP_STEP - PIP_SIZE - 2, 1);
                }
                dot(cell <= stage ? lit : dim, x, PIP_TOP, cell == stage);
            }
            view.node("thermo").ifPresent(node -> node.setShape(dim.build(), BADGE_TEXTURE, true));
            view.node("thermo_now").ifPresent(node -> node.setShape(lit.build(), BADGE_TEXTURE, true));
        }
        boolean blink = Mth.sin(time * 6.0F) > 0.0F;
        view.node("dial_track").ifPresent(node -> node.setVisible(shown));
        view.node("dial").ifPresent(node -> node.setVisible(shown));
        view.node("thermo").ifPresent(node -> node.setVisible(shown && stages > 1));
        view.node("thermo_now").ifPresent(node -> {
            node.setVisible(shown && stages > 1);
            node.setTint(stage >= stages ? PIP_DONE : PIP_NOW);
        });
        Item want = now.filter(KitchenEdVat.Stage::wantsItem).map(wanted -> wanted.ingredient().getItems())
                .filter(items -> items.length > 0).map(items -> items[0].getItem()).orElse(null);
        boolean wantsLid = now.map(KitchenEdVat.Stage::lid).orElse(false);
        // The column right of the icon while a stage is under way: its thing in the upper place, the lid in the lower one, each
        // ticked when it is as the stage wants it, framed and blinking when not; a stage that ages open strikes the lid through.
        boolean column = shown && aging && now.isPresent();
        boolean itemPlace = column && want != null;
        plate(view, column);
        view.node("want_item").ifPresent(node -> {
            if (want != shownWant && want != null) {
                node.setVisual(Visual.ofItem(want).withAnchor(ICON_MIDDLE));
                node.setTooltip(new ItemStack(want).getHoverName());
            }
            shownWant = want;
            node.setVisible(itemPlace);
        });
        view.node("want_lid").ifPresent(node -> {
            node.setVisible(column);
            node.setTint(wantsLid ? 0xFFFFFFFF : LID_STRUCK);
            Component lid = new ItemStack(KitchenEdVat.lid()).getHoverName();
            node.setTooltip(wantsLid ? lid : Component.translatable("handson_delight.vat.open", lid));
        });
        String marks = column + "/" + itemPlace + "/" + itemFits + "/" + wantsLid + "/" + lidFits;
        if (!marks.equals(drawnColumn)) {
            drawnColumn = marks;
            MeshShape.Builder cells = MeshShape.builder();
            MeshShape.Builder ok = MeshShape.builder();
            MeshShape.Builder missing = MeshShape.builder();
            MeshShape.Builder open = MeshShape.builder();
            if (itemPlace) {
                PotBehavior.pixels(cells, COLUMN_LEFT, ITEM_CELL_TOP, CELL, CELL);
                mark(itemFits ? ok : missing, ITEM_CELL_TOP, itemFits);
            }
            if (column) {
                PotBehavior.pixels(cells, COLUMN_LEFT, LID_CELL_TOP, CELL, CELL);
                if (!wantsLid) {
                    for (int step = 0; step < CELL; step++) {
                        PotBehavior.pixels(open, COLUMN_LEFT + CELL - 1 - step, LID_CELL_TOP + step, 1, 1);
                    }
                }
                mark(lidFits ? ok : missing, LID_CELL_TOP, lidFits);
            }
            view.node("cells").ifPresent(node -> node.setShape(cells.build(), BADGE_TEXTURE, true));
            view.node("want_ok").ifPresent(node -> node.setShape(ok.build(), BADGE_TEXTURE, true));
            view.node("want_missing").ifPresent(node -> node.setShape(missing.build(), BADGE_TEXTURE, true));
            view.node("want_open").ifPresent(node -> node.setShape(open.build(), BADGE_TEXTURE, true));
        }
        view.node("cells").ifPresent(node -> node.setVisible(column));
        view.node("want_ok").ifPresent(node -> node.setVisible(column));
        view.node("want_missing").ifPresent(node -> node.setVisible(column && blink));
        view.node("want_open").ifPresent(node -> node.setVisible(column));
        preview(view, shown, aging ? left : 0);
    }

    /** The plate behind the badge, wider while it has the column of what the stage wants. */
    private void plate(StationView view, boolean wide) {
        String plate = wide ? "wide" : "narrow";
        if (plate.equals(drawnPlate)) {
            return;
        }
        drawnPlate = plate;
        int right = wide ? PLATE_WIDE_RIGHT : PLATE_RIGHT;
        MeshShape.Builder shape = MeshShape.builder();
        PotBehavior.pixels(shape, -10, -17, right + 10, 37);
        PotBehavior.pixels(shape, -9, -18, right + 8, 1);
        PotBehavior.pixels(shape, -9, 20, right + 8, 1);
        view.node("badge").ifPresent(node -> node.setShape(shape.build(), BADGE_TEXTURE, true));
    }

    /** A stage dot at {@code left, top}: a rounded spot, or a ring for the stage under way. */
    private static void dot(MeshShape.Builder shape, int left, int top, boolean ring) {
        PotBehavior.pixels(shape, left + 1, top, PIP_SIZE - 2, 1);
        PotBehavior.pixels(shape, left + 1, top + PIP_SIZE - 1, PIP_SIZE - 2, 1);
        if (ring) {
            PotBehavior.pixels(shape, left, top + 1, 1, PIP_SIZE - 2);
            PotBehavior.pixels(shape, left + PIP_SIZE - 1, top + 1, 1, PIP_SIZE - 2);
        } else {
            PotBehavior.pixels(shape, left, top + 1, PIP_SIZE, PIP_SIZE - 2);
        }
    }

    /**
     * The mark of the column's place at {@code top}: a tick in its lower right corner when its want is met, else a frame round it
     * (drawn blinking).
     */
    private static void mark(MeshShape.Builder shape, int top, boolean met) {
        if (met) {
            int left = COLUMN_LEFT + CELL - TICK[0].length() + 1;
            int first = top + CELL - TICK.length + 1;
            for (int row = 0; row < TICK.length; row++) {
                for (int column = 0; column < TICK[row].length(); column++) {
                    if (TICK[row].charAt(column) == '#') {
                        PotBehavior.pixels(shape, left + column, first + row, 1, 1);
                    }
                }
            }
            return;
        }
        PotBehavior.pixels(shape, COLUMN_LEFT - 1, top - 1, CELL + 2, 1);
        PotBehavior.pixels(shape, COLUMN_LEFT - 1, top + CELL, CELL + 2, 1);
        PotBehavior.pixels(shape, COLUMN_LEFT - 1, top, 1, CELL);
        PotBehavior.pixels(shape, COLUMN_LEFT + CELL, top, 1, CELL);
    }

    /** Ticks as the badge tells them: whole days over a day ({@code 3d}), else minutes and seconds. */
    private static String duration(int ticks) {
        if (ticks >= DAY) {
            return Mth.ceil(ticks / (float) DAY) + "d";
        }
        int seconds = Math.max(1, Mth.ceil(ticks / 20.0F));
        return seconds >= 60 ? seconds / 60 + ":" + String.format("%02d", seconds % 60) : Integer.toString(seconds);
    }

    /** The icon of what ages or waits, with its name and the time left on hover; the container a cook lacks, blinking, for a moment. */
    private void preview(StationView view, boolean shown, int left) {
        boolean asking = needed != null && time < needUntil;
        view.node("preview").ifPresent(node -> {
            node.setVisible(shown && (!asking || Mth.sin(time * 9.0F) > -0.3F));
            if (!shown) {
                return;
            }
            Item icon = asking ? needed : dish.getItem();
            if (shownIcon != icon) {
                shownIcon = icon;
                node.setVisual(Visual.ofItem(icon).withAnchor(ICON_MIDDLE));
            }
            Component name = asking ? new ItemStack(needed).getHoverName() : dish.getHoverName();
            node.setTooltip(left <= 0 ? name : left >= DAY
                    ? Component.translatable("handson_delight.vat.aging_days", name, Mth.ceil(left / (float) DAY))
                    : Component.translatable("handson_delight.pot.cooking", name, Math.max(1, Mth.ceil(left / 20.0F))));
        });
    }
}
