package com.pockyl.handson_delight.station;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;

import com.pockyl.diegesis.api.Diegesis;
import com.pockyl.diegesis.api.state.ControlSpec;
import com.pockyl.diegesis.api.state.SlotRef;
import com.pockyl.diegesis.api.state.SlotRules;
import com.pockyl.diegesis.api.state.StationSchema;
import com.pockyl.diegesis.api.state.TankSpec;
import com.pockyl.diegesis.api.station.StationType;
import com.pockyl.handson_delight.HandsOnDelight;
import com.pockyl.handson_delight.platform.Platform;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Brewin' and Chewin's keg as a station: its lid opens on the liquid and what ferments in it, buckets pour in at the opening, drinks
 * are drawn at the tap. It ferments as Brewin' and Chewin' ferments it, whoever is at it; the station only shows it and does by hand
 * what its menu did. Youkai's Feasts' fermentation tank ({@link #TANK_TYPE}) is the same station: eight things, one each, in water or
 * a juice under its own lid, its drinks dipped out at the opening, as it has no tap. Hearth and Harvest's keg ({@link #HEARTH_TYPE})
 * is the keg's station with two slots and a tank of its own for the drink; its cask ({@link #CASK_TYPE}) one with no liquid, its
 * lid its block's seal, what has aged given out sealed. Vintage Delight's fermenting jar ({@link #JAR_TYPE}) is one too: six
 * things and the bottle or bowl some recipes take, in the brine it always stands full of, under a lid the station keeps.
 */
public final class KegStation {
    public static final String MOD_ID = "brewinandchewin";
    public static final ResourceLocation ID = HandsOnDelight.id("keg");
    /** The keg stood on its end: the same station, its own scene. */
    public static final ResourceLocation STANDING_ID = HandsOnDelight.id("standing_keg");
    public static final String TANK_MOD_ID = "youkaisfeasts";
    public static final ResourceLocation TANK_ID = HandsOnDelight.id("youkai_tank");
    public static final String HEARTH_MOD_ID = "hearthandharvest";
    /** Hearth and Harvest's keg, on its own: eight of them stacked as a big keg keep its menu. */
    public static final ResourceLocation HEARTH_ID = HandsOnDelight.id("hearth_keg");
    /** Eight of Hearth and Harvest's kegs built into a big keg: one station, opened from any of its blocks. */
    public static final ResourceLocation BIG_KEG_ID = HandsOnDelight.id("hearth_big_keg");
    /** Hearth and Harvest's cask: four places for what ages, its lid its block's seal. */
    public static final ResourceLocation CASK_ID = HandsOnDelight.id("hearth_cask");
    public static final String VINTAGE_MOD_ID = "vintagedelight";
    /** Vintage Delight's fermenting jar (on 1.21.1 its rework Vintage Delight - KOTS, the same jar under the same id). */
    public static final ResourceLocation JAR_ID = HandsOnDelight.id("vintage_jar");
    /** The jar's six ingredient slots and, last, its container slot: a recipe's bottle or bowl goes in as its other things do. */
    public static final int JAR_INGREDIENTS = 7;
    /** Hearth and Harvest's keg has two slots, read in any order, each a stack. */
    public static final int HEARTH_INGREDIENTS = 2;
    /** The tank holds eight things, one in each slot, as its own container does. */
    public static final int TANK_INGREDIENTS = 8;

    public static final String INGREDIENTS = "ingredients";
    /** What fermented into an item (cheese, fudge) waits in the keg's output slot. */
    public static final String SERVED = "served";
    public static final String DRINK = "drink";
    public static final String PROGRESS = "progress";
    /** The keg's temperature, 1 (cold) to 5 (hot), and what the recipe in it wants, 0 for none. */
    public static final String TEMPERATURE = "temperature";
    public static final String WANTED = "wanted";
    /**
     * Whether the lid is off (1) or on (0). The cook takes it off and puts it back with a click on it ({@link #ACTION_LID}); only
     * with the lid off does anything go in at the top, and the keg ferments only with it on, as a brew is kept shut.
     */
    public static final String LID = "lid";
    /** A custom action: the lid is taken off or put back; data {@link #OPEN}. */
    public static final String ACTION_LID = "lid";
    public static final String OPEN = "open";
    public static final SlotRef SERVED_SLOT = SlotRef.of(SERVED, 0);

    /**
     * A custom action: the stack on the cursor is used at {@link #AT}: {@link #MOUTH} pours it in, {@link #TAP} fills it with the
     * drink. {@link #ALL}: the whole stack; {@link #FROM_INVENTORY}: the hand is empty, a container comes from the inventory;
     * {@link #FROM}: the stack in that inventory slot instead of the cursor's (Shift + click in the inventory).
     */
    public static final String ACTION_USE = "use";
    public static final String AT = "at";
    public static final String MOUTH = "mouth";
    public static final String TAP = "tap";
    public static final String ALL = "all";
    public static final String FROM_INVENTORY = "from_inventory";
    public static final String FROM = "from";
    /** A custom action: a recipe picked in the book; its ingredients go in from the inventory. Data: {@link #DISH}. */
    public static final String ACTION_FILL = "fill";
    public static final String DISH = "dish";
    /** What the logic tells the clients in the station's data: the liquid's id and how long fermenting still takes, in ticks. */
    public static final String FLUID = "fluid";
    public static final String LEFT = "left";
    /** In a poured or tapped effect, with {@link #FLUID}: how many millibuckets ran. */
    public static final String AMOUNT = "amount";
    /** In a tapped effect: how many containers were filled, one drink each whatever its size (a bucket is one). */
    public static final String COUNT = "count";
    /** In a poured or tapped effect: the container used, as it was before (a water bucket poured, a tankard filled). */
    public static final String VESSEL = "vessel";
    /** Played for everybody who sees it: something poured in at the opening, a drink drawn at the tap. */
    public static final ResourceLocation EFFECT_POURED = HandsOnDelight.id("poured");
    public static final ResourceLocation EFFECT_TAPPED = HandsOnDelight.id("tapped");

    public static final Supplier<Block> KEG = () -> BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(MOD_ID, "keg"));
    public static final Supplier<Block> TANK = () -> BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(TANK_MOD_ID, "fermentation_tank"));
    public static final Supplier<Block> HEARTH_KEG = () -> BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(HEARTH_MOD_ID, "keg"));
    public static final Supplier<Block> CASK = () -> BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(HEARTH_MOD_ID, "cask"));
    public static final Supplier<Block> JAR = () -> BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(VINTAGE_MOD_ID, "fermenting_jar"));

    public static final StationSchema SCHEMA = schema(KitchenKeg.INGREDIENTS, SlotRules.DEFAULT.kept());
    public static final StationSchema TANK_SCHEMA = schema(TANK_INGREDIENTS, SlotRules.DEFAULT.kept().maxStack(1));

    public static final StationType TYPE = type(ID, KEG, SCHEMA, state -> !isStanding(state));
    public static final StationType STANDING_TYPE = type(STANDING_ID, KEG, SCHEMA, KegStation::isStanding);
    public static final StationType TANK_TYPE = type(TANK_ID, TANK, TANK_SCHEMA, state -> true);
    public static final StationType HEARTH_TYPE = type(HEARTH_ID, HEARTH_KEG, schema(HEARTH_INGREDIENTS, SlotRules.DEFAULT.kept()),
            KegStation::isSingle);
    /**
     * The big keg: its station lives at the block low at the front on the right of a cook at its tap, so that the scene, turned to
     * the keg's facing, always has the whole keg in the same place (x and z 0..32 from that block); the other seven are hidden with it.
     */
    public static final StationType BIG_KEG_TYPE = Diegesis.station(BIG_KEG_ID)
            .block(HEARTH_KEG)
            .when(state -> !isSingle(state))
            .schema(schema(HEARTH_INGREDIENTS, SlotRules.DEFAULT.kept()))
            .logic(KegLogic::new)
            .orientation(StationType.Orientation.BLOCK)
            .anchor(KegStation::bigKegAnchor)
            .hidesBlocks(KegStation::bigKegRest)
            .openWhen(KegStation::opens)
            .idleLogic()
            .build();
    public static final StationType CASK_TYPE = type(CASK_ID, CASK, schema(KitchenKeg.INGREDIENTS, SlotRules.DEFAULT.kept()), state -> true);

    public static final StationType JAR_TYPE = type(JAR_ID, JAR, schema(JAR_INGREDIENTS, SlotRules.DEFAULT.kept()), state -> true);

    private KegStation() {
    }

    private static StationSchema schema(int ingredients, SlotRules rules) {
        return StationSchema.builder()
                .slots(INGREDIENTS, ingredients, rules)
                .slots(SERVED, 1, SlotRules.DEFAULT.kept().accepts(stack -> false))
                .tank(DRINK, TankSpec.of(100))
                .control(PROGRESS, ControlSpec.stepped(0.0F, 1.0F, 100, 0.0F).locked())
                .control(TEMPERATURE, ControlSpec.stepped(0.0F, 5.0F, 5, 3.0F).locked())
                .control(WANTED, ControlSpec.stepped(0.0F, 5.0F, 5, 0.0F).locked())
                .control(LID, ControlSpec.stepped(0.0F, 1.0F, 1, 0.0F).locked())
                .build();
    }

    /** The keg's block is hidden while somebody works at it: the scene shows it with its lid open. */
    private static StationType type(ResourceLocation id, Supplier<Block> block, StationSchema schema, Predicate<BlockState> when) {
        return Diegesis.station(id)
                .block(block)
                .when(when)
                .schema(schema)
                .logic(KegLogic::new)
                .orientation(StationType.Orientation.PLAYER)
                .openWhen(KegStation::opens)
                .hidesBlock()
                .idleLogic()
                .build();
    }

    public static void register() {
        if (Platform.INSTANCE.isLoaded(MOD_ID)) {
            Diegesis.register(TYPE);
            Diegesis.register(STANDING_TYPE);
        }
        if (Platform.INSTANCE.isLoaded(HEARTH_MOD_ID)) {
            Diegesis.register(HEARTH_TYPE);
            Diegesis.register(BIG_KEG_TYPE);
        }
    }

    /** From a big keg's controller (its lowest, most north-western block) to the block its station lives at, by its facing. */
    private static BlockPos frontRight(Direction facing) {
        return switch (facing) {
            case SOUTH -> new BlockPos(1, 0, 1);
            case EAST -> new BlockPos(1, 0, 0);
            case WEST -> new BlockPos(0, 0, 1);
            default -> BlockPos.ZERO;
        };
    }

    private static Direction facing(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (property.getName().equals("facing") && property instanceof net.minecraft.world.level.block.state.properties.DirectionProperty direction) {
                Direction value = state.getValue(direction);
                return value.getAxis().isHorizontal() ? value : Direction.NORTH;
            }
        }
        return Direction.NORTH;
    }

    private static BlockPos bigKegAnchor(BlockGetter level, BlockPos pos, BlockState state) {
        KitchenKeg keg = KitchenKeg.of(level.getBlockEntity(pos));
        return keg == null ? pos : keg.handson$home().offset(frontRight(facing(state)));
    }

    private static List<BlockPos> bigKegRest(BlockGetter level, BlockPos anchor) {
        BlockPos corner = anchor.subtract(frontRight(facing(level.getBlockState(anchor))));
        List<BlockPos> rest = new java.util.ArrayList<>();
        for (int dy = 0; dy <= 1; dy++) {
            for (int dx = 0; dx <= 1; dx++) {
                for (int dz = 0; dz <= 1; dz++) {
                    BlockPos cell = corner.offset(dx, dy, dz);
                    if (!cell.equals(anchor)) {
                        rest.add(cell);
                    }
                }
            }
        }
        return rest;
    }

    public static void registerCask() {
        if (Platform.INSTANCE.isLoaded(HEARTH_MOD_ID)) {
            Diegesis.register(CASK_TYPE);
        }
    }

    public static void registerJar() {
        if (Platform.INSTANCE.isLoaded(VINTAGE_MOD_ID)) {
            Diegesis.register(JAR_TYPE);
        }
    }

    public static void registerTank() {
        if (Platform.INSTANCE.isLoaded(TANK_MOD_ID)) {
            Diegesis.register(TANK_TYPE);
        }
    }

    /** Whether the keg stands on its end: Brewin' and Chewin's {@code vertical} property, read by name. */
    public static boolean isStanding(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (property.getName().equals("vertical") && property instanceof BooleanProperty vertical) {
                return state.getValue(vertical);
            }
        }
        return false;
    }

    /** Whether a Hearth and Harvest keg stands on its own: its {@code multiblock_part} property, read by name, is {@code none}. */
    public static boolean isSingle(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (property.getName().equals("multiblock_part")) {
                return "none".equals(valueName(state, property));
            }
        }
        return true;
    }

    private static <T extends Comparable<T>> String valueName(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }

    /**
     * Sneaking keeps the keg's own menu (the tank's: its contents tipped out); a container that fills or pours in the hand keeps its
     * quick use in the world.
     */
    private static boolean opens(Player player, BlockPos pos, BlockState state) {
        if (player.isSecondaryUseActive()) {
            return false;
        }
        KitchenKeg keg = KitchenKeg.of(player.level().getBlockEntity(pos));
        ItemStack held = player.getMainHandItem();
        // No keg of ours: a version of the addon its station does not fit, which keeps its own use.
        return keg != null && (!keg.handson$quickUse() || !keg.handson$canTap(held) && !keg.handson$canPour(held));
    }
}
