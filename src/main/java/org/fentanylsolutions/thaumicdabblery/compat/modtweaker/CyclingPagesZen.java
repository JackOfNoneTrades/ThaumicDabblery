package org.fentanylsolutions.thaumicdabblery.compat.modtweaker;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.fentanylsolutions.thaumicdabblery.feature.cyclingpages.CyclingRecipePage;
import org.fentanylsolutions.thaumicdabblery.feature.cyclingpages.CyclingRecipePage.Kind;
import org.fentanylsolutions.thaumicdabblery.feature.cyclingpages.CyclingRecipePage.Selection;

import cpw.mods.fml.relauncher.ReflectionHelper;
import minetweaker.IUndoableAction;
import minetweaker.MineTweakerAPI;
import minetweaker.MineTweakerImplementationAPI;
import minetweaker.api.item.IItemStack;
import minetweaker.api.minecraft.MineTweakerMC;
import stanhebben.zenscript.annotations.ZenExpansion;
import stanhebben.zenscript.annotations.ZenMethodStatic;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchItem;
import thaumcraft.api.research.ResearchPage;

/** Adds Thaumcraft's native cycling multi-recipe pages to either ModTweaker fork's research namespace. */
@ZenExpansion("mods.thaumcraft.Research")
public final class CyclingPagesZen {

    private static final List<AddCyclingPage> ACTIVE = new ArrayList<>();

    private CyclingPagesZen() {}

    public static void register() {
        MineTweakerAPI.registerClass(CyclingPagesZen.class);
        MineTweakerImplementationAPI.onPostReload(event -> refreshRecipes());
    }

    @ZenMethodStatic
    public static void addCyclingCraftingPage(String key, IItemStack[] outputs) {
        add(Kind.CRAFTING, key, outputs);
    }

    @ZenMethodStatic
    public static void addCyclingArcanePage(String key, IItemStack[] outputs) {
        add(Kind.ARCANE, key, outputs);
    }

    @ZenMethodStatic
    public static void addCyclingCruciblePage(String key, IItemStack[] outputs) {
        add(Kind.CRUCIBLE, key, outputs);
    }

    @ZenMethodStatic
    public static void addCyclingInfusionPage(String key, IItemStack[] outputs) {
        add(Kind.INFUSION, key, outputs);
    }

    private static void add(Kind kind, String key, IItemStack[] outputs) {
        String prefix = "Cannot add cycling " + kind.label + " page";
        if (key == null || key.trim()
            .isEmpty()) {
            MineTweakerAPI.logError(prefix + ": research key must not be empty");
            return;
        }
        if (outputs == null || outputs.length == 0) {
            MineTweakerAPI.logError(prefix + " to " + key + ": list at least one output item");
            return;
        }
        List<ItemStack> wanted = new ArrayList<>(outputs.length);
        for (IItemStack output : outputs) {
            ItemStack stack = output == null ? null : MineTweakerMC.getItemStack(output);
            if (stack == null || stack.getItem() == null || stack.getItemDamage() < 0) {
                MineTweakerAPI.logError(prefix + " to " + key + ": outputs must be valid items, without null entries");
                return;
            }
            stack = stack.copy();
            stack.stackSize = 1;
            wanted.add(stack);
        }
        MineTweakerAPI.apply(new AddCyclingPage(kind, key, wanted));
    }

    /**
     * Fills pages from the final recipe lists. GTNH CraftTweaker adds crafting recipes only after every script has run,
     * and later script lines may add or remove recipes, so selection and reporting happen here rather than when the
     * page call runs.
     */
    private static void refreshRecipes() {
        for (AddCyclingPage action : new ArrayList<>(ACTIVE)) {
            if (!action.isAttached()) continue;
            Selection selection = CyclingRecipePage.select(action.kind, action.wanted);
            if (!action.reported) {
                action.reported = true;
                action.report(selection);
            }
            if (selection.recipes.isEmpty()) {
                MineTweakerAPI.logError(
                    "Cannot add cycling " + action.kind.label
                        + " page to "
                        + action.key
                        + ": no drawable recipe produces the listed items after scripts finished");
                action.removePage();
            } else {
                action.page.setRecipes(selection.recipes);
            }
        }
        if (!ACTIVE.isEmpty()) clearRecipeLinks();
    }

