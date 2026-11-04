package org.fentanylsolutions.thaumicdabblery.feature.cyclingpages;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.ShapedRecipes;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.ThaumcraftApiHelper;
import thaumcraft.api.crafting.CrucibleRecipe;
import thaumcraft.api.crafting.IArcaneRecipe;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.api.crafting.ShapedArcaneRecipe;
import thaumcraft.api.crafting.ShapelessArcaneRecipe;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchCategoryList;
import thaumcraft.api.research.ResearchItem;
import thaumcraft.api.research.ResearchPage;

/**
 * A native Thaumcraft multi-recipe page. Thaumcraft's book shows one array entry per second, as on the Balanced Shard
 * page; this subclass only adds output tracking for recipe links.
 */
public final class CyclingRecipePage extends ResearchPage {

    public enum Kind {

        CRAFTING("crafting", PageType.NORMAL_CRAFTING),
        ARCANE("arcane", PageType.ARCANE_CRAFTING),
        CRUCIBLE("crucible", PageType.CRUCIBLE_CRAFTING),
        INFUSION("infusion", PageType.INFUSION_CRAFTING);

        public final String label;
        private final PageType pageType;

        Kind(String label, PageType pageType) {
            this.label = label;
            this.pageType = pageType;
        }

        private Object[] newArray(int size) {
            switch (this) {
                case CRAFTING:
                    return new IRecipe[size];
                case ARCANE:
                    return new IArcaneRecipe[size];
                case CRUCIBLE:
                    // ThaumcraftApi only links crucible arrays when the array type is CrucibleRecipe[].
                    return new CrucibleRecipe[size];
                default:
                    return new InfusionRecipe[size];
            }
        }

        private List<?> source() {
            return this == CRAFTING ? CraftingManager.getInstance()
                .getRecipeList() : ThaumcraftApi.getCraftingRecipes();
        }

        /** Returns the recipe's item output, or null when the object is not a recipe of this kind. */
        private ItemStack output(Object recipe) {
            switch (this) {
                case CRAFTING:
                    return recipe instanceof IRecipe ? ((IRecipe) recipe).getRecipeOutput() : null;
                case ARCANE:
                    return recipe instanceof IArcaneRecipe ? ((IArcaneRecipe) recipe).getRecipeOutput() : null;
                case CRUCIBLE:
                    return recipe instanceof CrucibleRecipe ? ((CrucibleRecipe) recipe).getRecipeOutput() : null;
                default:
                    if (!(recipe instanceof InfusionRecipe)) return null;
                    Object output = ((InfusionRecipe) recipe).getRecipeOutput();
                    return output instanceof ItemStack ? (ItemStack) output : null;
            }
        }

        /** Mirrors the recipe classes GuiResearchRecipe can draw; others would leave blank cycle steps. */
        private boolean drawable(Object recipe) {
            switch (this) {
                case CRAFTING:
                    return recipe instanceof ShapedRecipes || recipe instanceof ShapelessRecipes
                        || recipe instanceof ShapedOreRecipe
                        || recipe instanceof ShapelessOreRecipe;
                case ARCANE:
                    return recipe instanceof ShapedArcaneRecipe || recipe instanceof ShapelessArcaneRecipe;
                default:
                    return true;
            }
        }
    }

    /** Result of collecting recipes for a list of requested outputs. */
    public static final class Selection {

        public final List<Object> recipes = new ArrayList<>();
        public final List<ItemStack> unmatched = new ArrayList<>();
        public int undrawable;
    }

    private static final Set<CyclingRecipePage> ATTACHED = Collections
        .newSetFromMap(new IdentityHashMap<CyclingRecipePage, Boolean>());

    public final Kind kind;
    private ItemStack[] outputs = new ItemStack[0];

    /**
     * Creates a page that is blank until {@link #setRecipes} supplies its recipes. Some MineTweaker versions add
     * crafting
     * recipes only after every script has run, so pages are filled from the final recipe lists.
     */
    public CyclingRecipePage(Kind kind) {
        super("");
        this.kind = kind;
    }

