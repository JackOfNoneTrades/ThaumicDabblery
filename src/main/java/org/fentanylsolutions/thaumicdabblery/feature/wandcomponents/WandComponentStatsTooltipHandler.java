package org.fentanylsolutions.thaumicdabblery.feature.wandcomponents;

import java.text.NumberFormat;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.oredict.OreDictionary;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.wands.WandCap;
import thaumcraft.api.wands.WandRod;
import thaumcraft.common.items.wands.ItemWandCasting;
import thaumcraft.common.items.wands.WandRodPrimalOnUpdate;

public final class WandComponentStatsTooltipHandler {

    private WandComponentStatsTooltipHandler() {}

    public static void register() {
        MinecraftForge.EVENT_BUS.register(new WandComponentStatsTooltipHandler());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onTooltip(ItemTooltipEvent event) {
        if (!WandComponentStatsFeature.isEnabled() || event.itemStack == null) return;
        ItemStack stack = event.itemStack;
        WandRod rod;
        Integer potency;
        Map<Aspect, WandComponentStatsRegistry.Regeneration> regeneration;
        Map<Aspect, WandComponentStatsRegistry.Regeneration> capRegeneration = null;
        if (stack.getItem() instanceof ItemWandCasting) {
            ItemWandCasting wand = (ItemWandCasting) stack.getItem();
            rod = wand.getRod(stack);
            potency = WandComponentStatsRegistry.getPotency(stack);
            regeneration = WandComponentStatsRegistry.getRegeneration(stack);
            capRegeneration = WandComponentStatsRegistry.getCapRegeneration(stack);
            Integer capPotency = WandComponentStatsRegistry.getCapPotency(stack);
            // Show the total innate bonus a focus receives.
            if (capPotency != null)
                potency = Math.max(0, (potency != null ? potency : wand.hasRunes(stack) ? 1 : 0) + capPotency);
        } else {
            WandCap cap = findCap(stack);
            if (cap != null) capLines(event.toolTip, cap.getTag());
            rod = findCore(stack);
            if (rod == null) return;
            potency = WandComponentStatsRegistry.getCorePotency(rod.getTag());
            regeneration = WandComponentStatsRegistry.getCoreRegeneration(rod.getTag());
        }
        if (potency != null) {
            event.toolTip.remove(StatCollector.translateToLocal("salisarcana:wand_rod.runes"));
            if (potency > 0) {
                event.toolTip.add(StatCollector.translateToLocalFormatted("thaumicdabblery.wand.potency", potency));
            }
        }
        regenerationLines(event.toolTip, capRegeneration, null);
        if (regeneration == null) return;
        if (rod != null && rod.getOnUpdate() != null
            && rod.getOnUpdate()
                .getClass() == WandRodPrimalOnUpdate.class) {
            removeTranslation(event.toolTip, "salisarcana:wand_rod.special." + rod.getTag());
        }
        regenerationLines(event.toolTip, regeneration, null);
    }

    /** A loose cap lists its rules for every core, then the cores with their own rules. */
    private static void capLines(List<String> tooltip, String capTag) {
        Integer potency = WandComponentStatsRegistry.getCapPotency(capTag, null);
        if (potency != null && potency != 0) tooltip.add(capPotency(potency));
        regenerationLines(tooltip, WandComponentStatsRegistry.getCapRegeneration(capTag, null), null);
        for (String core : WandComponentStatsRegistry.getCapCores(capTag)) {
            String name = coreName(core);
            potency = WandComponentStatsRegistry.getCapPotency(capTag, core);
            if (potency != null) {
                tooltip.add(
                    StatCollector
                        .translateToLocalFormatted("thaumicdabblery.wand.withCore", name, capPotency(potency)));
            }
            regenerationLines(tooltip, WandComponentStatsRegistry.getCapRegeneration(capTag, core), name);
        }
    }

    private static String capPotency(int levels) {
        return StatCollector
            .translateToLocalFormatted("thaumicdabblery.wand.capPotency", (levels > 0 ? "+" : "") + levels);
    }

    private static void regenerationLines(List<String> tooltip,
        Map<Aspect, WandComponentStatsRegistry.Regeneration> regeneration, String core) {
        if (regeneration == null) return;
        for (Map.Entry<Aspect, WandComponentStatsRegistry.Regeneration> entry : regeneration.entrySet()) {
            WandComponentStatsRegistry.Regeneration rule = entry.getValue();
            String line = StatCollector.translateToLocalFormatted(
                "thaumicdabblery.wand.regeneration",
                entry.getKey()
                    .getName(),
                NumberFormat.getNumberInstance()
                    .format(rule.amount / 100.0),
                rule.interval,
                rule.ceilingPercent);
            tooltip.add(
                core == null ? line
                    : StatCollector.translateToLocalFormatted("thaumicdabblery.wand.withCore", core, line));
        }
    }

    private static String coreName(String core) {
        String key = "item.Wand." + core + ".rod";
        return StatCollector.canTranslate(key) ? StatCollector.translateToLocal(key) : core;
    }

    private static WandCap findCap(ItemStack stack) {
        for (WandCap cap : WandCap.caps.values()) {
            ItemStack component = cap.getItem();
            if (component != null && component.getItem() == stack.getItem()
                && (component.getItemDamage() == stack.getItemDamage()
                    || component.getItemDamage() == OreDictionary.WILDCARD_VALUE))
                return cap;
        }
        return null;
    }

    private static WandRod findCore(ItemStack stack) {
        for (WandRod rod : WandRod.rods.values()) {
            ItemStack component = rod.getItem();
            if (component != null && component.getItem() == stack.getItem()
                && (component.getItemDamage() == stack.getItemDamage()
                    || component.getItemDamage() == OreDictionary.WILDCARD_VALUE))
                return rod;
        }
        return null;
    }

    private static void removeTranslation(List<String> tooltip, String key) {
        if (StatCollector.canTranslate(key)) tooltip.remove(StatCollector.translateToLocal(key));
        for (int line = 1; StatCollector.canTranslate(key + "." + line); line++) {
            tooltip.remove(StatCollector.translateToLocal(key + "." + line));
        }
    }
}
