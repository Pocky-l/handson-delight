package com.pockyl.handson_delight.neoforge;

import com.mojang.logging.LogUtils;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;

import de.cadentem.quality_food.config.ServerConfig;
import de.cadentem.quality_food.util.QualityUtils;
import de.cadentem.quality_food.util.Utils;

import java.nio.file.Files;
import java.util.List;

/**
 * Quality Food gives a dish the quality of its ingredients where a menu hands it over: in the result slot of the cooking pot and of the
 * crafting table. The stations have no menus, so they ask for it here. Frying in a skillet it does not know at all: there the food keeps its
 * quality as it does on a campfire or a stove. Its classes are no API: when one of them has changed, dishes go without quality.
 */
final class QualityFood {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String MOD_ID = "quality_food";
    private static final boolean LOADED = ModList.get().isLoaded(MOD_ID);
    /**
     * Whether it looks after what is taken at a station itself, as its build for 1.20.1 does: a pot keeps one quality for each serving, and
     * asking for it twice would use up the next one's.
     */
    private static final boolean KNOWS_STATIONS = LOADED && Files.exists(ModList.get().getModFileById(MOD_ID).getFile()
            .findResource("de", "cadentem", "quality_food", "mixin", "diegesis", "StationSlotMixin.class"));
    private static boolean changed;

    private QualityFood() {
    }

    static void served(BlockEntity pot, ItemStack serving, Player player) {
        if (!KNOWS_STATIONS) {
            ask(() -> Utils.useQuality(pot, serving, player));
        }
    }

    static void fried(ItemStack dish, ItemStack raw) {
        ask(() -> QualityUtils.applyQuality(dish, QualityUtils.getQuality(raw)));
    }

    static void crafted(ItemStack dish, RecipeHolder<?> craft, List<ItemStack> layers, Player player) {
        ask(() -> {
            if (!ServerConfig.isNoQualityRecipe(craft, player.registryAccess())) {
                QualityUtils.applyQuality(dish, layers, player, player.registryAccess());
            }
        });
    }

    private static void ask(Runnable question) {
        if (!LOADED || changed) {
            return;
        }
        try {
            question.run();
        } catch (LinkageError e) {
            changed = true;
            LOGGER.warn("Quality Food is not the one this version knows: dishes made at the stations get no quality", e);
        }
    }
}
