package com.pockyl.handson_delight.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.lwjgl.glfw.GLFW;

import com.pockyl.diegesis.api.client.DiegesisParticles;
import com.pockyl.diegesis.api.client.MenuAccess;
import com.pockyl.diegesis.api.client.NodeView;
import com.pockyl.diegesis.api.client.StationBehavior;
import com.pockyl.diegesis.api.client.StationView;
import com.pockyl.diegesis.api.event.SceneEvent;
import com.pockyl.handson_delight.station.DoughShapingStation;

import java.util.List;
import java.util.Optional;

/**
 * Extra Delight's dough shaping board worked by hand. The board is its block, as this mod shows it in the world: flour on the
 * counter, the rolling pin lying across it, a cutter in front (Extra Delight's second cutter is left out, in the world too).
 * Coming to it the cook clears the board: the pin goes aside to the back, the cutter into the front corner (both are back as the
 * block has them on leaving). The dough lies in the flour: laid there from the
 * hand that opened the board, by a click, or from the inventory when its shape is picked in the book (the board's list of shapes).
 * The cook rolls it out: the pin is taken by its handle and pushed to and fro over the dough, which spreads and thins as far as it
 * was rolled. Then the cutter is taken and pressed into the sheet where the cook clicks, one piece a press, in a grid of places
 * that fills the sheet: the piece's shape is cut out of the sheet and the piece lies in it. The shape is the one the book is open
 * at, or the dough's first. At the last press the pieces spring up and go to the inventory, and the cutter goes back to its
 * corner. Shift on the last press cuts all the dough on the board. Everything is the block's own menu: its slot, its buttons, its
 * result, clicked as its screen would.
 */
final class DoughShapingBehavior implements StationBehavior {
    /**
     * The dough as it is seen. The slot itself draws nothing: its box stays the lump's, so the sheet rolled out over the board
     * does not take the clicks meant for the cutter.
     */
    private static final String DOUGH = "dough";
    private static final String INPUT = DoughShapingStation.INPUT;
    private static final String PIN = "pin";
    /** The pin itself, which the block has lying askew: turned straight while the board is worked. */
    private static final String PIN_WOOD = "pin_wood";
    private static final String CUTTER = "cutter";
    private static final String PIECE = "piece_";
    private static final String BOOK = "book_open";

    /**
     * Where the dough lies (scene x, z), the height of the board under it, how wide it is (a lump 6 px across, rolled out to a
     * sheet of 12, all the flour between the pin at the back and the board's front) and how thick: a lump, then the sheet.
     */
    private static final float DOUGH_X = 7.0F;
    private static final float DOUGH_Z = 7.0F;
    private static final float DOUGH_Y = 0.12F;
    private static final float LUMP = 6.0F;
    private static final float ROLLED_OUT = 1.0F;
    /** The outline of the dough rolled out all the way, as {@code ItemVoxels.rolled} draws it (the power of its rounded square). */
    private static final float SHEET_OUTLINE = 6.0F;
    private static final float LUMP_THICK = 1.5F;
    private static final float SHEET_THICK = 0.6F;
    /** An item lying flat is drawn at scale 1 with the square of its texture this many pixels across (no icon to build from). */
    private static final float ITEM_SQUARE = 16.0F;

    /** The pin's node lies at this z; moves are from there. Aside at the back, turned straight (the block has it askew). */
    private static final float PIN_Z = 9.27F;
    private static final float PIN_X = 0.65F;
    private static final float PIN_BACK = 5.23F;
    /** As far to the front as the pin is pushed: its middle on the sheet's front edge. */
    private static final float PIN_FRONT = DOUGH_Z - LUMP * (1.0F + ROLLED_OUT) / 2.0F - PIN_Z;
    private static final float PIN_STRAIGHT = 22.5F;
    /** The height it is followed at, and how fast it follows the hand. */
    private static final float PIN_HEIGHT = 1.5F;
    private static final float PIN_FOLLOW = 18.0F;
    /** Pixels the pin travels over the dough to roll it out all the way: about two passes there and back over the sheet. */
    private static final float ROLL_TRAVEL = 30.0F;
    /** A sound and some flour every this many pixels rolled. */
    private static final float ROLL_STEP = 3.5F;
    private static final float ASIDE_TIME = 0.3F;

