package com.pockyl.handson_delight.fabric;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

import com.pockyl.handson_delight.HandsOnDelight;
import com.pockyl.handson_delight.MealMastery;
import com.pockyl.handson_delight.assembly.BoardDishes;

/** Fabric entry point, both sides. */
public final class HandsOnDelightFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        HandsOnDelight.init();
        PayloadTypeRegistry.playS2C().register(BoardDishes.Payload.TYPE, BoardDishes.Payload.CODEC);
        PayloadTypeRegistry.playS2C().register(BoardDishes.NoBoard.TYPE, BoardDishes.NoBoard.CODEC);
        ServerTickEvents.START_SERVER_TICK.register(server -> MealMastery.tick());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> MealMastery.clear());
    }
}
