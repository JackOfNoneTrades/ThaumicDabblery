package org.fentanylsolutions.thaumicdabblery.mixins.late.thaumcraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import thaumcraft.api.research.ResearchPage;
import thaumcraft.client.gui.GuiResearchRecipe;

/**
 * Both visible pages share one cycle counter, and Thaumcraft resets it to zero whenever it overruns a page's recipe
 * array. A shorter cycling page beside a longer one would then hide the longer page's later recipes. Each page now uses
 * the shared counter modulo its own length; a lone page cycles exactly as before.
 */
@Mixin(value = GuiResearchRecipe.class, remap = false)
public abstract class MixinCyclingRecipeIndex {

    @Shadow
    private int cycle;

    @Unique
    private int thaumicdabblery$sharedCycle;

    @Unique
    private boolean thaumicdabblery$cycleAdjusted;

    @Inject(
        method = { "drawCraftingPage", "drawArcaneCraftingPage", "drawCruciblePage", "drawInfusionPage" },
        at = @At("HEAD"),
        require = 4)
    private void thaumicdabblery$selectPageRecipe(int side, int x, int y, int mx, int my, ResearchPage page,
        CallbackInfo ci) {
        if (page == null || !(page.recipe instanceof Object[])) return;
        int length = ((Object[]) page.recipe).length;
        if (length == 0) return;
        // Thaumcraft's own overflow handling resets a negative counter to zero.
        int shared = Math.max(cycle, 0);
        thaumicdabblery$sharedCycle = shared;
        thaumicdabblery$cycleAdjusted = true;
        cycle = shared % length;
    }

    @Inject(
        method = { "drawCraftingPage", "drawArcaneCraftingPage", "drawCruciblePage", "drawInfusionPage" },
        at = @At("RETURN"),
        require = 4)
    private void thaumicdabblery$restoreSharedCycle(int side, int x, int y, int mx, int my, ResearchPage page,
        CallbackInfo ci) {
        if (!thaumicdabblery$cycleAdjusted) return;
        cycle = thaumicdabblery$sharedCycle;
        thaumicdabblery$cycleAdjusted = false;
    }
}
