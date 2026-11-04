package org.fentanylsolutions.thaumicdabblery.mixins.late.thaumcraft;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.thaumicdabblery.feature.cyclingpages.CyclingRecipePage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import thaumcraft.api.ThaumcraftApi;

/**
 * Native lookup ignores NBT and only indexes single-recipe pages and crucible arrays. A tagged item whose exact NBT is
 * listed by a scripted cycling page opens that page; otherwise native targets keep priority, and cycling pages are
 * consulted only when native lookup found no unlocked target.
 */
@Mixin(value = ThaumcraftApi.class, remap = false)
public abstract class MixinCyclingRecipeLinks {

    @Inject(method = "getCraftingRecipeKey", at = @At("HEAD"), cancellable = true, require = 1)
    private static void thaumicdabblery$linkExactCyclingOutput(EntityPlayer player, ItemStack stack,
        CallbackInfoReturnable<Object[]> cir) {
        Object[] reference = CyclingRecipePage.findReference(player, stack, true);
        if (reference != null) cir.setReturnValue(reference);
    }

    @Inject(method = "getCraftingRecipeKey", at = @At("RETURN"), cancellable = true, require = 1)
    private static void thaumicdabblery$linkCyclingPages(EntityPlayer player, ItemStack stack,
        CallbackInfoReturnable<Object[]> cir) {
        if (cir.getReturnValue() != null) return;
        Object[] reference = CyclingRecipePage.findReference(player, stack, false);
        if (reference != null) cir.setReturnValue(reference);
    }
}
