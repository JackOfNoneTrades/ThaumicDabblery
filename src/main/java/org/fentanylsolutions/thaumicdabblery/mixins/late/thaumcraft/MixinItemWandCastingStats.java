package org.fentanylsolutions.thaumicdabblery.mixins.late.thaumcraft;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import org.fentanylsolutions.thaumicdabblery.api.WandCapHooks;
import org.fentanylsolutions.thaumicdabblery.feature.wandcomponents.WandComponentStatsFeature;
import org.fentanylsolutions.thaumicdabblery.feature.wandcomponents.WandComponentStatsRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import thaumcraft.api.wands.IWandRodOnUpdate;
import thaumcraft.api.wands.WandCap;
import thaumcraft.common.items.wands.ItemWandCasting;

@Mixin(ItemWandCasting.class)
public abstract class MixinItemWandCastingStats {

    @Inject(method = "getMaxVis", at = @At("RETURN"), cancellable = true, remap = false, require = 1)
    private void thaumicdabblery$capacity(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        int capacity = WandComponentStatsRegistry.capacity(stack, cir.getReturnValueI());
        if (capacity != cir.getReturnValueI()) cir.setReturnValue(capacity);
    }

    @Inject(method = "getFocusPotency", at = @At("RETURN"), cancellable = true, remap = false, require = 1)
    private void thaumicdabblery$potency(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (!WandComponentStatsFeature.isEnabled()) return;
        ItemWandCasting wand = (ItemWandCasting) (Object) this;
        if (wand.getFocus(stack) == null) return;
        int potency = cir.getReturnValueI();
        Integer levels = WandComponentStatsRegistry.getPotency(stack);
        if (levels != null) potency += levels - (wand.hasRunes(stack) ? 1 : 0);
        Integer cap = WandComponentStatsRegistry.getCapPotency(stack);
        if (cap != null) potency = Math.max(0, potency + cap);
        if (potency != cir.getReturnValueI()) cir.setReturnValue(potency);
    }

    @Redirect(
        method = "onUpdate",
        at = @At(
            value = "INVOKE",
            target = "Lthaumcraft/api/wands/IWandRodOnUpdate;onUpdate(Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/player/EntityPlayer;)V",
            remap = false),
        require = 1)
    private void thaumicdabblery$nativeRegeneration(IWandRodOnUpdate update, ItemStack stack, EntityPlayer player) {
        WandComponentStatsRegistry.updateNative(update, stack, player);
    }

    @Inject(method = "onUpdate", at = @At("RETURN"), require = 1)
    private void thaumicdabblery$regeneration(ItemStack stack, World world, Entity entity, int slot, boolean held,
        CallbackInfo ci) {
        if (!world.isRemote && entity instanceof EntityPlayer) {
            WandComponentStatsRegistry.tick(stack, (EntityPlayer) entity);
            WandCap cap = WandComponentStatsRegistry.explicitCap(stack);
            IWandRodOnUpdate update = cap == null ? null : WandCapHooks.getOnUpdate(cap.getTag());
            if (update != null) update.onUpdate(stack, (EntityPlayer) entity);
        }
    }
}