    private static void clearRecipeLinks() {
        Map<?, ?> cache = ReflectionHelper.getPrivateValue(ThaumcraftApi.class, null, "keyCache");
        cache.clear();
    }

    private static String itemName(ItemStack stack) {
        Object name = Item.itemRegistry.getNameForObject(stack.getItem());
        return "<" + name + (stack.getItemDamage() == 32767 ? ":*" : ":" + stack.getItemDamage()) + ">";
    }

    private static final class AddCyclingPage implements IUndoableAction {

        private final Kind kind;
        private final String key;
        private final List<ItemStack> wanted;
        private ResearchItem research;
        private CyclingRecipePage page;
        private ResearchPage[] originalPages;
        private boolean reported;

        private AddCyclingPage(Kind kind, String key, List<ItemStack> wanted) {
            this.kind = kind;
            this.key = key;
            this.wanted = wanted;
        }

        @Override
        public void apply() {
            page = null;
            research = ResearchCategories.getResearch(key);
            if (research == null) {
                MineTweakerAPI.logError("Cannot add cycling " + kind.label + " page to " + key + ": missing research");
                return;
            }
            originalPages = research.getPages();
            page = new CyclingRecipePage(kind);
            reported = false;
            // Fill immediately when possible; scripts finishing fills or removes the page from the final recipe lists.
            Selection selection = CyclingRecipePage.select(kind, wanted);
            if (!selection.recipes.isEmpty()) page.setRecipes(selection.recipes);
            ResearchPage[] pages = originalPages == null ? new ResearchPage[1]
                : Arrays.copyOf(originalPages, originalPages.length + 1);
            pages[pages.length - 1] = page;
            research.setPages(pages);
            CyclingRecipePage.attach(page);
            ACTIVE.add(this);
            clearRecipeLinks();
        }

        private void report(Selection selection) {
            for (ItemStack missing : selection.unmatched) MineTweakerAPI
                .logWarning("Cycling " + kind.label + " page for " + key + ": no recipe produces " + itemName(missing));
            if (selection.undrawable > 0) MineTweakerAPI.logWarning(
                "Cycling " + kind.label
                    + " page for "
                    + key
                    + ": skipped "
                    + selection.undrawable
                    + " matching recipe(s) that the Thaumonomicon cannot draw");
        }

        private boolean isAttached() {
            return page != null && ResearchCategories.getResearch(key) == research
                && research.getPages() != null
                && Arrays.asList(research.getPages())
                    .contains(page);
        }

        private void removePage() {
            if (page == null) return;
            CyclingRecipePage.detach(page);
            if (research.getPages() == null) return;
            List<ResearchPage> pages = new ArrayList<>(Arrays.asList(research.getPages()));
            if (!pages.remove(page)) return;
            // Preserve the exact original array (including null) when no intervening page changes remain.
            if (Arrays.equals(
                pages.toArray(new ResearchPage[0]),
                originalPages == null ? new ResearchPage[0] : originalPages)) {
                research.setPages(originalPages);
            } else {
                research.setPages(pages.toArray(new ResearchPage[0]));
            }
            clearRecipeLinks();
        }

        @Override
        public void undo() {
            removePage();
            ACTIVE.remove(this);
        }

        @Override
        public boolean canUndo() {
            return true;
        }

        @Override
        public String describe() {
            return "Adding cycling " + kind.label + " research page to " + key;
        }

        @Override
        public String describeUndo() {
            return "Removing cycling " + kind.label + " research page from " + key;
        }

        @Override
        public Object getOverrideKey() {
            return null;
        }
    }
}
