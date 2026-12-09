package org.fentanylsolutions.thaumicdabblery.mixins.late.thaumichorizons;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.Entity;

import org.fentanylsolutions.thaumicdabblery.feature.effigyskins.EffigySkinClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.kentington.thaumichorizons.client.renderer.item.ItemCorpseEffigyRender;

@Mixin(value = ItemCorpseEffigyRender.class, remap = false)
public abstract class MixinItemCorpseEffigyRender {

    @Redirect(
        method = "renderItem",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/model/ModelBiped;render(Lnet/minecraft/entity/Entity;FFFFFF)V",
            remap = true),
        require = 1)
    private void thaumicdabblery$proportions(ModelBiped model, Entity entity, float limb, float amount, float age,
        float yaw, float pitch, float scale) {
        EffigySkinClient.renderNative(model, entity, limb, amount, age, yaw, pitch, scale);
    }
}
