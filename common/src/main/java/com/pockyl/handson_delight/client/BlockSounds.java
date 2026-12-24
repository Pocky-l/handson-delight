package com.pockyl.handson_delight.client;

import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import java.util.Optional;

/**
 * The block sounds the stations play. Minecraft 26.4 moved them from single {@link SoundEvents} fields into one collection
 * per block sound set: these keep the old names.
 */
public final class BlockSounds {
    public static final SoundEvent BAMBOO_HIT = get(SoundEvents.BAMBOO.hitSound());
    public static final SoundEvent BAMBOO_PLACE = get(SoundEvents.BAMBOO.placeSound());
    public static final SoundEvent CHAIN_HIT = get(SoundEvents.CHAIN.hitSound());
    public static final SoundEvent CHAIN_PLACE = get(SoundEvents.CHAIN.placeSound());
    public static final SoundEvent COPPER_HIT = get(SoundEvents.COPPER.hitSound());
    public static final SoundEvent COPPER_PLACE = get(SoundEvents.COPPER.placeSound());
    public static final SoundEvent COPPER_STEP = get(SoundEvents.COPPER.stepSound());
    public static final SoundEvent GLASS_BREAK = get(SoundEvents.GLASS.breakSound());
    public static final SoundEvent HONEY_BLOCK_HIT = get(SoundEvents.HONEY_BLOCK.hitSound());
    public static final SoundEvent HONEY_BLOCK_STEP = get(SoundEvents.HONEY_BLOCK.stepSound());
    public static final SoundEvent LANTERN_HIT = get(SoundEvents.LANTERN.hitSound());
    public static final SoundEvent LANTERN_PLACE = get(SoundEvents.LANTERN.placeSound());
    public static final SoundEvent LANTERN_STEP = get(SoundEvents.LANTERN.stepSound());
    public static final SoundEvent SAND_STEP = get(SoundEvents.SAND.stepSound());
    public static final SoundEvent STONE_HIT = get(SoundEvents.STONE.hitSound());
    public static final SoundEvent WOOD_BREAK = get(SoundEvents.WOOD.breakSound());
    public static final SoundEvent WOOD_HIT = get(SoundEvents.WOOD.hitSound());
    public static final SoundEvent WOOD_PLACE = get(SoundEvents.WOOD.placeSound());
    public static final SoundEvent WOOD_STEP = get(SoundEvents.WOOD.stepSound());
    public static final SoundEvent WOOL_STEP = get(SoundEvents.WOOL.stepSound());

    private BlockSounds() {
    }

    private static SoundEvent get(Optional<Holder<SoundEvent>> sound) {
        return sound.orElseThrow().value();
    }
}
