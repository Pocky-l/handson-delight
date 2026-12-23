package com.pockyl.handson_delight.forge.mixin;

import com.vomiter.extradelight.util.BottleFluidRegistry;
import com.vomiter.extradelight.common.complex.workstations.FancyTank;
import com.vomiter.extradelight.common.complex.workstations.mixingbowl.recipes.MixingBowlRecipe;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.items.IItemHandlerModifiable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

import com.pockyl.handson_delight.forge.EdTanks;
import com.pockyl.handson_delight.station.KitchenBowl;

import java.util.ArrayList;
import java.util.List;

/**
 * Extra Delight's mixing bowl as a {@link KitchenBowl}. Its places are read and set through its own item handler, so that it starts
 * its stirs over and finds its recipe as when its menu changes them; liquids go in and out of its own tank a bottle (250 mB) or a
 * container at a time, as its menu pours them, but the empty container goes back to the cook instead of dropping on the floor. An
 * egg is cracked and the last stir is made by its own code.
 */
@Pseudo
@Mixin(targets = "com.vomiter.extradelight.common.complex.workstations.mixingbowl.MixingBowlBlockEntity", remap = false)
abstract class MixingBowlMixin implements KitchenBowl {
    @Shadow
    private int stirs;

    @Shadow
    MixingBowlRecipe curRecipe;

    @Shadow
    public abstract IItemHandlerModifiable getItemHandler();

    @Shadow
    public abstract FancyTank getFluidTank();

    @Shadow
    public abstract InteractionResult mix(Player player, ItemStack utensil);

    @Shadow
    public abstract InteractionResult handleEgg(Player player, ItemStack stack);

    @Shadow
    public abstract void updateInventory();

    @Shadow
    private void dropContainers(IItemHandlerModifiable items, Player player) {
        throw new AssertionError();
    }

    @Shadow
    private void clearItems(int containers) {
        throw new AssertionError();
    }

    @Override
    public BlockEntity handson$blockEntity() {
        return (BlockEntity) (Object) this;
    }

    @Override
    public ItemStack handson$item(int slot) {
        return getItemHandler().getStackInSlot(slot);
    }

    @Override
    public void handson$setItem(int slot, ItemStack stack) {
        getItemHandler().setStackInSlot(slot, stack);
    }

    @Override
    public List<Liquid> handson$liquids() {
        List<Liquid> liquids = new ArrayList<>();
        for (FluidStack fluid : getFluidTank().getAsList()) {
            if (!fluid.isEmpty()) {
                liquids.add(new Liquid(BuiltInRegistries.FLUID.getKey(fluid.getFluid()), fluid.getAmount()));
            }
        }
        return liquids;
    }

