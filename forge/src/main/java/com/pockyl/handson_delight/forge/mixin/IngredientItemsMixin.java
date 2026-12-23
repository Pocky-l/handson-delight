package com.pockyl.handson_delight.forge.mixin;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Extra Delight's backport sifts an ingredient's items (empty tags out, doubles out) anew at every {@code getItems}, which every
 * {@code test} calls: a recipe book of a thousand dishes froze the game each second. What it made of a list is kept as long as the
 * ingredient has that list, so the answer is the same. It returns before anything injected after it, so the answer is asked for from
 * the head of the method.
 */
@Mixin(Ingredient.class)
abstract class IngredientItemsMixin {
    /** Set while the kept answer is made: that call goes the whole way. */
    @Unique
    private static final ThreadLocal<Boolean> handson$ASKING = ThreadLocal.withInitial(() -> false);

    @Shadow
    private ItemStack[] itemStacks;

    /** The list the kept answer was made of, then the answer; one field, as recipes are read on several threads. */
    @Unique
    private volatile ItemStack[][] handson$kept;

    @Shadow
    public abstract ItemStack[] getItems();

    @Inject(method = "getItems", at = @At("HEAD"), cancellable = true)
    private void handson$keptItems(CallbackInfoReturnable<ItemStack[]> cir) {
        ItemStack[][] kept = handson$kept;
        // A reload of the tags drops the ingredient's own list, and the kept answer with it.
        if (kept != null && kept[0] == itemStacks) {
            cir.setReturnValue(kept[1]);
            return;
        }
        if (handson$ASKING.get()) {
            return;
        }
        handson$ASKING.set(true);
        try {
            ItemStack[] sifted = getItems();
            ItemStack[] own = itemStacks;
            if (own != null) {
                handson$kept = new ItemStack[][] {own, sifted};
            }
            cir.setReturnValue(sifted);
        } finally {
            handson$ASKING.set(false);
        }
    }
}
