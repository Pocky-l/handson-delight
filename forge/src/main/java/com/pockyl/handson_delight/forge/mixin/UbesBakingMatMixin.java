package com.pockyl.handson_delight.forge.mixin;

import com.chefmooon.ubesdelight.common.block.BakingMatBlock;
import com.chefmooon.ubesdelight.common.block.entity.forge.BakingMatBlockEntityImpl;
import com.chefmooon.ubesdelight.common.crafting.forge.BakingMatRecipeImpl;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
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

import com.pockyl.handson_delight.mixin.RecipeManagerAccessor;
import com.pockyl.handson_delight.station.CaughtDrops;
import com.pockyl.handson_delight.station.KitchenMat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Ube's Delight's baking mat as a {@link KitchenMat}. Its rolls run as its own click and its dispenser run them; while the station
 * rolls, what the mat throws out is caught for the cook ({@link CaughtDrops}).
 */
@Pseudo
@Mixin(value = BakingMatBlockEntityImpl.class, remap = false)
abstract class UbesBakingMatMixin implements KitchenMat {
    @Shadow
    @Final
    private ItemStackHandler inventory;
    @Shadow
    private ResourceLocation lastRecipeId;

    @Unique
    private Map<?, ?> handson$readFrom;
    @Unique
    private List<Baking> handson$bakings = List.of();

    @Shadow
    public abstract boolean processItemUsingTool(ItemStack tool, Player player);

    @Unique
    private BlockEntity handson$self() {
        return (BlockEntity) (Object) this;
    }

    @Override
    public List<ItemStack> handson$food() {
        List<ItemStack> food = new ArrayList<>();
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            if (!inventory.getStackInSlot(slot).isEmpty()) {
                food.add(inventory.getStackInSlot(slot).copy());
            }
        }
        return food;
    }

    @Override
    public void handson$lay(List<ItemStack> food) {
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = slot < food.size() ? food.get(slot) : ItemStack.EMPTY;
            if (!ItemStack.matches(stack, inventory.getStackInSlot(slot))) {
                inventory.setStackInSlot(slot, stack.copy());
            }
        }
    }

    @Override
    public boolean handson$isWorked() {
        BlockState state = handson$self().getBlockState();
        return state.hasProperty(BakingMatBlock.PROCESSING) && state.getValue(BakingMatBlock.PROCESSING);
    }

    @Override
    public void handson$release() {
        Level level = handson$self().getLevel();
        if (level != null && !level.isClientSide() && handson$isWorked()) {
            level.setBlockAndUpdate(handson$self().getBlockPos(), handson$self().getBlockState().setValue(BakingMatBlock.PROCESSING, false));
        }
    }

    @Override
    public boolean handson$roll(ItemStack pin, Player player) {
        return processItemUsingTool(pin, player);
    }

    @Override
    public void handson$prefer(ResourceLocation recipe) {
        lastRecipeId = recipe;
    }

    @Override
    public List<Baking> handson$bakings() {
        Level level = handson$self().getLevel();
        if (level == null) {
            return List.of();
        }
        RecipeManager manager = level.getRecipeManager();
        Map<?, ?> recipes = ((RecipeManagerAccessor) manager).handson$byName();
        if (recipes != handson$readFrom) {
            handson$bakings = handson$read(manager, level);
            handson$readFrom = recipes;
        }
        return handson$bakings;
    }

    @Unique
    @SuppressWarnings({"unchecked", "rawtypes", "removal"})
    private static List<Baking> handson$read(RecipeManager manager, Level level) {
        List<Baking> bakings = new ArrayList<>();
        RecipeType<?> type = BuiltInRegistries.RECIPE_TYPE.get(new ResourceLocation("ubesdelight", "baking_mat"));
        if (type == null) {
            return bakings;
        }
        for (Recipe<?> recipe : (List<Recipe<?>>) (List) manager.getAllRecipesFor((RecipeType) type)) {
            if (!(recipe instanceof BakingMatRecipeImpl mat) || mat.getIngredients().isEmpty() || mat.getRollableResults().isEmpty()) {
                continue;
            }
            List<ItemStack> stages = new ArrayList<>();
            for (Ingredient stage : mat.getProcessStages()) {
                ItemStack[] items = stage.getItems();
                if (items.length > 0) {
                    // The mat lays the first item of a stage.
                    stages.add(items[0].copyWithCount(1));
                }
            }
            bakings.add(new Baking(recipe.getId(), List.copyOf(mat.getIngredients()), List.copyOf(stages), mat.getTool(),
                    mat.getResultItem(level.registryAccess()).copy()));
        }
        return List.copyOf(bakings);
    }

    /** What the mat throws out beside it goes to the cook whose roll it was. */
    @Inject(method = "spawnResults", at = @At("HEAD"), cancellable = true, require = 0)
    private void handson$toTheCook(List<ItemStack> results, CallbackInfo callback) {
        BlockPos pos = handson$self().getBlockPos();
        boolean caught = false;
        for (ItemStack stack : results) {
            // Every one is caught or none: whether something catches does not change between them.
            caught = CaughtDrops.take(stack, pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, 0.0, 0.0, 0.0);
        }
        if (caught) {
            callback.cancel();
        }
    }

    /** Many rolls at one click are heard once. */
    @Inject(method = "playProcessingSound(Ljava/lang/String;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void handson$heardOnce(String sound, ItemStack tool, ItemStack item, CallbackInfo callback) {
        if (CaughtDrops.isQuiet()) {
            callback.cancel();
        }
    }

    /** And throw their crumbs once. */
    @Inject(method = "spawnParticles", at = @At("HEAD"), cancellable = true, require = 0)
    private static void handson$crumbsOnce(Level level, BlockPos pos, ItemStack stack, int count, CallbackInfo callback) {
        if (CaughtDrops.isQuiet()) {
            callback.cancel();
        }
    }
}