    @Override
    public ItemStack handson$pour(ItemStack full, boolean simulate) {
        if (full.isEmpty()) {
            return null;
        }
        ItemStack one = full.copyWithCount(1);
        FancyTank tank = getFluidTank();
        FluidStack bottled = EdTanks.bottled(one);
        if (!bottled.isEmpty()) {
            FluidStack poured = new FluidStack(bottled, BOTTLE);
            if (tank.fill(poured, IFluidHandler.FluidAction.SIMULATE) != BOTTLE) {
                return null;
            }
            if (!simulate) {
                tank.fill(poured, IFluidHandler.FluidAction.EXECUTE);
            }
            return one.is(Items.POTION) ? new ItemStack(Items.GLASS_BOTTLE) : one.getCraftingRemainingItem().copyWithCount(1);
        }
        IFluidHandlerItem container = one.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);
        if (container == null) {
            return null;
        }
        FluidStack inside = container.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
        // The bowl takes a liquid whole or not at all.
        if (inside.isEmpty() || tank.fill(inside.copy(), IFluidHandler.FluidAction.SIMULATE) != inside.getAmount()) {
            return null;
        }
        // The container is a copy: it is emptied either way, the bowl filled only for real.
        FluidStack drained = container.drain(inside.getAmount(), IFluidHandler.FluidAction.EXECUTE);
        if (!simulate) {
            tank.fill(drained, IFluidHandler.FluidAction.EXECUTE);
        }
        return container.getContainer().copy();
    }

    @Override
    public Liquid handson$liquidOf(ItemStack full) {
        if (full.isEmpty()) {
            return null;
        }
        ItemStack one = full.copyWithCount(1);
        FluidStack bottled = EdTanks.bottled(one);
        if (!bottled.isEmpty()) {
            return new Liquid(BuiltInRegistries.FLUID.getKey(bottled.getFluid()), BOTTLE);
        }
        IFluidHandlerItem container = one.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);
        FluidStack inside = container == null ? FluidStack.EMPTY : container.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
        return inside.isEmpty() ? null : new Liquid(BuiltInRegistries.FLUID.getKey(inside.getFluid()), inside.getAmount());
    }

    @Override
    public ItemStack handson$draw(ItemStack empty, boolean simulate) {
        if (empty.isEmpty()) {
            return null;
        }
        FancyTank tank = getFluidTank();
        List<FluidStack> liquids = tank.getAsList();
        // The liquid poured last comes out first: it lies on top.
        for (int i = liquids.size() - 1; i >= 0; i--) {
            FluidStack liquid = liquids.get(i);
            if (liquid.getAmount() >= BOTTLE) {
                ItemStack bottle = BottleFluidRegistry.getBottleFromFluid(new FluidStack(liquid, BOTTLE));
                boolean fits = !bottle.isEmpty() && (ItemStack.isSameItem(bottle.getCraftingRemainingItem(), empty)
                        || bottle.is(Items.POTION) && empty.is(Items.GLASS_BOTTLE));
                if (fits) {
                    if (!simulate) {
                        tank.drain(new FluidStack(liquid, BOTTLE), IFluidHandler.FluidAction.EXECUTE);
                    }
                    return bottle.copyWithCount(1);
                }
            }
            IFluidHandlerItem container = empty.copyWithCount(1).getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).orElse(null);
            if (container == null) {
                continue;
            }
            int taken = container.fill(liquid.copy(), IFluidHandler.FluidAction.SIMULATE);
            if (taken <= 0) {
                continue;
            }
            container.fill(new FluidStack(liquid, taken), IFluidHandler.FluidAction.EXECUTE);
            if (!simulate) {
                tank.drain(new FluidStack(liquid, taken), IFluidHandler.FluidAction.EXECUTE);
            }
            return container.getContainer().copy();
        }
        return null;
    }

    @Override
    public boolean handson$separate(Player player) {
        return handleEgg(player, new ItemStack(Items.EGG)) == InteractionResult.SUCCESS;
    }

    @Override
    public int handson$stirs() {
        return stirs;
    }

    @Override
    public void handson$setStirs(int stirs) {
        this.stirs = stirs;
        handson$blockEntity().setChanged();
    }

    @Override
    public boolean handson$mix(Player player, ItemStack utensil) {
        // Read again: after a load the bowl knows no recipe until something in it changes.
        updateInventory();
        MixingBowlRecipe recipe = curRecipe;
        if (recipe == null || !recipe.getUtensil().test(utensil)) {
            return false;
        }
        stirs = recipe.getStirs();
        return mix(player, utensil) == InteractionResult.SUCCESS;
    }

    @Override
    public boolean handson$mixInto(Player player, ItemStack utensil, Mixing recipe) {
        ItemStack there = handson$item(CONTAINER_SLOT).copy();
        // The bowl knows a recipe only with its container in place: these are lent for the check and never given out.
        handson$setItem(CONTAINER_SLOT, recipe.hasContainer() ? recipe.container().copyWithCount(recipe.containersPer()) : ItemStack.EMPTY);
        try {
            updateInventory();
            MixingBowlRecipe own = curRecipe;
            if (own == null || !own.getId().equals(recipe.id()) || !own.getUtensil().test(utensil)) {
                return false;
            }
            ItemStack result = recipe.result().copy();
            FluidStack bottled = EdTanks.bottled(result.copyWithCount(1));
            if (bottled.isEmpty()) {
                return false;
            }
            FluidStack made = new FluidStack(bottled, BOTTLE * result.getCount());
            FancyTank tank = getFluidTank();
            List<FluidStack> used = new ArrayList<>();
            own.getFluids().forEach(need -> used.add(tank.drain(need, IFluidHandler.FluidAction.EXECUTE)));
            if (tank.fill(made, IFluidHandler.FluidAction.SIMULATE) != made.getAmount()) {
                used.stream().filter(fluid -> !fluid.isEmpty()).forEach(fluid -> tank.fill(fluid, IFluidHandler.FluidAction.EXECUTE));
                return false;
            }
            result.onCraftedBy(player.level(), player, result.getCount());
            dropContainers(getItemHandler(), player);
            clearItems(result.getCount());
            tank.fill(made, IFluidHandler.FluidAction.EXECUTE);
            stirs = 0;
            return true;
        } finally {
            handson$setItem(CONTAINER_SLOT, there);
            updateInventory();
        }
    }
}