    /**
     * The flat cutter: its node lies at (11, 5) with the cutter cornerwise. While the board is worked it lies in the front corner
     * (13.2, 2.8), turned as the block has it; it is lifted while the pin is in the hand, which passes under it. In the hand it is
     * turned square to the places it is pressed at.
     */
    private static final Vector3f CUTTER_HOME = new Vector3f(11.0F, 0.0F, 5.0F);
    private static final Vector3f CUTTER_ASIDE = new Vector3f(2.2F, 0.0F, -2.2F);
    private static final float SQUARE = 45.0F;
    private static final float LIFTED = 4.0F;
    private static final float LIFT_TIME = 0.12F;
    /** The cutter in the hand: how high it is carried, how deep it goes in a press (through the dough), and the press's times. */
    private static final float CARRIED = 2.6F;
    private static final float PRESSED = 0.05F;
    private static final float DOWN = 0.06F;
    private static final float UP = 0.12F;
    private static final float CUTTER_FOLLOW = 22.0F;
    /** A short click takes a tool in the hand until the next click; a press held and let go puts it back. */
    private static final float CLICK = 0.25F;

    /** The places pressed, from the dough's middle: three by three, a little closer than the cutter's width, inside the sheet's corners. */
    private static final float CELL = 3.7F;
    private static final int CELLS = 9;
    /** Pieces a dough is cut into, up to one a place; one place stays free. */
    private static final int MOST_PRESSES = 8;
    /** A piece: its size and thickness (it stands out of the sheet it was cut from); it springs up this high, gone in this time. */
    private static final float PIECE_SIZE = 3.2F;
    private static final float PIECE_THICK = 1.0F;
    private static final float POP_HEIGHT = 3.0F;
    private static final float POP = 0.3F;
    /** The sheet is cut out round a piece's pixels this far, pixels: the cutter's wall. */
    private static final float CUT_WALL = 0.25F;
    /** Dough that comes from the inventory flies in for this long, this high. */
    private static final float FLIGHT = 0.3F;
    private static final float FLIGHT_ARC = 3.0F;
    private static final int FLOUR = 0xFFEDE3CC;

    private final RecipeBook book = new RecipeBook(new DoughShapingBook(this));
    private final UsableCache usable = new UsableCache();

    /** How far the dough on the board is rolled out, 0 to 1, which dough that is, and the travel since the last sound. */
    private float rolled;
    private ItemStack rolledDough = ItemStack.EMPTY;
    private float sinceStep;
    /** The dough's icon as it is drawn (null: drawn as its item), and what lies there. */
    private ItemVoxels.Icon doughIcon;
    private ItemStack shown = ItemStack.EMPTY;
    /** The pin: in the hand, held by a click (until the next one), since when, where it is now (z from its node), how high. */
    private boolean pinInHand;
    private boolean pinByClick;
    private float pinSince;
    private float pinZ;
    private float pinY;
    /** The cutter: in the hand, just taken (the click that took it ends next), where it is, a press under way. */
    private boolean cutterInHand;
    private boolean cutterJustTaken;
    /**
     * Whether the cutter's stroke is kept going after a click (a held stroke ends on the next press), and whether the button of that
     * press is still down: its coming up ends the stroke kept again, which is no press.
     */
    private boolean cutterHeld;
    private boolean awaitRelease;
    private float cutterSince;
    private final Vector3f cutterAt = new Vector3f();
    private float pressing = -1.0F;
    /** Places pressed into this sheet (bit a place), the shape and the pieces they make, how many presses it takes. */
    private int pressed;
    private ResourceLocation shape;
    private ItemStack pieces = ItemStack.EMPTY;
    private ItemVoxels.Icon pieceIcon;
    private int presses;
    /** The place each piece shown was pressed at. */
    private final int[] pieceCell = new int[MOST_PRESSES];
    private boolean liftedForPin;
    private float time;
    /** What lay on the board a tick ago; dough the station itself brought flies in from the player. */
    private ItemStack last = ItemStack.EMPTY;
    private boolean bringing;
    private float popped = -1.0F;

    DoughShapingBehavior(StationView view) {
    }

    @Override
    public void onSceneReady(StationView view) {
        view.setInventoryFilter(stack -> usable.test(stack, it -> DoughShapingStation.takes(view.level(), it)));
        view.node(BOOK).ifPresent(node -> node.setPainter(book));
    }

