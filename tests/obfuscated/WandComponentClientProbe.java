package tdtest;

import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLLoadCompleteEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.launchwrapper.Launch;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import org.fentanylsolutions.thaumicdabblery.Config;
import org.fentanylsolutions.thaumicdabblery.ThaumicDabblery;
import org.fentanylsolutions.thaumicdabblery.feature.wandcomponents.WandComponentStatsRegistry;
import org.lwjgl.input.Keyboard;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.common.config.ConfigItems;

/** Client-only test mod. Forces expanded Salis tooltips and exits after checking the actual event pipeline. */
@Mod(modid = "tdwandclientprobe", version = "1", dependencies = "required-after:thaumicdabblery;required-after:salisarcana")
public class WandComponentClientProbe {
    private int ticks;
    private int checks;
    private boolean done;

    @Mod.EventHandler
    public void complete(FMLLoadCompleteEvent event) {
        FMLCommonHandler.instance().bus().register(this);
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (done || event.phase != TickEvent.Phase.END || ++ticks < 20) return;
        done = true;
        try {
            check(Boolean.FALSE.equals(Launch.blackboard.get("fml.deobfuscatedEnvironment")), "obfuscated client");
            checks += new WandCraftingCostChecks().run(null);
            Field keys = Keyboard.class.getDeclaredField("keyDownBuffer");
            keys.setAccessible(true);
            ByteBuffer state = (ByteBuffer) keys.get(null);
            byte previousKey = state.get(Keyboard.KEY_LCONTROL);
            state.put(Keyboard.KEY_LCONTROL, (byte) 1);
            try {
                configure(false);
                String nativeRune = StatCollector.func_74838_a("salisarcana:wand_rod.runes");
                String nativeRegen = StatCollector.func_74838_a("salisarcana:wand_rod.special.blaze");
                check(tooltip(ConfigItems.STAFF_ROD_PRIMAL.getItem()).contains(nativeRune), "baseline Salis rune description");
                List<String> nativeBlaze = tooltip(ConfigItems.WAND_ROD_BLAZE.getItem());
                check(nativeBlaze.contains(nativeRegen), "baseline Salis regeneration description");
                configure(true);
                WandComponentStatsRegistry.setPotency("primal_staff", 3);
                WandComponentStatsRegistry.setRegeneration("blaze", Aspect.FIRE, 40, 0.5, 20);
                WandComponentStatsRegistry.setCoreCapacity(ConfigItems.WAND_ROD_GREATWOOD, 80);
                WandComponentStatsRegistry.setCoreCost(ConfigItems.WAND_ROD_GREATWOOD, 11);
                WandComponentStatsRegistry.setCapCost(ConfigItems.WAND_CAP_GOLD, 4);

                List<String> primal = tooltip(ConfigItems.STAFF_ROD_PRIMAL.getItem());
                check(!primal.contains(nativeRune), "obsolete +1 rune description removed");
                check(primal.contains(StatCollector.func_74837_a("thaumicdabblery.wand.potency", 3)), "effective +3 Potency shown");
                List<String> blaze = tooltip(ConfigItems.WAND_ROD_BLAZE.getItem());
                check(!blaze.contains(nativeRegen), "obsolete regen description removed");
                check(contains(blaze, "40 ticks"), "custom regeneration interval shown");
                check(contains(blaze, "0.5"), "fractional regeneration amount shown");
                List<String> core = tooltip(ConfigItems.WAND_ROD_GREATWOOD.getItem());
                check(core.contains(StatCollector.func_74837_a("salisarcana:wand_rod.vis_capacity", 80)), "Salis core capacity updated");
                check(core.contains(StatCollector.func_74837_a("salisarcana:wand_rod.base_price", 11)), "Salis core cost updated");
                List<String> cap = tooltip(ConfigItems.WAND_CAP_GOLD.getItem());
                check(cap.contains(StatCollector.func_74837_a("salisarcana:wand_cap.price_mult", 4)), "Salis cap multiplier updated");
                WandComponentStatsRegistry.disableRegeneration("blaze");
                List<String> disabled = tooltip(ConfigItems.WAND_ROD_BLAZE.getItem());
                check(!disabled.contains(nativeRegen), "disabled regeneration removes native text");
                List<String> expectedDisabled = new ArrayList<>(nativeBlaze);
                expectedDisabled.remove(nativeRegen);
                check(disabled.equals(expectedDisabled), "disabling custom regeneration preserves other tooltips without adding a status line");
                disabledRegenerationTooltips();

                ItemStack assembled = new ItemStack(ConfigItems.itemWandCasting);
                ((thaumcraft.common.items.wands.ItemWandCasting) assembled.func_77973_b()).setRod(assembled, ConfigItems.STAFF_ROD_PRIMAL);
                check(tooltip(assembled).contains(StatCollector.func_74837_a("thaumicdabblery.wand.potency", 3)), "assembled innate bonus shown");
                Runnable zeroPotency = WandComponentStatsRegistry.setPotency("primal_staff", 0);
                try {
                    String zeroLine = StatCollector.func_74837_a("thaumicdabblery.wand.potency", 0);
                    List<String> zeroCore = tooltip(ConfigItems.STAFF_ROD_PRIMAL.getItem());
                    check(!zeroCore.contains(zeroLine), "zero innate Potency hidden on loose core");
                    check(!zeroCore.contains(nativeRune), "zero override removes Salis native +1");
                    List<String> zeroWand = tooltip(assembled);
                    check(!zeroWand.contains(zeroLine), "zero innate Potency hidden on assembled wand");
                    check(!zeroWand.contains(nativeRune), "zero assembled override has no native +1");
                    check(contains(zeroCore, "32"), "other core tooltip information retained");
                } finally {
                    zeroPotency.run();
                }
                check(tooltip(ConfigItems.STAFF_ROD_PRIMAL.getItem()).contains(StatCollector.func_74837_a("thaumicdabblery.wand.potency", 3)), "undo zero restores positive core tooltip");
                check(tooltip(assembled).contains(StatCollector.func_74837_a("thaumicdabblery.wand.potency", 3)), "undo zero restores positive assembled tooltip");
                capTooltips();
                System.out.println("TD_WAND_CLIENT_ALL_PASS checks=" + checks);
            } finally {
                state.put(Keyboard.KEY_LCONTROL, previousKey);
                configure(true);
            }
        } catch (Throwable failure) {
            System.out.println("TD_WAND_CLIENT_FAILED checks=" + checks);
            failure.printStackTrace();
        } finally {
            Minecraft.func_71410_x().func_71400_g();
        }
    }

