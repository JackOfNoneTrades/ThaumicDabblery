package org.fentanylsolutions.thaumicdabblery.mixins.late.thaumictinkerer;

import org.fentanylsolutions.thaumicdabblery.feature.osmotic.OsmoticPackets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import thaumic.tinkerer.common.network.packet.PacketEnchanterAddEnchant;

/** GTNH Tinkerer 2.13.1+ layout, without PacketTile coordinates. */
@Mixin(value = PacketEnchanterAddEnchant.class, remap = false)
public abstract class MixinPacketEnchanterAddEnchantContainer implements OsmoticPackets.OpenRequest {

    @Shadow
    int enchant;
    @Shadow
    int level;

    public int[] thaumicdabblery$selection() {
        return new int[] { enchant, level };
    }

    @Inject(
        method = "onMessage(Lthaumic/tinkerer/common/network/packet/PacketEnchanterAddEnchant;Lcpw/mods/fml/common/network/simpleimpl/MessageContext;)Lcpw/mods/fml/common/network/simpleimpl/IMessage;",
        at = @At("HEAD"),
        cancellable = true,
        require = 1)
    private void thaumicdabblery$validate(PacketEnchanterAddEnchant message, MessageContext context,
        CallbackInfoReturnable<IMessage> cir) {
        OsmoticPackets.enqueue((OsmoticPackets.OpenRequest) message, context);
        cir.setReturnValue(null);
    }
}
