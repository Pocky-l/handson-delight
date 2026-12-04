package com.pockyl.handson_delight.mixin;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vectorwing.farmersdelight.common.block.entity.CuttingBoardBlockEntity;
import vectorwing.farmersdelight.common.crafting.CuttingBoardRecipe;

import com.pockyl.handson_delight.HandsOnDelight;
import com.pockyl.handson_delight.platform.Platform;
import com.pockyl.handson_delight.station.CaughtDrops;
import com.pockyl.handson_delight.station.CuttingBoardStation;
import com.pockyl.handson_delight.station.KitchenBoard;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * The layers of a dish lie on the board for good: saved with it, sent to the clients in its update tag, cleared with it. The cuts
 * picked in the book are saved with it too, and the cut the station planned is the one Farmer's Delight makes. Also keeps the board
 * quiet while it cuts the rest of a batch: Farmer's Delight's sound plays once, not for every item.
 */
@Mixin(CuttingBoardBlockEntity.class)
abstract class CuttingBoardBlockEntityMixin implements KitchenBoard {
    @Unique
    private static final String LAYERS = HandsOnDelight.MOD_ID + ":layers";

    @Unique
    private static final String CUTS = HandsOnDelight.MOD_ID + ":cuts";

    /** Made when first asked for, so that it is there whenever the board loads. */
    @Unique
    private Map<ResourceLocation, ResourceLocation> handson$cuts;

    /**
     * The recipe the board's cut tries first, set by the station ({@link KitchenBoard#handson$cutWith}): on 1.21.1 Farmer's Delight
     * keeps its last recipe in the recipe manager's check, out of reach, and its {@code lastRecipeID} field is no longer read.
     */
    @Unique
    private ResourceLocation handson$cutFirst;

    @Unique
    private final NonNullList<ItemStack> handson$layers = NonNullList.withSize(CuttingBoardStation.MOST_LAYERS, ItemStack.EMPTY);

    @Unique
    private CuttingBoardBlockEntity handson$self() {
        return (CuttingBoardBlockEntity) (Object) this;
    }

    @Override
    public ItemStack handson$stored() {
        return Platform.INSTANCE.getItem(handson$self());
    }

    @Override
    public void handson$store(ItemStack stack) {
        Platform.INSTANCE.setItem(handson$self(), stack);
    }

    @Override
    public boolean handson$isCarving() {
        return handson$self().isItemCarvingBoard();
    }

    @Override
    public void handson$setCarving(boolean carving) {
        ((CuttingBoardBlockEntityAccessor) handson$self()).handson$writeCarving(carving);
    }

    @Override
    public int handson$maxStack() {
        return handson$self().getMaxStackSize();
    }

    @Override
    public boolean handson$carve(ItemStack tool) {
        return handson$self().carveToolOnBoard(tool);
    }

    @Override
    public boolean handson$cut(ItemStack tool, Player player) {
        return handson$self().processStoredItemUsingTool(tool, player);
    }

    @Override
    public Map<ResourceLocation, ResourceLocation> handson$cuts() {
        if (handson$cuts == null) {
            handson$cuts = new HashMap<>();
        }
        return handson$cuts;
    }

    @Override
    public void handson$cutsChanged() {
        handson$self().setChanged();
    }

    @Override
    public void handson$cutWith(ResourceLocation recipe) {
        handson$cutFirst = recipe;
    }

    /** The recipe set by the station is the one made while the item and the tool fit it; else Farmer's Delight's own lookup. */
    @Inject(method = "getMatchingRecipe", at = @At("HEAD"), cancellable = true, remap = false)
    @SuppressWarnings("unchecked")
    private void handson$cutAsPlanned(ItemStack tool, Player player, CallbackInfoReturnable<Optional<RecipeHolder<CuttingBoardRecipe>>> callback) {
        Level level = handson$self().getLevel();
        RecipeHolder<?> first = handson$cutFirst == null || level == null ? null : level.getRecipeManager().byKey(handson$cutFirst).orElse(null);
        if (first != null && first.value() instanceof CuttingBoardRecipe recipe && !recipe.getIngredients().isEmpty()
                && recipe.getIngredients().get(0).test(handson$self().getStoredItem()) && recipe.getTool().test(tool)) {
            callback.setReturnValue(Optional.of((RecipeHolder<CuttingBoardRecipe>) first));
        }
    }

    @Override
    public BlockEntity handson$blockEntity() {
        return handson$self();
    }

    @Override
    public NonNullList<ItemStack> handson$layers() {
        return handson$layers;
    }

    @Override
    public void handson$layersChanged() {
        BlockEntity self = (BlockEntity) (Object) this;
        self.setChanged();
        if (self.getLevel() != null) {
            self.getLevel().sendBlockUpdated(self.getBlockPos(), self.getBlockState(), self.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void handson$saveLayers(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo callback) {
        if (handson$layers.stream().anyMatch(stack -> !stack.isEmpty())) {
            tag.put(LAYERS, ContainerHelper.saveAllItems(new CompoundTag(), handson$layers, registries));
        }
        if (!handson$cuts().isEmpty()) {
            CompoundTag cuts = new CompoundTag();
            handson$cuts().forEach((item, recipe) -> cuts.putString(item.toString(), recipe.toString()));
            tag.put(CUTS, cuts);
        }
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void handson$loadLayers(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo callback) {
        handson$layers.clear();
        if (tag.contains(LAYERS)) {
            ContainerHelper.loadAllItems(tag.getCompound(LAYERS), handson$layers, registries);
        }
        handson$cuts().clear();
        CompoundTag cuts = tag.getCompound(CUTS);
        for (String item : cuts.getAllKeys()) {
            ResourceLocation itemId = ResourceLocation.tryParse(item);
            ResourceLocation recipe = ResourceLocation.tryParse(cuts.getString(item));
            if (itemId != null && recipe != null) {
                handson$cuts().put(itemId, recipe);
            }
        }
    }

    @Inject(method = "clearContent", at = @At("TAIL"))
    private void handson$clearLayers(CallbackInfo callback) {
        handson$layers.clear();
    }

    @Inject(method = "playProcessingSound", at = @At("HEAD"), cancellable = true, remap = false)
    private void handson$oneSoundForABatch(SoundEvent sound, ItemStack tool, ItemStack item, CallbackInfo callback) {
        if (CaughtDrops.isQuiet()) {
            callback.cancel();
        }
    }
}
