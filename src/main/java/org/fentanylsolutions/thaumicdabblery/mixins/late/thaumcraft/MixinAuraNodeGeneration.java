package org.fentanylsolutions.thaumicdabblery.mixins.late.thaumcraft;

import java.util.Random;

import net.minecraft.world.World;

import org.fentanylsolutions.thaumicdabblery.feature.auranodes.AuraNodeGenerationFeature;
import org.fentanylsolutions.thaumicdabblery.feature.auranodes.AuraNodeGenerationFeature.Source;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;

import thaumcraft.common.lib.world.ThaumcraftWorldGenerator;

@Mixin(value = ThaumcraftWorldGenerator.class, remap = false)
public abstract class MixinAuraNodeGeneration {

    // Surface checks before looking up scattered features. The Nether calls generateWildNodes directly.
    @ModifyExpressionValue(
        method = { "generateSurface", "generateWildNodes" },
        at = @At(value = "FIELD", target = "Lthaumcraft/common/config/Config;genAura:Z"),
        require = 2)
    private boolean td$generateAura(boolean original, @Local(argsOnly = true) World world) {
        return original && AuraNodeGenerationFeature.allows(world.provider.dimensionId, Source.AURA);
    }

    // The vanilla scattered-feature call has eerie=false and is already covered by genAura.
    @WrapWithCondition(
        method = { "generateSurface", "generateTotem" },
        at = @At(
            value = "INVOKE",
            target = "Lthaumcraft/common/lib/world/ThaumcraftWorldGenerator;createRandomNodeAt(Lnet/minecraft/world/World;IIILjava/util/Random;ZZZ)V"),
        require = 6)
    private boolean td$structureNode(World world, int x, int y, int z, Random random, boolean silverwood, boolean eerie,
        boolean small) {
        return !eerie || AuraNodeGenerationFeature.allows(world.provider.dimensionId, Source.STRUCTURE);
    }

    // Both totem caps create a TileNode at metadata 8, even if createRandomNodeAt is skipped.
    @ModifyConstant(method = "generateTotem", constant = @Constant(intValue = 8), require = 2)
    private int td$totemCap(int metadata, World world, Random random, int chunkX, int chunkZ, boolean auraGen,
        boolean newGen) {
        return AuraNodeGenerationFeature.allows(world.provider.dimensionId, Source.STRUCTURE) ? metadata : 0;
    }
}
