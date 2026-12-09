package org.fentanylsolutions.thaumicdabblery.mixins.late.thaumcraft;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import org.fentanylsolutions.thaumicdabblery.feature.portablehole.PortableHoleAimFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import thaumcraft.common.items.wands.foci.ItemFocusPortableHole;

@Mixin(value = ItemFocusPortableHole.class, remap = false)
public abstract class MixinPortableHoleAim {

    @ModifyVariable(method = "onFocusRightClick", at = @At("HEAD"), argsOnly = true)
    private MovingObjectPosition thaumicdabblery$aim(MovingObjectPosition hit, ItemStack stack, World world,
        EntityPlayer player) {
        return PortableHoleAimFeature.retarget(world, player, hit);
    }
}