    private void capTooltips() {
        String bonus = StatCollector.func_74837_a("thaumicdabblery.wand.capPotency", "+1");
        Runnable general = WandComponentStatsRegistry.setCapPotency(WandComponentStatsRegistry.capKey("thaumium", null), 1);
        Runnable paired = WandComponentStatsRegistry.setCapPotency(WandComponentStatsRegistry.capKey("thaumium", "silverwood"), 3);
        Runnable regen = WandComponentStatsRegistry.setCapRegeneration(WandComponentStatsRegistry.capKey("void", "greatwood"), Aspect.ORDER, 10, 2, 100);
        try {
            List<String> thaumium = tooltip(ConfigItems.WAND_CAP_THAUMIUM.getItem());
            check(thaumium.contains(bonus), "loose cap shows its Potency bonus");
            String silverwood = StatCollector.func_74838_a("item.Wand.silverwood.rod");
            check(thaumium.contains(StatCollector.func_74837_a("thaumicdabblery.wand.withCore", silverwood, StatCollector.func_74837_a("thaumicdabblery.wand.capPotency", "+3"))), "loose cap shows its per-core Potency");
            List<String> voidCap = tooltip(ConfigItems.WAND_CAP_VOID.getItem());
            check(contains(voidCap, "10 ticks") && contains(voidCap, StatCollector.func_74838_a("item.Wand.greatwood.rod")), "loose cap shows its per-core regeneration");
            ItemStack wand = new ItemStack(ConfigItems.itemWandCasting);
            ((thaumcraft.common.items.wands.ItemWandCasting) wand.func_77973_b()).setRod(wand, ConfigItems.WAND_ROD_SILVERWOOD);
            ((thaumcraft.common.items.wands.ItemWandCasting) wand.func_77973_b()).setCap(wand, ConfigItems.WAND_CAP_THAUMIUM);
            check(tooltip(wand).contains(StatCollector.func_74837_a("thaumicdabblery.wand.potency", 3)), "assembled wand shows innate Potency with its cap");
            ItemStack voidWand = new ItemStack(ConfigItems.itemWandCasting);
            ((thaumcraft.common.items.wands.ItemWandCasting) voidWand.func_77973_b()).setRod(voidWand, ConfigItems.WAND_ROD_GREATWOOD);
            ((thaumcraft.common.items.wands.ItemWandCasting) voidWand.func_77973_b()).setCap(voidWand, ConfigItems.WAND_CAP_VOID);
            check(contains(tooltip(voidWand), "10 ticks"), "assembled wand shows its cap regeneration");
        } finally {
            regen.run();
            paired.run();
            general.run();
        }
        check(!tooltip(ConfigItems.WAND_CAP_THAUMIUM.getItem()).contains(bonus), "undo removes the cap tooltip");
    }