    @Override
    public void onOpen(StationView view) {
        usable.clear();
        reset(view);
        last = dough(view).copy();
        show(view, last);
        // The cook clears the board: the pin aside to the back, the cutter into the front corner.
        view.node(PIN_WOOD).ifPresent(wood -> wood.rotateTo(0.0F, PIN_STRAIGHT, 0.0F, ASIDE_TIME));
        pinZ = PIN_BACK;
        pinY = 0.0F;
        view.node(PIN).ifPresent(pin -> pin.moveTo(PIN_X, 0.0F, PIN_BACK, ASIDE_TIME));
        view.node(CUTTER).ifPresent(cutter -> cutter.moveTo(CUTTER_ASIDE.x, CUTTER_ASIDE.y, CUTTER_ASIDE.z, ASIDE_TIME));
        book.opened(view);
        // Dough in the hand that opened the board is meant for it: it goes where a click would lay it.
        LocalPlayer player = Minecraft.getInstance().player;
        MenuAccess menu = view.menu();
        if (player != null && menu != null && view.openedByUse() && dough(view).isEmpty()
                && DoughShapingStation.takes(view.level(), player.getMainHandItem())) {
            bringing = true;
            menu.quickMoveFromInventory(player.getInventory().selected);
        }
    }

    @Override
    public void onClose(StationView view) {
        finishNow(view);
        book.shut(view);
        reset(view);
        view.node(PIN_WOOD).ifPresent(wood -> wood.rotateTo(0.0F, 0.0F, 0.0F, ASIDE_TIME));
        view.node(PIN).ifPresent(pin -> pin.moveTo(0.0F, 0.0F, 0.0F, ASIDE_TIME));
        view.node(CUTTER).ifPresent(cutter -> {
            cutter.moveTo(0.0F, 0.0F, 0.0F, ASIDE_TIME);
            cutter.rotateTo(0.0F, 0.0F, 0.0F, ASIDE_TIME);
        });
    }

    /** Nothing in the hand, nothing cut, the dough a lump. */
    private void reset(StationView view) {
        pinInHand = false;
        pinByClick = false;
        cutterInHand = false;
        cutterJustTaken = false;
        cutterHeld = false;
        awaitRelease = false;
        pressing = -1.0F;
        liftedForPin = false;
        bringing = false;
        popped = -1.0F;
        rolled = 0.0F;
        rolledDough = ItemStack.EMPTY;
        clearCuts(view);
        view.node(DOUGH).ifPresent(node -> node.moveTo(0.0F, 0.0F, 0.0F, 0.0F));
    }

    /** No place pressed in the sheet. */
    private void clearCuts(StationView view) {
        pressed = 0;
        shape = null;
        pieces = ItemStack.EMPTY;
        pieceIcon = null;
        presses = 0;
        for (int i = 0; i < MOST_PRESSES; i++) {
            view.node(PIECE + i).ifPresent(piece -> piece.setVisible(false));
        }
    }

    /** What lies on the board. */
    ItemStack dough(StationView view) {
        MenuAccess menu = view.menu();
        return menu != null ? menu.handle().getSlot(DoughShapingStation.INPUT_SLOT).getItem() : view.state().getItem(DoughShapingStation.INPUT_REF);
    }

    /** Dough the station brought flies in from the player; another dough than the one rolled out is a lump again. */
    @Override
    public void tick(StationView view) {
        if (popped >= 0.0F) {
            // The cut sheet stays until its pieces are off the board; what changed on it is seen then.
            return;
        }
        ItemStack now = dough(view);
        if (!now.isEmpty() && (last.isEmpty() || !ItemStack.isSameItemSameComponents(now, last)) && bringing) {
            bringing = false;
            flyIn(view);
        }
        boolean redraw = false;
        if (rolled > 0.0F && !ItemStack.isSameItemSameComponents(now, rolledDough)) {
            rolled = 0.0F;
            rolledDough = ItemStack.EMPTY;
            redraw = true;
        }
        if (pressed != 0 && !ItemStack.isSameItemSameComponents(now, rolledDough)) {
            clearCuts(view);
            redraw = true;
        }
        if (redraw || now.isEmpty() != last.isEmpty() || !ItemStack.isSameItemSameComponents(now, last)) {
            show(view, now);
        }
        last = now.copy();
    }

