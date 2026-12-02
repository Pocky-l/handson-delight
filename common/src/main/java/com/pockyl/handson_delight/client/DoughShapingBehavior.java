package com.pockyl.handson_delight.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Extra Delight's dough shaping board worked by hand. The board is its block: flour on the counter, the rolling pin lying across
 * it, two cutters in front. Coming to it the cook clears the board: the pin goes aside to the back, one cutter into the front
 * corner, the spare one off the board to the cook (it is back on leaving). The dough lies in the flour: laid there from the hand
 * that opened the board, by a click, or by the shape picked. A shape picked in the book (the board's list of shapes) is made as
 * a baker makes it: the pin rolls the dough out wide over the board (the cutter is lifted out of its way), the cutter is
 * pressed into the sheet piece by piece, and the pieces spring up
 * and go to the inventory, never onto the cursor. One dough a pick, all the dough on the board with Shift. The pin clicked rolls
 * the dough out by itself; a cutter clicked cuts the shape the book is open at again. Picks during a cut are made after it.
 * Without the dough of a shape, or without room for its pieces, the cutter only taps. Everything is the block's own menu: its slot,
 * its buttons, its result, clicked as its screen would.
 */
final class DoughShapingBehavior implements StationBehavior {
    private static final String INPUT = DoughShapingStation.INPUT;
    /**
     * The dough as it is seen. The slot itself draws nothing: its box stays the lump's, so the sheet rolled out over the board
     * does not take the clicks meant for the cutter beside it.
     */
    private static final String DOUGH = "dough";
    private static final String PIN = "pin";
    /** The pin itself, which the block has lying askew: turned straight while the board is worked. */
    private static final String PIN_WOOD = "pin_wood";
    private static final String CUTTER = "cutter";
    /** The block's second cutter, standing on its edge there: in the way of the dough, so the cook takes it off the board. */
    private static final String CUTTER_SPARE = "cutter_leaning";
    private static final String PIECE = "piece_";
    private static final String BOOK = "book_open";

    /**
     * Where the dough lies (scene x, z) and how much wider it is rolled out: from a lump 4 px across to a sheet of 12, all the
     * flour between the pin at the back and the board's front. A smaller sheet read as dough hardly rolled at all.
     */
    private static final float DOUGH_X = 7.0F;
    private static final float DOUGH_Z = 7.0F;
    private static final float LUMP = 4.0F;
    private static final float ROLLED_OUT = 2.0F;
    /** An item lying flat is drawn at scale 1 with the square of its texture this many pixels across. */
    private static final float ITEM_SQUARE = 16.0F;
    /**
     * The pin, as moves from where the block has it: aside at the back of the board while the cook works, turned straight along
     * the board's back (the block has it lying askew); on the middle of the dough; from there to the end of a pass.
     */
    private static final Vector3f PIN_ASIDE = new Vector3f(0.65F, 0.0F, 5.23F);
    private static final float PIN_STRAIGHT = 22.5F;
    private static final Vector3f PIN_ON_DOUGH = new Vector3f(DOUGH_X - 7.35F, 0.8F, DOUGH_Z - 9.27F);
    private static final Vector3f PIN_REACH = new Vector3f(0.0F, 0.0F, 4.2F);
    /** An even number: the last pass ends at the back, where the pin lies, clear of the cutter coming to the sheet. */
    private static final int PASSES = 2;
    private static final float PIN_TIME = 0.3F;
    /**
     * The flat cutter while the board is worked, as moves from where the block has it (11, 5): into the front corner, cornerwise
     * as the block has it (seen from the front, all four walls of a cutter lying so show); lifted there while the pin rolls,
     * which passes under it; to over the dough, how far from the dough's middle each press lands, and how high it is carried
     * and pressed in.
     */
    private static final Vector3f CUTTER_ASIDE = new Vector3f(2.2F, 0.0F, -2.2F);
    private static final float LIFTED = 4.6F;
    private static final float LIFT_TIME = 0.12F;
    private static final Vector3f CUTTER_TO_DOUGH = new Vector3f(DOUGH_X - 11.0F, 0.0F, DOUGH_Z - 5.0F);
    private static final float SPOT = 2.8F;
    private static final float CARRIED = 2.6F;
    private static final float PRESSED = 0.3F;
    /** The spare cutter shrinks to this on its way off the board. */
    private static final float SPARE_SMALL = 0.5F;
    /** A cut, seconds: the cutter comes over, each press (down, then on to the next place), the way back. */
    private static final float COME = 0.14F;
    private static final float PRESS = 0.13F;
    private static final float DOWN = 0.05F;
    private static final float BACK = 0.16F;
    /** One dough is cut with a press a piece, up to this many: more pieces come two and more a press. */
    private static final int MOST_PRESSES = 4;
    /** The pieces lie where they were cut, this big, then spring up this high and are gone in this time. */
    private static final float PIECE_SIZE = 3.2F;
    private static final float POP_HEIGHT = 3.0F;
    private static final float POP = 0.3F;
    /** Dough that comes from the inventory flies in for this long, this high. */
    private static final float FLIGHT = 0.3F;
    private static final float FLIGHT_ARC = 3.0F;
    /** Picks of the same shape kept during a cut, to be made after it. */
    private static final int MOST_QUEUED = 8;
    /** How long a pick waits for its dough to come from the inventory before it is given up, seconds. */
    private static final float LONGEST_WAIT = 1.0F;
    private static final int FLOUR = 0xFFEDE3CC;

    private final RecipeBook book = new RecipeBook(new DoughShapingBook(this));
    private final UsableCache usable = new UsableCache();

    /** What happens later in the work under way, each at its second on {@link #clock}. */
    private record Cue(float at, Runnable run) {
    }

    private final List<Cue> cues = new ArrayList<>();
    private float clock;
    /** The work under way: none, the dough still flying in, the pin rolling, the cutter cutting. */
    private boolean busy;
    private float startIn = -1.0F;
    private KitchenMotions.Roll roll;
    private boolean cut;
    /** The shape being made (null: the pin only rolls), whether of all the dough, whether its pieces were taken. */
    private ResourceLocation shape;
    private boolean all;
    private boolean sent;
    private int queued;
    private ResourceLocation nextShape;
    private boolean nextAll;
    /** How far the dough on the board is rolled out, 0 to 1, and which dough that is. */
    private float rolled;
    private ItemStack rolledDough = ItemStack.EMPTY;
    /** What lay on the board a tick ago; dough the station itself brought flies in from the player. */
    private ItemStack last = ItemStack.EMPTY;
    private boolean bringing;
    private float waited;
    private float popped = -1.0F;
    /** Seconds until the spare cutter, on its way to the cook, is out of sight; negative: it is not on its way. */
    private float spareGoes = -1.0F;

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
        // The cook takes the pin aside: the middle of the board is for the dough.
        view.node(PIN_WOOD).ifPresent(wood -> wood.rotateTo(0.0F, PIN_STRAIGHT, 0.0F, PIN_TIME));
        view.node(PIN).ifPresent(pin -> pin.moveTo(PIN_ASIDE.x, PIN_ASIDE.y, PIN_ASIDE.z, PIN_TIME));
        // And the cutters out of the dough's way: one into the front corner, the spare one off the board to the cook.
        view.node(CUTTER).ifPresent(cutter -> cutter.moveTo(CUTTER_ASIDE.x, CUTTER_ASIDE.y, CUTTER_ASIDE.z, PIN_TIME));
        view.node(CUTTER_SPARE).ifPresent(spare -> {
            Vector3fc base = spare.definition().transform().pos();
            Vector3f away = FromPlayer.point(view, base.y(), 0, 1).map(to -> to.sub(base.x(), base.y(), base.z())).orElse(null);
            if (away == null) {
                spare.setVisible(false);
                return;
            }
            spare.setVisible(true);
            spare.hopTo(away.x, away.y, away.z, 2.0F, PIN_TIME);
            spare.scaleTo(SPARE_SMALL, PIN_TIME);
            spareGoes = PIN_TIME;
        });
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
        view.node(PIN_WOOD).ifPresent(wood -> wood.rotateTo(0.0F, 0.0F, 0.0F, PIN_TIME));
        view.node(PIN).ifPresent(pin -> pin.moveTo(0.0F, 0.0F, 0.0F, PIN_TIME));
        view.node(CUTTER).ifPresent(cutter -> cutter.moveTo(0.0F, 0.0F, 0.0F, PIN_TIME));
        spareGoes = -1.0F;
        view.node(CUTTER_SPARE).ifPresent(spare -> {
            spare.setVisible(true);
            spare.scaleTo(1.0F, PIN_TIME);
            spare.moveTo(0.0F, 0.0F, 0.0F, PIN_TIME);
        });
    }

    /** Nothing under way, every part where it lies. */
    private void reset(StationView view) {
        cues.clear();
        busy = false;
        cut = false;
        startIn = -1.0F;
        queued = 0;
        nextShape = null;
        shape = null;
        bringing = false;
        popped = -1.0F;
        rolled = 0.0F;
        rolledDough = ItemStack.EMPTY;
        if (roll != null) {
            roll.stop();
            roll = null;
        }
        view.node(DOUGH).ifPresent(node -> node.moveTo(0.0F, 0.0F, 0.0F, 0.0F));
        size(view, 0.0F);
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
        ItemStack now = dough(view);
        if (!now.isEmpty() && (last.isEmpty() || !ItemStack.isSameItemSameComponents(now, last)) && bringing) {
            bringing = false;
            flyIn(view);
        }
        if (rolled > 0.0F && roll == null && !cut && !ItemStack.isSameItemSameComponents(now, rolledDough)) {
            rolled = 0.0F;
            size(view, 0.12F);
        }
        if (now.isEmpty() != last.isEmpty() || !ItemStack.isSameItemSameComponents(now, last)) {
            show(view, now);
        }
        last = now.copy();
    }

    /**
     * Shows what lies on the board, a lump or as far rolled out as it is; nothing when nothing lies there. The item lies flat
     * in the flour.
     */
    private void show(StationView view, ItemStack lying) {
        view.node(DOUGH).ifPresent(node -> {
            if (lying.isEmpty()) {
                node.setVisible(false);
                return;
            }
            KitchenMotions.showItem(node, lying.getItem(), LUMP, 0xFFFFFFFF);
            node.rotateTo(-90.0F, 0.0F, 0.0F, 0.0F);
            size(view, 0.0F);
        });
    }

    /** The dough at the size it has now, a lump or as far rolled out as it is, reached in {@code seconds}. */
    private void size(StationView view, float seconds) {
        view.node(DOUGH).ifPresent(node -> node.scaleTo(LUMP * (1.0F + ROLLED_OUT * rolled) / ITEM_SQUARE, seconds));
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
     * A shape picked in the book, or asked again by a click on a cutter: one dough of it is rolled out and cut, or all the dough
     * on the board; its dough is laid from the inventory first when another or none lies there.
     */
    void shape(StationView view, ResourceLocation id, boolean everything) {
        MenuAccess menu = view.menu();
        LocalPlayer player = Minecraft.getInstance().player;
        if (menu == null || player == null) {
            return;
        }
        if (busy) {
            if (!everything && !all && nextShape == null && id.equals(shape)) {
                queued = Math.min(MOST_QUEUED, queued + 1);
            } else {
                nextShape = id;
                nextAll = everything;
            }
            return;
        }
        DoughShapingStation.Shape wanted = DoughShapingStation.shapes(view.level()).stream().filter(it -> it.id().equals(id)).findFirst()
                .orElse(null);
        if (wanted == null) {
            return;
        }
        AbstractContainerMenu handle = menu.handle();
        boolean lies = wanted.dough().test(dough(view));
        int from = lies ? -1 : find(player.getInventory(), wanted.dough());
        if (!lies && from < 0 || DoughShapingStation.landing(handle, wanted.pieces(), !everything) < 0) {
            refuse(view);
            return;
        }
        shape = id;
        all = everything;
        busy = true;
        if (from >= 0) {
            if (!dough(view).isEmpty()) {
                // The other dough goes back to the inventory, as a shift-click on it sends it.
                menu.click(DoughShapingStation.INPUT_SLOT, 0, ClickType.QUICK_MOVE);
            }
            bringing = true;
            menu.quickMoveFromInventory(from);
            startIn = FLIGHT;
            waited = 0.0F;
        } else {
            work(view);
        }
    }

    /** The pin clicked: it rolls the dough out, nothing more. */
    private void rollOnly(StationView view) {
        if (busy) {
            return;
        }
        if (dough(view).isEmpty() || rolled >= 1.0F) {
            view.node(PIN).ifPresent(pin -> pin.shake(0.25F, 0.2F));
            view.playSound(SoundEvents.WOOD_HIT, PIN, 0.2F, 1.3F);
            return;
        }
        shape = null;
        busy = true;
        work(view);
    }

    /** A cutter clicked: the shape the book is open at, once more. */
    private void cutAgain(StationView view) {
        if (book.pickedKey() instanceof ResourceLocation id) {
            shape(view, id, view.isShiftDown());
        } else {
            refuse(view);
        }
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

    /** No dough for this shape, or no room for its pieces: the cutter only taps the counter. */
    private void refuse(StationView view) {
        view.node(CUTTER).ifPresent(cutter -> cutter.shake(0.3F, 0.2F));
        view.playSound(SoundEvents.WOOL_HIT, CUTTER, 0.4F, 0.7F);
    }

    /** The dough lies on the board: it is rolled out unless it is already, then cut. */
    private void work(StationView view) {
        ItemStack lying = dough(view);
        if (lying.isEmpty()) {
            done(view);
            return;
        }
        if (rolled >= 1.0F && ItemStack.isSameItemSameComponents(lying, rolledDough)) {
            cut(view);
            return;
        }
        rolledDough = lying.copyWithCount(1);
        NodeView pin = view.node(PIN).orElse(null);
        if (pin == null) {
            rolled = 1.0F;
            cut(view);
            return;
        }
        // The pin comes all the way to the board's front: the cutter is lifted, and the pin passes under it.
        view.node(CUTTER).ifPresent(cutter -> cutter.moveTo(CUTTER_ASIDE.x, LIFTED, CUTTER_ASIDE.z, LIFT_TIME));
        roll = new KitchenMotions.Roll(pin, PIN_ASIDE, PIN_ON_DOUGH, PIN_REACH, PASSES, share -> {
            rolled = share;
            size(view, 0.0F);
        }, () -> {
            view.playSound(SoundEvents.WOOD_STEP, PIN, 0.3F, 1.2F + 0.2F * view.level().getRandom().nextFloat());
            view.spawnParticles(DiegesisParticles.DUST, new Vector3f(DOUGH_X, 0.6F, DOUGH_Z), new Vector3f(0.0F, 1.5F, 0.0F), 3.0F, 4, FLOUR);
        });
    }

    /** The dough is rolled out: the cutter comes over it, is pressed in piece by piece and goes back; the pieces are taken at the last press. */
    private void cut(StationView view) {
        if (shape == null) {
            view.node(CUTTER).ifPresent(cutter -> cutter.moveTo(CUTTER_ASIDE.x, CUTTER_ASIDE.y, CUTTER_ASIDE.z, LIFT_TIME));
            done(view);
            return;
        }
        ItemStack pieces = DoughShapingStation.shapesOf(view.level(), dough(view)).stream().filter(it -> it.id().equals(shape))
                .map(DoughShapingStation.Shape::pieces).findFirst().orElse(ItemStack.EMPTY);
        NodeView cutter = view.node(CUTTER).orElse(null);
        if (pieces.isEmpty() || cutter == null) {
            if (cutter != null) {
                refuse(view);
            }
            done(view);
            return;
        }
        cut = true;
        sent = false;
        clock = 0.0F;
        cues.clear();
        int presses = Math.max(1, Math.min(MOST_PRESSES, pieces.getCount()));
        for (int i = 0; i < MOST_PRESSES; i++) {
            int index = i;
            view.node(PIECE + i).ifPresent(piece -> {
                KitchenMotions.showItem(piece, pieces.getItem(), PIECE_SIZE, 0xFFFFFFFF);
                piece.setVisible(false);
                Vector3f spot = spot(index, presses);
                piece.moveTo(spot.x, 0.0F, spot.z, 0.0F);
                // Lying in the flour where it was cut.
                piece.rotateTo(-90.0F, 0.0F, 0.0F, 0.0F);
            });
        }
        Vector3f first = over(0, presses);
        cutter.hopTo(first.x, CARRIED, first.z, 1.2F, COME);
        for (int i = 0; i < presses; i++) {
            int index = i;
            float at = COME + i * PRESS;
            boolean lastPress = i == presses - 1;
            cues.add(new Cue(at, () -> {
                Vector3f here = over(index, presses);
                cutter.moveTo(here.x, PRESSED, here.z, DOWN);
            }));
            cues.add(new Cue(at + DOWN, () -> {
                Vector3f here = over(index, presses);
                view.playSound(SoundEvents.WOOL_PLACE, INPUT, 0.4F, 1.4F + 0.2F * view.level().getRandom().nextFloat());
                view.spawnParticles(DiegesisParticles.DUST, new Vector3f(11.0F + here.x, 0.6F, 5.0F + here.z), new Vector3f(0.0F, 1.2F, 0.0F),
                        1.5F, 2, FLOUR);
                view.node(PIECE + index).ifPresent(piece -> piece.setVisible(true));
                if (lastPress) {
                    take(view);
                    cutter.hopTo(CUTTER_ASIDE.x, CUTTER_ASIDE.y, CUTTER_ASIDE.z, 1.6F, BACK);
                } else {
                    Vector3f next = over(index + 1, presses);
                    cutter.hopTo(next.x, CARRIED, next.z, 0.4F, PRESS - DOWN);
                }
            }));
        }
        cues.add(new Cue(COME + presses * PRESS + BACK, () -> done(view)));
    }

    /** Where press {@code index} of {@code presses} lands, from the middle of the dough: one in the middle, more round it. */
    private static Vector3f spot(int index, int presses) {
        if (presses == 1) {
            return new Vector3f();
        }
        if (presses == 2) {
            return new Vector3f(index == 0 ? SPOT : -SPOT, 0.0F, 0.0F);
        }
        // Along the back from the screen's left, then along the front.
        return new Vector3f(index % 2 == 0 ? SPOT : -SPOT, 0.0F, index < 2 ? SPOT : -SPOT);
    }

    /** The cutter over press {@code index}, as a move from where the block has it. */
    private static Vector3f over(int index, int presses) {
        return spot(index, presses).add(CUTTER_TO_DOUGH);
    }

    /**
     * The last press is in: the pieces go to the inventory by the menu's own clicks and spring up off the board. Sent only now,
     * so the dough is seen under the cutter all the cut long.
     */
    private void take(StationView view) {
        sent = true;
        MenuAccess menu = view.menu();
        boolean taken = false;
        if (menu != null && shape != null) {
            if (!all && !menu.handle().getCarried().isEmpty()) {
                view.putAwayCarried();
            }
            taken = DoughShapingStation.cut(view.level(), menu.handle(), shape, all, new DoughShapingStation.Clicks() {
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
        // The next dough of the stack is a lump again.
        rolled = 0.0F;
        rolledDough = ItemStack.EMPTY;
        size(view, 0.1F);
        if (!taken) {
            for (int i = 0; i < MOST_PRESSES; i++) {
                view.node(PIECE + i).ifPresent(piece -> piece.setVisible(false));
            }
            refuse(view);
            queued = 0;
            return;
        }
        popped = 0.0F;
        for (int i = 0; i < MOST_PRESSES; i++) {
            view.node(PIECE + i).ifPresent(piece -> {
                piece.hopTo(0.0F, POP_HEIGHT, 0.0F, 1.0F, POP);
                piece.scaleTo(0.0F, POP);
            });
        }
        view.playSound(SoundEvents.ITEM_PICKUP, INPUT, 0.2F, 1.4F + 0.3F * view.level().getRandom().nextFloat());
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, false);
        }
    }

    /** The work is over: what was picked meanwhile is made next. */
    private void done(StationView view) {
        busy = false;
        cut = false;
        cues.clear();
        if (queued > 0 && shape != null) {
            queued--;
            ResourceLocation again = shape;
            shape(view, again, false);
        } else if (nextShape != null) {
            ResourceLocation next = nextShape;
            boolean everything = nextAll;
            nextShape = null;
            queued = 0;
            shape(view, next, everything);
        } else {
            queued = 0;
        }
    }

    /** Leaving during a cut: the pieces are taken now, so the pick does not go with the menu. */
    private void finishNow(StationView view) {
        if (busy && shape != null && !sent && startIn < 0.0F && !dough(view).isEmpty()) {
            take(view);
        }
        startIn = -1.0F;
        nextShape = null;
        queued = 0;
    }

    @Override
    public void frame(StationView view, float dt) {
        book.frame(view, dt);
        // The pin's box is its own node (it stays straight); the wood shows that the cursor is on it.
        boolean onPin = view.node(PIN).map(NodeView::isHovered).orElse(false);
        view.node(PIN_WOOD).ifPresent(wood -> wood.setOutlined(onPin));
        if (spareGoes >= 0.0F) {
            spareGoes -= dt;
            if (spareGoes < 0.0F) {
                view.node(CUTTER_SPARE).ifPresent(spare -> spare.setVisible(false));
            }
        }
        if (startIn >= 0.0F) {
            startIn -= dt;
            waited += dt;
            if (startIn < 0.0F && dough(view).isEmpty() && waited < LONGEST_WAIT) {
                // The server has not laid the dough yet.
                startIn = 0.0F;
            } else if (startIn < 0.0F) {
                bringing = false;
                sent = false;
                work(view);
            }
        }
        if (roll != null) {
            boolean wasRolled = rolled >= 1.0F;
            if (!roll.frame(view, dt)) {
                roll = null;
            }
            if (!wasRolled && rolled >= 1.0F && busy && !cut) {
                // Rolled out: the cutter comes while the pin is still on its way back.
                sent = false;
                cut(view);
            }
        }
        if (cut) {
            clock += dt;
            while (!cues.isEmpty() && cues.get(0).at() <= clock) {
                cues.remove(0).run().run();
            }
        }
        if (popped >= 0.0F) {
            popped += dt;
            if (popped >= POP) {
                popped = -1.0F;
                for (int i = 0; i < MOST_PRESSES; i++) {
                    view.node(PIECE + i).ifPresent(piece -> piece.setVisible(false));
                }
            }
        }
    }

    @Override
    public void onEvent(StationView view, SceneEvent event) {
        if (event instanceof SceneEvent.Click click) {
            clicked(view, click.node(), click.button());
        }
    }

    /** The book, the pin and the cutters take their click with a stack in the hand too. */
    @Override
    public boolean onItemClick(StationView view, String node, ItemStack stack, int button, boolean shift) {
        return clicked(view, node, button);
    }

    private boolean clicked(StationView view, String node, int button) {
        if (BOOK.equals(node)) {
            book.click(view, button);
            return true;
        }
        if (PIN.equals(node)) {
            rollOnly(view);
            return true;
        }
        if (CUTTER.equals(node)) {
            cutAgain(view);
            return true;
        }
        return false;
    }

    /** The wheel over the open book turns its pages. */
    @Override
    public boolean onScroll(StationView view, String node, double amount) {
        return BOOK.equals(node) && book.scroll(amount);
    }

    /** Keys go to the book first: its search while it is typed, its page keys. A key that leaves finishes the cut under way. */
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
