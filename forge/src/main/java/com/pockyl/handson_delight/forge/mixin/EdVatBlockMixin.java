package com.pockyl.handson_delight.forge.mixin;

import com.vomiter.extradelight.common.complex.workstations.vat.VatBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.pockyl.handson_delight.platform.Platform;
import com.pockyl.handson_delight.station.KitchenEdVat;

/**
 * Broken, Extra Delight's vat drops its servings and the lid set aside, as it drops everything else in it. A player without this mod,
 * who cannot see a lid set aside, gets it into the hand as they use the vat.
 */
@Pseudo
@Mixin(value = VatBlock.class, remap = false)
abstract class EdVatBlockMixin {
    @Inject(method = "use", at = @At("HEAD"), remap = true)
    private void handson$handOverLid(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit,
            CallbackInfoReturnable<InteractionResult> cir) {
        if (player instanceof ServerPlayer cook && !Platform.INSTANCE.hasThisMod(cook)
                && level.getBlockEntity(pos) instanceof KitchenEdVat vat && !vat.handson$lidAside().isEmpty()) {
            ItemStack lid = vat.handson$lidAside().copy();
            vat.handson$setLidAside(ItemStack.EMPTY);
            if (!player.getInventory().add(lid)) {
                player.drop(lid, false);
            }
        }
    }

    @Inject(method = "onRemove", at = @At("HEAD"), remap = true)
    private void handson$spill(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving, CallbackInfo ci) {
        if (state.is(newState.getBlock()) || !(level.getBlockEntity(pos) instanceof KitchenEdVat vat)) {
            return;
        }
        for (ItemStack kept : new ItemStack[] {vat.handson$servings(), vat.handson$lidAside()}) {
            if (!kept.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), kept.copy());
            }
        }
        vat.handson$setServings(ItemStack.EMPTY);
        vat.handson$setLidAside(ItemStack.EMPTY);
    }
}