    /** Shows what lies on the board, a lump or as far rolled out as it is; nothing when nothing lies there. */
    private void show(StationView view, ItemStack lying) {
        shown = lying.copyWithCount(1);
        doughIcon = lying.isEmpty() ? null : ItemVoxels.icon(lying).orElse(null);
        view.node(DOUGH).ifPresent(node -> {
            if (lying.isEmpty()) {
                node.setVisible(false);
                return;
            }
            if (doughIcon == null) {
                KitchenMotions.showItem(node, lying.getItem(), LUMP, 0xFFFFFFFF);
                node.rotateTo(-90.0F, 0.0F, 0.0F, 0.0F);
            } else {
                node.setTint(0xFFFFFFFF);
                node.rotateTo(0.0F, 0.0F, 0.0F, 0.0F);
                node.scaleTo(1.0F, 0.0F);
                node.setVisible(true);
            }
            redraw(view);
        });
    }

    /**
     * The dough at the size and thickness it has now, with the pieces pressed so far cut out of it: laid down it is its item lying
     * flat, and the picture spreads into a sheet as it is rolled ({@link ItemVoxels#rolled}). An item drawn as a block lies as its
     * item, only grown.
     */
    private void redraw(StationView view) {
        view.node(DOUGH).ifPresent(node -> {
            if (shown.isEmpty()) {
                return;
            }
            if (doughIcon == null) {
                node.scaleTo(sheet() / ITEM_SQUARE, 0.0F);
                return;
            }
            float size = sheet();
            int across = Math.max(doughIcon.width(), doughIcon.height());
            float pixel = size / across;
            node.setShape(ItemVoxels.rolled(doughIcon, size, thick(), rolled, pressed == 0 || pieceIcon == null ? null
                    : (column, row) -> cutAt((across / 2.0F - column - 0.5F) * pixel, (across / 2.0F - row - 0.5F) * pixel) ? 1 : 0),
                    doughIcon.sprite());
        });
    }