    private void disabledRegenerationTooltips() {
        ItemStack core = ConfigItems.WAND_ROD_ICE.getItem();
        ItemStack assembled = new ItemStack(ConfigItems.itemWandCasting);
        ((thaumcraft.common.items.wands.ItemWandCasting) assembled.func_77973_b()).setRod(assembled, ConfigItems.WAND_ROD_ICE);
        String nativeRegen = StatCollector.func_74838_a("salisarcana:wand_rod.special.ice");
        List<String> nativeCore = tooltip(core);
        List<String> nativeWand = tooltip(assembled);
        check(nativeCore.contains(nativeRegen), "baseline Icy Rod regeneration description");
        List<String> expectedCore = new ArrayList<>(nativeCore);
        expectedCore.remove(nativeRegen);
        List<String> expectedWand = new ArrayList<>(nativeWand);
        expectedWand.remove(nativeRegen);

        for (int cycle = 0; cycle < 3; cycle++) {
            Runnable undo = WandComponentStatsRegistry.disableRegeneration("ice");
            try {
                check(tooltip(core).equals(expectedCore), "disabled Icy Rod hides regeneration without changing other lines");
                check(tooltip(assembled).equals(expectedWand), "assembled disabled core adds no regeneration status line");
                check(WandComponentStatsRegistry.getCoreRegeneration("ice").isEmpty(), "tooltip does not change disabled regeneration rule");
                configure(false);
                try {
                    check(tooltip(core).equals(nativeCore), "disabled feature restores native regeneration description");
                } finally {
                    configure(true);
                }
                check(tooltip(core).equals(expectedCore), "reenabled feature hides disabled regeneration again");
            } finally {
                undo.run();
            }
            check(tooltip(core).equals(nativeCore), "undo restores native Icy Rod description");
            check(tooltip(assembled).equals(nativeWand), "undo restores assembled tooltip");
        }

        Runnable custom = WandComponentStatsRegistry.setRegeneration("ice", Aspect.WATER, 40, 0.5, 20);
        try {
            List<String> customCore = tooltip(core);
            List<String> customWand = tooltip(assembled);
            check(contains(customCore, "40 ticks"), "active custom regeneration still shown on core");
            check(contains(customWand, "40 ticks"), "active custom regeneration still shown on assembled wand");
            Object target = WandComponentStatsRegistry.castingKey(assembled);
            Runnable undo = WandComponentStatsRegistry.disableRegeneration(target);
            try {
                check(tooltip(assembled).equals(expectedWand), "casting-only disabled regeneration adds no status line");
                check(tooltip(core).equals(customCore), "casting-only rule leaves loose core description unchanged");
            } finally {
                undo.run();
            }
            check(tooltip(assembled).equals(customWand), "undo casting-only disable restores custom description");
        } finally {
            custom.run();
        }
    }

    private List<String> tooltip(ItemStack stack) {
        List<String> lines = new ArrayList<>();
        MinecraftForge.EVENT_BUS.post(new ItemTooltipEvent(stack.func_77946_l(), null, lines, false));
        System.out.println("TD_TOOLTIP " + lines);
        return lines;
    }

    private boolean contains(List<String> lines, String part) {
        for (String line : lines) if (line.contains(part)) return true;
        return false;
    }

    private void configure(boolean enabled) {
        Config.getRawConfig().get("features.wandComponentStats", "enabled", true).set(enabled);
        Config.getRawConfig().save();
        ThaumicDabblery.proxy.onConfigReload();
    }

    private void check(boolean result, String description) {
        if (!result) throw new AssertionError(description);
        checks++;
    }
}
