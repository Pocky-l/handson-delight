package com.pockyl.handson_delight.forge.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import vectorwing.farmersdelight.common.utility.ItemUtils;

import com.pockyl.handson_delight.station.KitchenMoka;

import java.util.ArrayList;
import java.util.List;

/**
 * Youkai's Homecoming's moka pot as a {@link KitchenMoka}: its block entity's base, a copy of Farmer's Delight's cooking pot with four
 * ingredient slots, the coffee kept in the pot and served into bottles. It makes its coffee as it always does; the station reads it and
 * uses it as its own clicks do. Its classes build on the L2 libraries nested in its jar and are not on the compile classpath: reached by
 * name. Its lid is kept here, up only while somebody works at it. What the coffee empties (a milk bottle's bottle) goes to the cook at
 * the station instead of onto the floor before the pot.
 */
@Pseudo
@Mixin(targets = "dev.xkmc.youkaishomecoming.content.pot.base.BasePotBlockEntity", remap = false)
abstract class YoukaiMokaMixin implements KitchenMoka {
    /** Ticks after the station last saw its cook during which what the coffee empties is still the cook's. */
    @Unique
    private static final long HANDSON$ATTENDED = 2L;

    @Shadow
    @Final
    private ItemStackHandler inventory;
    @Shadow
    private int cookTime;
    @Shadow
    private int cookTimeTotal;
    @Shadow
    private ItemStack mealContainerStack;

    @Unique
    private boolean handson$open;
    @Unique
    private long handson$attendedAt = -1000L;
    @Unique
    private final List<ItemStack> handson$emptied = new ArrayList<>();

    @Shadow
    public abstract ItemStack useHeldItemOnMeal(ItemStack container);

    @Shadow
    public abstract boolean isHeated();

    @Shadow
    public abstract List<Recipe<?>> getUsedRecipesAndPopExperience(Level level, Vec3 pos);

    @Unique
    private BlockEntity handson$self() {
        return (BlockEntity) (Object) this;
    }

    @Override
    public ItemStack handson$getItem(int slot) {
        return slot < inventory.getSlots() ? inventory.getStackInSlot(slot) : ItemStack.EMPTY;
    }

    @Override
    public void handson$setItem(int slot, ItemStack stack) {
        if (slot < inventory.getSlots()) {
            inventory.setStackInSlot(slot, stack);
        }
    }

    @Override
    public boolean handson$isOpen() {
        return handson$open;
    }

    @Override
    public void handson$setOpen(boolean open) {
        handson$open = open;
    }

    @Override
    public ItemStack handson$container() {
        return mealContainerStack == null ? ItemStack.EMPTY : mealContainerStack;
    }

    @Override
    public ItemStack handson$serve(ItemStack held) {
        return useHeldItemOnMeal(held);
    }

    @Override
    public boolean handson$isHeated() {
        return handson$self().getLevel() != null && isHeated();
    }

    @Override
    public int handson$cookTime() {
        return cookTime;
    }

    @Override
    public int handson$cookTimeTotal() {
        return cookTimeTotal;
    }

    /** As its menu's result slot does when a drink is taken: the experience of what it made, its recipes unlocked. */
    @Override
    public void handson$awardRecipes(Player player) {
        if (player.level().isClientSide()) {
            return;
        }
        player.awardRecipes(getUsedRecipesAndPopExperience(player.level(), player.position()));
    }

    @Override
    public void handson$attend(long gameTime) {
        handson$attendedAt = gameTime;
    }

    @Override
    public List<ItemStack> handson$takeEmptied() {
        if (handson$emptied.isEmpty()) {
            return List.of();
        }
        List<ItemStack> taken = List.copyOf(handson$emptied);
        handson$emptied.clear();
        return taken;
    }

    @Override
    public BlockEntity handson$blockEntity() {
        return handson$self();
    }

    /** The container an ingredient leaves (a milk bottle's bottle) is kept for the cook at the station; nobody there, it drops as before. */
    @Redirect(method = "processCooking", require = 0, at = @At(value = "INVOKE",
            target = "Lvectorwing/farmersdelight/common/utility/ItemUtils;spawnItemEntity(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;DDDDDD)V"))
    private void handson$keepEmptied(Level level, ItemStack stack, double x, double y, double z, double xMotion, double yMotion, double zMotion) {
        if (level != null && !level.isClientSide() && level.getGameTime() - handson$attendedAt <= HANDSON$ATTENDED) {
            handson$emptied.add(stack.copy());
            return;
        }
        ItemUtils.spawnItemEntity(level, stack, x, y, z, xMotion, yMotion, zMotion);
    }
}
