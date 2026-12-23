package com.pockyl.handson_delight.forge;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;

import com.pockyl.handson_delight.client.ClientPlatform;

/** Forge's baked models choose their GUI model themselves (separate transforms) while they apply the transform. */
public final class ForgeClientPlatform implements ClientPlatform {
    @Override
    public BakedModel guiModel(BakedModel model, PoseStack poseStack) {
        return model.applyTransform(ItemDisplayContext.GUI, poseStack, false);
    }

    @Override
    public BakedModel model(ResourceLocation id) {
        ModelManager models = Minecraft.getInstance().getModelManager();
        BakedModel model = models.getModel(id);
        return model == models.getMissingModel() ? null : model;
    }

    @Override
    public int fluidColor(Fluid fluid) {
        int tint = IClientFluidTypeExtensions.of(fluid).getTintColor();
        // A fluid that is not tinted draws its texture as it is: its colour is then the texture's, which the caller reads itself.
        return tint == 0xFFFFFFFF ? 0 : tint;
    }

    @Override
    public ResourceLocation fluidTexture(Fluid fluid) {
        return IClientFluidTypeExtensions.of(fluid).getStillTexture();
    }
}
