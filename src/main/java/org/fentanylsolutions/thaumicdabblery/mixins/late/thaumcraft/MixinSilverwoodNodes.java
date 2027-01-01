package org.fentanylsolutions.thaumicdabblery.mixins.late.thaumcraft;

import net.minecraft.world.World;

import org.fentanylsolutions.thaumicdabblery.feature.auranodes.AuraNodeGenerationFeature;
import org.fentanylsolutions.thaumicdabblery.feature.auranodes.AuraNodeGenerationFeature.Source;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import thaumcraft.common.lib.world.WorldGenSilverwoodTrees;

@Mixin(WorldGenSilverwoodTrees.class)
public abstract class MixinSilverwoodNodes {

    @Shadow(remap = false)
    boolean worldgen;

    // The fourth nextInt call rolls for a node-bearing log. A miss places a regular Silverwood log.
    @ModifyExpressionValue(
        method = "generate",
        at = @At(value = "INVOKE", target = "Ljava/util/Random;nextInt(I)I", ordinal = 3, remap = false),
        require = 1)
    private int td$nodeRoll(int roll, @Local(argsOnly = true) World world) {
        if (roll == 0 && worldgen && !AuraNodeGenerationFeature.allows(world.provider.dimensionId, Source.SILVERWOOD)) {
            return 1;
        }
        return roll;
    }
}
