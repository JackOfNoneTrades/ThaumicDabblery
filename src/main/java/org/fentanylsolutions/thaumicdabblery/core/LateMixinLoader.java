package org.fentanylsolutions.thaumicdabblery.core;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.minecraft.launchwrapper.Launch;

import org.fentanylsolutions.thaumicdabblery.ThaumicDabblery;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import com.gtnewhorizon.gtnhmixins.ILateMixinLoader;
import com.gtnewhorizon.gtnhmixins.LateMixin;

import cpw.mods.fml.relauncher.FMLLaunchHandler;
import cpw.mods.fml.relauncher.IFMLLoadingPlugin;

@SuppressWarnings("unused")
@LateMixin
@IFMLLoadingPlugin.MCVersion("1.7.10")
public class LateMixinLoader implements ILateMixinLoader {

    @Override
    public String getMixinConfig() {
        return "mixins." + ThaumicDabblery.MODID + ".late.json";
    }

    @Override
    public List<String> getMixins(Set<String> loadedMods) {
        List<String> mixins = new ArrayList<>();
        if (loadedMods.contains("MineTweaker3")) mixins.add("minetweaker.MixinScriptProviderMemory");
        if (loadedMods.contains("gadomancy")) {
            mixins.add("gadomancy.MixinAuraEffectHandler");
            mixins.add("gadomancy.AuraEffectHandlerInvoker");
        }
        if (loadedMods.contains("Baubles|Expanded")) {
            mixins.add("baubles.MixinSlotBauble");
            mixins.add("baubles.MixinInventoryBaubles");
            mixins.add("baubles.MixinContainerPlayerExpanded");
            mixins.add("baubles.MixinBaubleItemHelper");
            if (FMLLaunchHandler.side()
                .isClient()) mixins.add("baubles.MixinGuiPlayerExpanded");
            if (loadedMods.contains("WitchingGadgets")) {
                boolean expanded = hasExpandedWitchingGadgets();
                mixins.add("witchinggadgets.MixinPlayerTickBaubleSlots");
                mixins.add("witchinggadgets.FocusPouchAccessor");
                mixins.add("witchinggadgets.MixinFocusPouchBaubleSlots");
                if (FMLLaunchHandler.side()
                    .isClient()) mixins.add("witchinggadgets.MixinFovBaubleSlots");
                if (expanded) {
                    mixins.add("witchinggadgets.MixinUtilitiesBaubles");
                    mixins.add("witchinggadgets.MixinEventHandlerBaubleSlots");
                    mixins.add("witchinggadgets.MixinCommonProxyBaubleSlots");
                    mixins.add("witchinggadgets.MixinKamaBaubleSlots");
                    if (FMLLaunchHandler.side()
                        .isClient()) {
                        mixins.add("witchinggadgets.MixinKeyHandlerBaubleSlots");
                        mixins.add("witchinggadgets.MixinClientProxyBaubleSlots");
                        mixins.add("witchinggadgets.MixinItemCloakBaubleSlots");
                    }
                } else if (loadedMods.contains("TravellersGear")) {
                    mixins.add("witchinggadgets.legacy.MixinUtilitiesBaubles");
                    mixins.add("witchinggadgets.legacy.MixinEventHandlerBaubleSlots");
                    mixins.add("witchinggadgets.legacy.MixinItemCloakBauble");
                    mixins.add("witchinggadgets.legacy.MixinCommonProxyBaubleSlots");
                    mixins.add("witchinggadgets.legacy.MixinTravellersEvents");
                    mixins.add("witchinggadgets.legacy.MixinTravellersAbility");
                    if (FMLLaunchHandler.side()
                        .isClient()) {
                        mixins.add("witchinggadgets.legacy.MixinKeyHandlerBaubleSlots");
                        mixins.add("witchinggadgets.legacy.MixinClientProxyBaubleSlots");
                        mixins.add("witchinggadgets.legacy.MixinTravellersAbilityList");
                    }
                }
            }
        }
        if (loadedMods.contains("Thaumcraft")) {
            mixins.add("thaumcraft.MixinAllScanHistory");
            mixins.add("thaumcraft.MixinCustomWarpEvents");
            mixins.add("thaumcraft.MixinWarpResearchFeedback");
            mixins.add("thaumcraft.MixinPrimalAspectLists");
            mixins.add("thaumcraft.MixinPrimalRod");
            mixins.add("thaumcraft.MixinPrimalKnowledge");
            mixins.add("thaumcraft.MixinPrimalResearch");
            mixins.add("thaumcraft.MixinPrimalScan");
            mixins.add("thaumcraft.MixinAspectCombination");
            mixins.add("thaumcraft.MixinNativePrimalCosts");
            mixins.add("thaumcraft.MixinChampionSpawns");
            mixins.add("thaumcraft.MixinAuraNodeGeneration");
            mixins.add("thaumcraft.MixinSilverwoodNodes");
            mixins.add("thaumcraft.MixinItemWandCasting");
            mixins.add("thaumcraft.MixinItemWandCastingStats");
            mixins.add("thaumcraft.MixinArcaneWandRecipeCost");
            mixins.add("thaumcraft.MixinWandManager");
            mixins.add("thaumcraft.MixinEventHandlerRunic");
            mixins.add("thaumcraft.MixinInfusionRunicAugmentRecipe");
            mixins.add("thaumcraft.ResearchItemAccessor");
            mixins.add("thaumcraft.MixinResearchManager");
            mixins.add("thaumcraft.MixinScanManager");
            mixins.add("thaumcraft.MixinPortableHoleAim");
            if (FMLLaunchHandler.side()
                .isClient()) {
                mixins.add("thaumcraft.MixinAllScanSources");
                mixins.add("thaumcraft.MixinPrimalWorkbench");
                mixins.add("thaumcraft.MixinPrimalWandTooltip");
                mixins.add("thaumcraft.MixinPrimalWandHud");
                mixins.add("thaumcraft.MixinPrimalSyncPacket");
                mixins.add("thaumcraft.MixinPrimalDiscoveryPacket");
                mixins.add("thaumcraft.MixinPrimalPoolPacket");
                mixins.add("thaumcraft.MixinGuiResearchBrowser");
                mixins.add("thaumcraft.MixinConstructResearchPage");
            }
            if (loadedMods.contains("modtweaker2")) {
                mixins.add("thaumcraft.MixinResearchCategories");
                mixins.add("thaumcraft.MixinTileFocalManipulator");
                mixins.add("thaumcraft.MixinCyclingRecipeLinks");
                if (FMLLaunchHandler.side()
                    .isClient()) {
                    mixins.add("thaumcraft.MixinGuiFocalManipulator");
                    mixins.add("thaumcraft.MixinResearchEditorBrowser");
                    mixins.add("thaumcraft.MixinCyclingRecipeIndex");
                }
                mixins.add("modtweaker.MixinAddPage");
                mixins.add("modtweaker.MixinAddPrereq");
                mixins.add("modtweaker.MixinClearPrereqs");
                if (hasModTweakerMoveResearchHelper()) {
                    mixins.add("modtweaker.MixinMoveResearch");
                } else {
                    mixins.add("modtweaker.MixinMoveResearchLegacy");
                }
                mixins.add("modtweaker.MixinOrphanResearch");
                mixins.add("modtweaker.MixinRemoveResearch");
                mixins.add("modtweaker.MixinRemoveTab");
                mixins.add("modtweaker.MixinAddTab");
                mixins.add("modtweaker.MixinSetResearch");
            }
            if (loadedMods.contains("tc4tweak")) {
                mixins.add("tc4tweaks.MixinGetResearch");
                if (FMLLaunchHandler.side()
                    .isClient()) {
                    mixins.add("tc4tweaks.MixinResearchCompletionCounter");
                    mixins.add("tc4tweaks.MixinResearchEditorSearch");
                }
            }
            if (loadedMods.contains("thaumicbases")) {
                mixins.add("thaumicbases.MixinItemCastingBracelet");
                mixins.add("thaumicbases.MixinBraceletCapacity");
            }
            if (loadedMods.contains("ThaumicConcilium")) {
                mixins.add("thaumicconcilium.MixinBraceletCapacity");
            }
            if (loadedMods.contains("salisarcana")) {
                mixins.add("salisarcana.MixinWandReplacementBracelets");
                if (FMLLaunchHandler.side()
                    .isClient()) {
                    mixins.add("salisarcana.MixinWandPartTooltipEventHandler");
                    if (loadedMods.contains("NotEnoughItems") && loadedMods.contains("aspectrecipeindex"))
                        mixins.add("salisarcana.MixinWandReplacementNeiBracelets");
                }
            }
            if (loadedMods.contains("WitchingGadgets") && FMLLaunchHandler.side()
                .isClient()) {
                mixins.add("witchinggadgets.MixinClientEventHandler");
                mixins.add("witchinggadgets.MixinPacketClientNotifier");
                mixins.add("witchinggadgets.MixinMessageClientNotifierHandler");
            }
        }
        if (loadedMods.contains("ThaumicTinkerer")) {
            mixins.add("thaumictinkerer.MixinTileEnchanter");
            if (hasTinkererPacketTile()) {
                mixins.add("thaumictinkerer.MixinPacketEnchanterAddEnchant");
                mixins.add("thaumictinkerer.MixinPacketEnchanterStartWorking");
            } else {
                mixins.add("thaumictinkerer.MixinPacketEnchanterAddEnchantContainer");
                mixins.add("thaumictinkerer.MixinPacketEnchanterStartWorkingContainer");
            }
            if (FMLLaunchHandler.side()
                .isClient()) mixins.add("thaumictinkerer.MixinGuiEnchanting");
        }
        if (loadedMods.contains("ThaumicHorizons")) {
            mixins.add("thaumichorizons.MixinTileVatCreatureRecipes");
            mixins.add("thaumichorizons.MixinItemInfusionCheatTargets");
            mixins.add("thaumichorizons.MixinTileSoulBeaconSkin");
            mixins.add("thaumichorizons.MixinTileVatEffigySkin");
            mixins.add("thaumichorizons.MixinTileVatFacing");
            mixins.add("thaumichorizons.MixinTileVortexRecipes");
            if (FMLLaunchHandler.side()
                .isClient()) {
                mixins.add("thaumichorizons.MixinTileVatEffigyRender");
                mixins.add("thaumichorizons.MixinItemCorpseEffigyRender");
                mixins.add("thaumichorizons.MixinTileVatFacingRender");
                mixins.add("thaumichorizons.MixinTileVortexCraftingRender");
                mixins.add("thaumichorizons.MixinVortexResearchPage");
            }
        }
        if (loadedMods.contains("witchery")) {
            mixins.add("witchery.SpinningRecipeAccessor");
            mixins.add("witchery.MixinSpinningRegistry");
            mixins.add("witchery.MixinSpinningTile");
            mixins.add("witchery.BrazierRecipeAccessor");
            mixins.add("witchery.MixinBrazierRecipe");
            mixins.add("witchery.MixinBrazierTile");
            mixins.add("witchery.DistilleryRecipeAccessor");
            mixins.add("witchery.MixinDistilleryRegistry");
            mixins.add("witchery.MixinDistilleryTile");
            mixins.add("witchery.MixinDistilleryContainer");
            mixins.add("witchery.MixinDistilleryBook");
            mixins.add("witchery.KettleRecipeAccessor");
            mixins.add("witchery.MixinKettleRecipe");
            mixins.add("witchery.MixinKettleTile");
            mixins.add("witchery.MixinKettleCollection");
            mixins.add("witchery.BrewRegistryAccessor");
            mixins.add("witchery.CauldronRecipeAccessor");
            mixins.add("witchery.MixinCauldronRecipe");
            mixins.add("witchery.MixinCauldronCapture");
            mixins.add("witchery.MixinCauldronCompletion");
            mixins.add("witchery.MixinWitchesOven");
            mixins.add("witchery.MixinOvenContainer");
            if (loadedMods.contains("NotEnoughItems") && FMLLaunchHandler.side()
                .isClient()) {
                mixins.add("witchery.MixinOvenNEI");
                mixins.add("witchery.MixinCauldronNEI");
                mixins.add("witchery.MixinKettleNEI");
                mixins.add("witchery.MixinDistilleryNEI");
                mixins.add("witchery.MixinSpinningNEI");
            }
            mixins.add("witchery.RitualAccessor");
            mixins.add("witchery.SacrificeMultipleAccessor");
            mixins.add("witchery.SacrificeItemAccessor");
            mixins.add("witchery.SacrificeLivingAccessor");
        }
        if (loadedMods.contains("ThaumicHorizons") && loadedMods.contains("witchery")) {
            mixins.add("thaumichorizons.MixinItemInfusionSelfCheat");
            mixins.add("witchery.MixinItemMysticBranch");
            mixins.add("witchery.MixinPacketSpellPreparedHandler");
            if (FMLLaunchHandler.side()
                .isClient()) {
                mixins.add("thaumichorizons.MixinGuiVat");
                mixins.add("thaumichorizons.MixinItemInfusionSelfCheatClient");
            }
        }
        return mixins;
    }