    /** Whether the sheet's point {@code x, z} (from the dough's middle) lies in a piece pressed out of it, or on the cutter's wall. */
    private boolean cutAt(float x, float z) {
        float piecePixel = pieceIcon.pixel(PIECE_SIZE);
        for (int i = 0; i < CELLS; i++) {
            if ((pressed & 1 << i) == 0) {
                continue;
            }
            float px = x - cellX(i);
            float pz = z - cellZ(i);
            for (float dx = -CUT_WALL; dx <= CUT_WALL; dx += CUT_WALL) {
                for (float dz = -CUT_WALL; dz <= CUT_WALL; dz += CUT_WALL) {
                    int column = Mth.floor(pieceIcon.width() / 2.0F - (px + dx) / piecePixel);
                    int row = Mth.floor(pieceIcon.height() / 2.0F - (pz + dz) / piecePixel);
                    if (pieceIcon.solid(column, row)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** How wide the dough is now, pixels. */
    private float sheet() {
        return LUMP * (1.0F + ROLLED_OUT * rolled);
    }

    /** How thick the dough is now: the lump thins as it is rolled out. */
    private float thick() {
        return LUMP_THICK + (SHEET_THICK - LUMP_THICK) * rolled;
    }

    private void flyIn(StationView view) {
        Optional<Vector3f> from = FromPlayer.point(view, 2.0F, 0, 1);
        view.node(DOUGH).ifPresent(node -> from.ifPresent(start -> {
            Vector3fc base = node.definition().transform().pos();
            node.moveTo(start.x - base.x(), start.y - base.y(), start.z - base.z(), 0.0F);
            node.hopTo(0.0F, 0.0F, 0.0F, FLIGHT_ARC, FLIGHT);
        }));
    }

    /**
     * A shape picked in the book: its dough is laid on the board from the inventory when another or none lies there (the other
     * goes back first). Rolling and cutting are the cook's.
     */
    void shape(StationView view, ResourceLocation id) {
        MenuAccess menu = view.menu();
        LocalPlayer player = Minecraft.getInstance().player;
        if (menu == null || player == null) {
            return;
        }
        DoughShapingStation.Shape wanted = DoughShapingStation.shapes(view.level()).stream().filter(it -> it.id().equals(id)).findFirst()
                .orElse(null);
        if (wanted == null || wanted.dough().test(dough(view))) {
            return;
        }
        int from = find(player.getInventory(), wanted.dough());
        if (from < 0) {
            refuse(view);
            return;
        }
        if (!dough(view).isEmpty()) {
            // The other dough goes back to the inventory, as a shift-click on it sends it.
            menu.click(DoughShapingStation.INPUT_SLOT, 0, ClickType.QUICK_MOVE);
        }
        bringing = true;
        menu.quickMoveFromInventory(from);
    }

    /** The first inventory slot holding a shape's dough, the hotbar first; -1 when there is none. */
    private static int find(Inventory inventory, Ingredient dough) {
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
            if (!inventory.getItem(i).isEmpty() && dough.test(inventory.getItem(i))) {
                return i;
            }
        }
        return -1;
    }

    /** Nothing to cut, the dough not rolled out, no room for the pieces: the cutter only taps. */
    private void refuse(StationView view) {
        view.node(CUTTER).ifPresent(cutter -> cutter.shake(0.3F, 0.2F));
        view.playSound(SoundEvents.WOOL_HIT, CUTTER, 0.4F, 0.7F);
    }

    // ---- The pin -------------------------------------------------------------------------------------------------------------

    private void takePin(StationView view) {
        pinInHand = true;
        pinByClick = false;
        pinSince = time;
        view.playSound(SoundEvents.WOOD_HIT, PIN, 0.2F, 1.5F);
    }

    /** The pin let go: back aside to the back of the board. */
    private void putPinDown(StationView view) {
        pinInHand = false;
        pinByClick = false;
        pinZ = PIN_BACK;
        pinY = 0.0F;
        view.node(PIN).ifPresent(pin -> pin.moveTo(PIN_X, 0.0F, PIN_BACK, ASIDE_TIME));
    }

    /**
     * The pin follows the hand to and fro, along the board only. Over the dough it rides on it, and the way it goes over it rolls
     * the dough out.
     */
    private void movePin(StationView view, float dt) {
        Optional<Vector3f> cursor = view.cursorOn(PIN_HEIGHT);
        if (cursor.isEmpty()) {
            return;
        }
        float want = Mth.clamp(cursor.get().z - PIN_Z, PIN_FRONT, PIN_BACK);
        float follow = 1.0F - (float) Math.exp(-dt * PIN_FOLLOW);
        float before = pinZ;
        pinZ += (want - pinZ) * follow;
        float middle = PIN_Z + pinZ;
        float half = sheet() / 2.0F + 0.5F;
        boolean onDough = !dough(view).isEmpty() && Math.abs(middle - DOUGH_Z) < half;
        pinY += ((onDough ? DOUGH_Y + thick() : 0.0F) - pinY) * follow;
        view.node(PIN).ifPresent(pin -> pin.moveTo(PIN_X, pinY, pinZ, 0.0F));
        if (!onDough || rolled >= 1.0F || pressed != 0) {
            return;
        }
        float moved = Math.abs(pinZ - before);
        ItemStack lying = dough(view);
        if (!ItemStack.isSameItemSameComponents(lying, rolledDough)) {
            rolledDough = lying.copyWithCount(1);
            rolled = 0.0F;
        }
        rolled = Math.min(1.0F, rolled + moved / ROLL_TRAVEL);
        redraw(view);
        sinceStep += moved;
        if (sinceStep >= ROLL_STEP || rolled >= 1.0F) {
            sinceStep = 0.0F;
            view.playSound(SoundEvents.WOOD_STEP, PIN, 0.25F, 1.2F + 0.2F * view.level().getRandom().nextFloat());
            view.spawnParticles(DiegesisParticles.DUST, new Vector3f(DOUGH_X, 0.6F, middle), new Vector3f(0.0F, 1.2F, 0.0F), 3.0F, 2,
                    FLOUR);
        }
    }

    // ---- The cutter ----------------------------------------------------------------------------------------------------------

    private void takeCutter(StationView view) {
        cutterInHand = true;
        cutterJustTaken = true;
        cutterHeld = false;
        awaitRelease = false;
        cutterSince = time;
        cutterAt.set(CUTTER_ASIDE.x, CARRIED, CUTTER_ASIDE.z);
        view.node(CUTTER).ifPresent(cutter -> {
            cutter.moveTo(cutterAt.x, cutterAt.y, cutterAt.z, LIFT_TIME);
            cutter.rotateTo(0.0F, SQUARE, 0.0F, LIFT_TIME);
        });
        view.playSound(SoundEvents.CHAIN_HIT, CUTTER, 0.2F, 1.6F);
    }

    /** The cutter laid back into its corner, turned as the block has it. */
    private void putCutterDown(StationView view) {
        cutterInHand = false;
        cutterJustTaken = false;
        cutterHeld = false;
        pressing = -1.0F;
        view.node(CUTTER).ifPresent(cutter -> {
            cutter.hopTo(CUTTER_ASIDE.x, CUTTER_ASIDE.y, CUTTER_ASIDE.z, 1.2F, ASIDE_TIME);
            cutter.rotateTo(0.0F, 0.0F, 0.0F, ASIDE_TIME);
        });
    }

    private void moveCutter(StationView view, float dt) {
        if (pressing >= 0.0F) {
            return;
        }
        Optional<Vector3f> cursor = view.cursorOn(CARRIED);
        if (cursor.isEmpty()) {
            return;
        }
        float follow = 1.0F - (float) Math.exp(-dt * CUTTER_FOLLOW);
        cutterAt.x += (cursor.get().x - CUTTER_HOME.x - cutterAt.x) * follow;
        cutterAt.z += (cursor.get().z - CUTTER_HOME.z - cutterAt.z) * follow;
        cutterAt.y = CARRIED;
        view.node(CUTTER).ifPresent(cutter -> cutter.moveTo(cutterAt.x, cutterAt.y, cutterAt.z, 0.0F));
    }

    /** The place under the cursor on the sheet: the free one nearest to it; -1 when none is free, -2 when the cursor is off the sheet. */
    private int placeUnderCursor(StationView view) {
        Optional<Vector3f> cursor = view.cursorOn(DOUGH_Y + thick());
        if (cursor.isEmpty() || dough(view).isEmpty()) {
            return -2;
        }
        float x = cursor.get().x - DOUGH_X;
        float z = cursor.get().z - DOUGH_Z;
        // On the dough only: inside its outline as it is drawn.
        float half = sheet() / 2.0F;
        if (Math.pow(Math.abs(x) / half, SHEET_OUTLINE) + Math.pow(Math.abs(z) / half, SHEET_OUTLINE) > 1.0) {
            return -2;
        }
        int best = -1;
        float nearest = Float.MAX_VALUE;
        for (int i = 0; i < CELLS; i++) {
            if ((pressed & 1 << i) != 0) {
                continue;
            }
            float dx = cellX(i) - x;
            float dz = cellZ(i) - z;
            float distance = dx * dx + dz * dz;
            if (distance < nearest) {
                nearest = distance;
                best = i;
            }
        }
        return best;
    }

    private static float cellX(int cell) {
        return (cell % 3 - 1) * CELL;
    }

    private static float cellZ(int cell) {
        return (cell / 3 - 1) * CELL;
    }

    /**
     * A click with the cutter in the hand. Over the sheet it is pressed in at the free place nearest the cursor (the dough must be
     * rolled out, and a shape must fit it): the piece's shape is cut out of the sheet and the piece lies in it. Elsewhere the cutter
     * is put back.
     *
     * @return whether the cutter stays in the hand
     */
    private boolean press(StationView view) {
        int place = placeUnderCursor(view);
        if (place == -2) {
            putCutterDown(view);
            return false;
        }
        if (place < 0 || rolled < 1.0F || !readyToCut(view)) {
            refuse(view);
            return true;
        }
        int index = Integer.bitCount(pressed);
        pressed |= 1 << place;
        pieceCell[index] = place;
        float x = DOUGH_X + cellX(place);
        float z = DOUGH_Z + cellZ(place);
        cutterAt.set(x - CUTTER_HOME.x, CARRIED, z - CUTTER_HOME.z);
        pressing = 0.0F;
        view.node(CUTTER).ifPresent(cutter -> cutter.moveTo(cutterAt.x, PRESSED, cutterAt.z, DOWN));
        view.node(PIECE + index).ifPresent(piece -> showPiece(piece, place));
        redraw(view);
        if (index + 1 >= presses) {
            take(view, view.isShiftDown());
            return false;
        }
        return true;
    }

    /** A piece lying where it was pressed out, thicker than the sheet round it. */
    private void showPiece(NodeView piece, int place) {
        if (pieceIcon != null) {
            piece.setTint(0xFFFFFFFF);
            piece.setShape(ItemVoxels.slab(pieceIcon, PIECE_SIZE, PIECE_THICK, null), pieceIcon.sprite());
            piece.rotateTo(0.0F, 0.0F, 0.0F, 0.0F);
            piece.scaleTo(1.0F, 0.0F);
            piece.setVisible(true);
        } else {
            KitchenMotions.showItem(piece, pieces.getItem(), PIECE_SIZE, 0xFFFFFFFF);
            piece.rotateTo(-90.0F, 0.0F, 0.0F, 0.0F);
        }
        piece.moveTo(cellX(place), 0.0F, cellZ(place), 0.0F);
    }

    /** The shape of this sheet: chosen at its first press, the book's page when it fits the dough, else the dough's first shape. */
    private boolean readyToCut(StationView view) {
        if (pressed != 0 && shape != null) {
            return true;
        }
        List<DoughShapingStation.Shape> fitting = DoughShapingStation.shapesOf(view.level(), dough(view));
        if (fitting.isEmpty()) {
            return false;
        }
        Object picked = book.pickedKey();
        DoughShapingStation.Shape chosen = fitting.stream().filter(it -> it.id().equals(picked)).findFirst().orElse(fitting.get(0));
        MenuAccess menu = view.menu();
        if (menu == null || DoughShapingStation.landing(menu.handle(), chosen.pieces(), true) < 0) {
            return false;
        }
        shape = chosen.id();
        pieces = chosen.pieces();
        pieceIcon = ItemVoxels.icon(pieces).orElse(null);
        presses = Math.max(1, Math.min(MOST_PRESSES, pieces.getCount()));
        return true;
    }

    /**
     * The last press is in: the pieces go to the inventory by the menu's own clicks and spring up out of the sheet, the cutter goes
     * back to its corner, and once the pieces are off the board the next dough of the stack is a lump again.
     */
    private void take(StationView view, boolean everything) {
        MenuAccess menu = view.menu();
        boolean taken = false;
        if (menu != null && shape != null) {
            if (!everything && !menu.handle().getCarried().isEmpty()) {
                view.putAwayCarried();
            }
            taken = DoughShapingStation.cut(view.level(), menu.handle(), shape, everything, new DoughShapingStation.Clicks() {
                @Override
                public void button(int id) {
                    menu.pressButton(id);
                }

                @Override
                public void click(int slot, int button, ClickType type) {
                    menu.click(slot, button, type);
                }
            }) >= 0;
        }
        // The sheet is cut: nothing more is pressed into it or taken from it.
        shape = null;
        if (cutterInHand) {
            cutterInHand = false;
            cutterJustTaken = false;
            cutterHeld = false;
            pressing = -1.0F;
            view.node(CUTTER).ifPresent(cutter -> {
                cutter.hopTo(CUTTER_ASIDE.x, CUTTER_ASIDE.y, CUTTER_ASIDE.z, 2.0F, ASIDE_TIME);
                cutter.rotateTo(0.0F, 0.0F, 0.0F, ASIDE_TIME);
            });
        }
        if (!taken) {
            rolled = 0.0F;
            rolledDough = ItemStack.EMPTY;
            clearCuts(view);
            redraw(view);
            refuse(view);
            return;
        }
        popped = 0.0F;
        for (int i = 0; i < MOST_PRESSES; i++) {
            int cell = pieceCell[i];
            view.node(PIECE + i).ifPresent(piece -> {
                piece.hopTo(cellX(cell), POP_HEIGHT, cellZ(cell), 1.0F, POP);
                piece.scaleTo(0.0F, POP);
            });
        }
        view.playSound(SoundEvents.ITEM_PICKUP, INPUT, 0.2F, 1.4F + 0.3F * view.level().getRandom().nextFloat());
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, false);
        }
    }

    /** Leaving with pieces already pressed: they are taken now, so the cut does not go with the menu. */
    private void finishNow(StationView view) {
        if (pressed != 0 && shape != null && !dough(view).isEmpty()) {
            take(view, false);
        }
    }

    @Override
    public void frame(StationView view, float dt) {
        time += dt;
        book.frame(view, dt);
        // The pin's box is its own node (it stays straight); the wood shows that the cursor is on it.
        boolean onPin = pinInHand || view.node(PIN).map(NodeView::isHovered).orElse(false);
        view.node(PIN_WOOD).ifPresent(wood -> wood.setOutlined(onPin && !cutterInHand));
        if (pinInHand) {
            movePin(view, dt);
        }
        // The cutter lies in the pin's way: lifted while the pin is in the hand, which passes under it.
        if (pinInHand != liftedForPin) {
            liftedForPin = pinInHand;
            if (!cutterInHand) {
                float up = pinInHand ? LIFTED : 0.0F;
                view.node(CUTTER).ifPresent(cutter -> cutter.moveTo(CUTTER_ASIDE.x, CUTTER_ASIDE.y + up, CUTTER_ASIDE.z, LIFT_TIME));
            }
        }
        if (cutterInHand) {
            moveCutter(view, dt);
        }
        if (pressing >= 0.0F) {
            pressing += dt;
            if (pressing >= DOWN && pressing - dt < DOWN) {
                // In: a soft thud and a puff of flour, then the cutter comes up out of the dough.
                view.playSound(SoundEvents.WOOL_PLACE, INPUT, 0.4F, 1.4F + 0.2F * view.level().getRandom().nextFloat());
                view.spawnParticles(DiegesisParticles.DUST, new Vector3f(cutterAt.x + CUTTER_HOME.x, 0.8F, cutterAt.z + CUTTER_HOME.z),
                        new Vector3f(0.0F, 1.2F, 0.0F), 1.5F, 3, FLOUR);
                view.node(CUTTER).ifPresent(cutter -> cutter.moveTo(cutterAt.x, CARRIED, cutterAt.z, UP));
            }
            if (pressing >= DOWN + UP) {
                pressing = -1.0F;
            }
        }
        if (popped >= 0.0F) {
            popped += dt;
            if (popped >= POP) {
                // The pieces are off the board: the next dough lies there as a lump, or nothing when the last one was cut.
                popped = -1.0F;
                clearCuts(view);
                rolled = 0.0F;
                rolledDough = ItemStack.EMPTY;
                show(view, dough(view));
            }
        }
    }

    @Override
    public void onEvent(StationView view, SceneEvent event) {
        if (event instanceof SceneEvent.Stroke stroke) {
            if (PIN.equals(stroke.node())) {
                pinStroke(view, stroke.phase());
            } else if (CUTTER.equals(stroke.node())) {
                cutterStroke(view, stroke.phase());
            }
        } else if (event instanceof SceneEvent.Click click && BOOK.equals(click.node())) {
            book.click(view, click.button());
        }
    }

    /** A press on the pin takes it; held, it rolls until let go; a short click keeps it in the hand until the next click. */
    private void pinStroke(StationView view, SceneEvent.Stroke.Phase phase) {
        switch (phase) {
            case START -> {
                if (!pinInHand) {
                    takePin(view);
                }
            }
            case END -> {
                if (!pinInHand) {
                    return;
                }
                if (!pinByClick && time - pinSince < CLICK) {
                    pinByClick = true;
                    view.holdStroke();
                } else {
                    putPinDown(view);
                }
            }
            default -> {
            }
        }
    }

    /**
     * A click on the cutter takes it in the hand until it is put back; each click after it presses it into the sheet, a click off the
     * sheet puts it back. Pressed and dragged, it is let go where the press ends: on the sheet that is a press, and it stays in the
     * hand.
     */
    private void cutterStroke(StationView view, SceneEvent.Stroke.Phase phase) {
        switch (phase) {
            case START -> {
                if (!cutterInHand) {
                    takeCutter(view);
                }
            }
            case END -> {
                if (!cutterInHand) {
                    return;
                }
                if (awaitRelease) {
                    // The button that pressed comes up: the cutter stays in the hand for the next click.
                    awaitRelease = false;
                    view.holdStroke();
                    return;
                }
                boolean byPress = cutterHeld;
                boolean keep = cutterJustTaken && time - cutterSince < CLICK || press(view);
                cutterJustTaken = false;
                cutterHeld = keep && cutterInHand;
                if (cutterHeld) {
                    // A held stroke ends on the next press; the stroke kept now ends again as that button comes up.
                    awaitRelease = byPress;
                    view.holdStroke();
                } else {
                    awaitRelease = false;
                }
            }
            default -> {
            }
        }
    }

    /** The book takes its click with a stack in the hand too; a stack on the cursor goes back before a tool is taken. */
    @Override
    public boolean onItemClick(StationView view, String node, ItemStack stack, int button, boolean shift) {
        if (BOOK.equals(node)) {
            book.click(view, button);
            return true;
        }
        if (PIN.equals(node) || CUTTER.equals(node)) {
            view.putAwayCarried();
            return true;
        }
        return false;
    }

    /** The wheel over the open book turns its pages. */
    @Override
    public boolean onScroll(StationView view, String node, double amount) {
        return BOOK.equals(node) && book.scroll(amount);
    }

    /** Keys go to the book first: its search while it is typed, its page keys. A key that leaves takes the pieces already pressed. */
    @Override
    public boolean onKey(StationView view, int keyCode, int scanCode, int modifiers) {
        if (book.key(view, keyCode, modifiers)) {
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || Minecraft.getInstance().options.keyInventory.matches(keyCode, scanCode)) {
            finishNow(view);
        }
        return false;
    }

    @Override
    public boolean onChar(StationView view, char character, int modifiers) {
        return book.typed(view, character);
    }
}
