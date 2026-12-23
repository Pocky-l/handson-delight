package com.pockyl.handson_delight.forge.mixin;

import com.axedgaming.endersdelight.block.entity.EndstoneStoveBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.pockyl.handson_delight.HandsOnDelight;
import com.pockyl.handson_delight.station.Grill;
import com.pockyl.handson_delight.station.StoveCooking;
import com.pockyl.handson_delight.station.StoveTop;

/**
 * Ender's Delight's endstone stove is a stove station: its block entity is a copy of an older Farmer's Delight stove of its own, six
 * places at the same offsets, campfire recipes, the same saved keys. The grill state lives in it as in Farmer's Delight's
 * ({@code StoveBlockEntityMixin}). It throws done food through Farmer's Delight's {@code ItemUtils}, so its own code cooks a piece the
 * station grilled through and the station lays it back. Put out it does not tick at all: nothing grills, and every move of the
 * cook's resets the place it empties or lays on.
 */
@Pseudo
@Mixin(value = EndstoneStoveBlockEntity.class, remap = false)
abstract class EndstoneStoveMixin implements StoveTop {
    @Unique
    private static final String HANDSON$GRILL = HandsOnDelight.MOD_ID + ":grill";
    /** Its own key for the cooking times of the six places, as Farmer's Delight's. */
    @Unique
    private static final String HANDSON$TOTAL_TIMES = "CookingTotalTimes";
    @Unique
    private static final String HANDSON$COOK =
            "Lcom/axedgaming/endersdelight/block/entity/EndstoneStoveBlockEntity;cookAndOutputItems()V";

    @Shadow
    @Final
    private ItemStackHandler inventory;

    /** The ticks cooked of each slot. */
    @Shadow
    @Final
    private int[] cookingTimes;

    /** The ticks each slot takes. */
    @Shadow
    @Final
    private int[] cookingTimesTotal;

    @Shadow
    public abstract boolean isStoveBlockedAbove();

    @Unique
    private final Grill handson$grill = new Grill();

    @Unique
    private final boolean[] handson$cookingNow = new boolean[Grill.PLACES];

    @Override
    public Grill handson$grill() {
        return handson$grill;
    }

    @Override
    public int[] handson$progress() {
        return cookingTimes;
    }

    @Override
    public int[] handson$times() {
        return cookingTimesTotal;
    }

    @Override
    public boolean[] handson$cookingNow() {
        return handson$cookingNow;
    }

    @Override
    public ItemStack handson$item(int slot) {
        return slot >= 0 && slot < inventory.getSlots() ? inventory.getStackInSlot(slot) : ItemStack.EMPTY;
    }

    @Override
    public void handson$setItem(int slot, ItemStack stack) {
        if (slot >= 0 && slot < inventory.getSlots()) {
            inventory.setStackInSlot(slot, stack);
        }
    }

    @Override
    public int handson$slots() {
        return inventory.getSlots();
    }

    @Override
    public boolean handson$covered() {
        return isStoveBlockedAbove();
    }

    /** The pieces laid by hand grill before its own count runs, which is held at nothing for them. */
    @Inject(method = "cookingTick", at = @At("HEAD"))
    private static void handson$grillByHand(Level level, BlockPos pos, BlockState state, EndstoneStoveBlockEntity stove,
            CallbackInfo callback) {
        StoveCooking.tick(stove);
    }

    /** It cooks what is due on the grill: the pieces the station finished come back to it, cooked by its own code. */
    @Inject(method = "cookingTick", at = @At(value = "INVOKE", target = HANDSON$COOK))
    private static void handson$beforeCooking(Level level, BlockPos pos, BlockState state, EndstoneStoveBlockEntity stove,
            CallbackInfo callback) {
        StoveCooking.beforeFarmersDelightCooks(stove);
    }

    @Inject(method = "cookingTick", at = @At(value = "INVOKE", target = HANDSON$COOK, shift = At.Shift.AFTER))
    private static void handson$afterCooking(Level level, BlockPos pos, BlockState state, EndstoneStoveBlockEntity stove,
            CallbackInfo callback) {
        StoveCooking.afterFarmersDelightCooks(stove);
    }

    /** Food put on with its own right click is its to cook. */
    @Inject(method = "addItem", at = @At("HEAD"))
    private void handson$itsOwnWay(ItemStack stack, CampfireCookingRecipe recipe, int slot, CallbackInfoReturnable<Boolean> callback) {
        if (slot >= 0 && slot < Grill.PLACES && handson$item(slot).isEmpty()) {
            handson$grill.farmersDelightsWay(slot);
        }
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"), remap = true)
    private void handson$saveGrill(CompoundTag tag, CallbackInfo callback) {
        CompoundTag grill = new CompoundTag();
        handson$grill.save(grill);
        if (!grill.isEmpty()) {
            tag.put(HANDSON$GRILL, grill);
            tag.putIntArray(HANDSON$TOTAL_TIMES, StoveCooking.savedTimes((EndstoneStoveBlockEntity) (Object) this));
        }
    }

    @Inject(method = "getUpdateTag", at = @At("RETURN"), remap = true)
    private void handson$sendGrill(CallbackInfoReturnable<CompoundTag> callback) {
        CompoundTag grill = new CompoundTag();
        handson$grill.save(grill);
        callback.getReturnValue().put(HANDSON$GRILL, grill);
    }

    @Inject(method = "load", at = @At("TAIL"), remap = true)
    private void handson$loadGrill(CompoundTag tag, CallbackInfo callback) {
        handson$grill.load(tag.getCompound(HANDSON$GRILL));
    }
}