    private static boolean hasExpandedWitchingGadgets() {
        try (InputStream input = Launch.classLoader
            .getResourceAsStream("witchinggadgets/common/items/baubles/ItemMagicalBaubles.class")) {
            if (input == null) return false;
            final boolean[] found = { false };
            new ClassReader(input).accept(new ClassVisitor(Opcodes.ASM5) {

                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions) {
                    if ("getBaubleTypes".equals(name)) found[0] = true;
                    return null;
                }
            }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            return found[0];
        } catch (IOException exception) {
            throw new IllegalStateException("Could not inspect Witching Gadgets bauble layout", exception);
        }
    }

    /** GTNH Tinkerer 2.13.1 removed PacketTile; enchanter packets now act on the player's open container. */
    private static boolean hasTinkererPacketTile() {
        String resource = "thaumic/tinkerer/common/network/packet/PacketEnchanterAddEnchant.class";
        try (InputStream input = Launch.classLoader.getResourceAsStream(resource)) {
            if (input == null) {
                throw new IllegalStateException("Could not inspect Thaumic Tinkerer enchanter packet bytecode");
            }

            boolean found = "thaumic/tinkerer/common/network/packet/PacketTile"
                .equals(new ClassReader(input).getSuperName());
            ThaumicDabblery.LOG
                .info("Detected {} Thaumic Tinkerer enchanter packet layout", found ? "PacketTile" : "open-container");
            return found;
        } catch (IOException exception) {
            throw new IllegalStateException("Could not inspect Thaumic Tinkerer enchanter packet bytecode", exception);
        }
    }

    private static boolean hasModTweakerMoveResearchHelper() {
        String resource = "modtweaker2/mods/thaumcraft/research/MoveResearch.class";
        try (InputStream input = Launch.classLoader.getResourceAsStream(resource)) {
            if (input == null) {
                throw new IllegalStateException("Could not inspect ModTweaker MoveResearch bytecode");
            }

            final boolean[] found = { false };
            new ClassReader(input).accept(new ClassVisitor(Opcodes.ASM5) {

                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature,
                    String[] exceptions) {
                    if ("moveResearchItem".equals(name)) {
                        found[0] = true;
                    }
                    return null;
                }
            }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            ThaumicDabblery.LOG
                .info("Detected {} ModTweaker MoveResearch layout", found[0] ? "helper-based" : "legacy inline");
            return found[0];
        } catch (IOException exception) {
            throw new IllegalStateException("Could not inspect ModTweaker MoveResearch bytecode", exception);
        }
    }
}