    /** Replaces the cycled recipes. The list must not be empty: Thaumcraft's renderer cannot draw an empty array. */
    public void setRecipes(List<Object> recipes) {
        if (recipes.isEmpty()) throw new IllegalArgumentException("cycling pages need at least one recipe");
        Object[] array = recipes.toArray(kind.newArray(recipes.size()));
        ItemStack[] produced = new ItemStack[array.length];
        for (int i = 0; i < array.length; i++) produced[i] = kind.output(array[i]);
        outputs = produced;
        recipe = array;
        text = null;
        type = kind.pageType;
    }

    public boolean hasRecipes() {
        return recipe != null;
    }

    public Object[] recipes() {
        return recipe == null ? new Object[0] : (Object[]) recipe;
    }

    /** Item and metadata match, as in Thaumcraft's own lookup; {@code exactTag} also requires equal NBT. */
    public boolean produces(ItemStack stack, boolean exactTag) {
        if (stack == null) return false;
        for (ItemStack output : outputs) {
            if (output != null && output.isItemEqual(stack)
                && (!exactTag || ItemStack.areItemStackTagsEqual(output, stack))) return true;
        }
        return false;
    }

    /**
     * Collects drawable recipes of {@code kind}, grouped by the order of {@code wanted} and then registry order. A
     * wanted stack with wildcard metadata matches every variant; one with NBT requires an exact tag match.
     */
    public static Selection select(Kind kind, List<ItemStack> wanted) {
        Selection selection = new Selection();
        Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
        Set<Object> skipped = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
        List<?> source = kind.source();
        for (ItemStack target : wanted) {
            boolean found = false;
            for (Object candidate : source) {
                ItemStack output = kind.output(candidate);
                if (!matches(target, output)) continue;
                found = true;
                if (!kind.drawable(candidate)) {
                    skipped.add(candidate);
                } else if (seen.add(candidate)) {
                    selection.recipes.add(candidate);
                }
            }
            if (!found) selection.unmatched.add(target);
        }
        selection.undrawable = skipped.size();
        return selection;
    }

    static boolean matches(ItemStack wanted, ItemStack output) {
        if (output == null || output.getItem() == null || output.getItem() != wanted.getItem()) return false;
        if (wanted.getItemDamage() != OreDictionary.WILDCARD_VALUE && wanted.getItemDamage() != output.getItemDamage())
            return false;
        return !wanted.hasTagCompound() || ItemStack.areItemStackTagsEqual(wanted, output);
    }

    public static void attach(CyclingRecipePage page) {
        synchronized (ATTACHED) {
            ATTACHED.add(page);
        }
    }

    public static void detach(CyclingRecipePage page) {
        synchronized (ATTACHED) {
            ATTACHED.remove(page);
        }
    }

    /**
     * Finds a cycling page to open for {@code stack}. With {@code exactOnly}, only pages with an exactly matching
     * tagged
     * output qualify: Thaumcraft's own lookup ignores NBT, so it cannot distinguish scripted variants of one item.
     * Otherwise exact matches are preferred, then item and metadata alone, as Thaumcraft compares them.
     */
    public static Object[] findReference(EntityPlayer player, ItemStack stack, boolean exactOnly) {
        if (player == null || stack == null || stack.getItem() == null) return null;
        if (exactOnly && !stack.hasTagCompound()) return null;
        synchronized (ATTACHED) {
            if (ATTACHED.isEmpty()) return null;
        }
        String name = player.getCommandSenderName();
        Object[] exact = scan(name, stack, true);
        return exact != null || exactOnly ? exact : scan(name, stack, false);
    }

    private static Object[] scan(String player, ItemStack stack, boolean exactTag) {
        for (ResearchCategoryList category : ResearchCategories.researchCategories.values()) {
            for (ResearchItem research : category.research.values()) {
                ResearchPage[] pages = research.getPages();
                if (pages == null) continue;
                for (int i = 0; i < pages.length; i++) {
                    if (pages[i] instanceof CyclingRecipePage
                        && ((CyclingRecipePage) pages[i]).produces(stack, exactTag)
                        && ThaumcraftApiHelper.isResearchComplete(player, research.key)) {
                        return new Object[] { research.key, i };
                    }
                }
            }
        }
        return null;
    }
}
