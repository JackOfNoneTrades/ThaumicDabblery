package org.fentanylsolutions.thaumicdabblery.mixins.late.thaumichorizons;

import net.minecraft.entity.EntityLiving;

import org.fentanylsolutions.thaumicdabblery.compat.thaumichorizons.CustomCreatureRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.kentington.thaumichorizons.common.items.ItemInfusionCheat;

/** The creative infusion item copies the vat's target rules; keep scripted target allowances in step. */
@Mixin(value = ItemInfusionCheat.class, remap = false)
public abstract class MixinItemInfusionCheatTargets {

    @Inject(method = "isValidInfusionTarget", at = @At("RETURN"), cancellable = true, require = 1)
    private void thaumicdabblery$allowScriptedTargets(EntityLiving entity, CallbackInfoReturnable<Boolean> ci) {
        if (!ci.getReturnValue() && CustomCreatureRecipe.allowedTarget(entity)) ci.setReturnValue(true);
    }
}
