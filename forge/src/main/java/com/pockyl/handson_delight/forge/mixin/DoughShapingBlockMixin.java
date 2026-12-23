package com.pockyl.handson_delight.forge.mixin;

import com.vomiter.extradelight.common.complex.workstations.doughshaping.DoughShapingBlock;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The dough shaping board opens its menu with vanilla's packet instead of Forge's own, which the station does not hear: it would
 * give way to the menu's screen. The menu reads no extra data, so a client without the station opens the same screen as before.
 */
@Pseudo
@Mixin(value = DoughShapingBlock.class, remap = false)
abstract class DoughShapingBlockMixin {
    @Redirect(method = "use", remap = true, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraftforge/network/NetworkHooks;openScreen(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/MenuProvider;)V"))
    private void handson$openPlainly(ServerPlayer player, MenuProvider provider) {
        player.openMenu(provider);
    }
}
