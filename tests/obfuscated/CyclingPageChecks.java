package tdtest;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

import com.mojang.authlib.GameProfile;
import cpw.mods.fml.common.FMLCommonHandler;
import minetweaker.MineTweakerAPI;
import minetweaker.MineTweakerImplementationAPI;
import minetweaker.api.logger.MTLogger;
import minetweaker.runtime.ILogger;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.management.ItemInWorldManager;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.*;
import net.minecraft.launchwrapper.Launch;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;
import org.fentanylsolutions.thaumicdabblery.feature.cyclingpages.CyclingRecipePage;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.*;
import thaumcraft.api.crafting.*;
import thaumcraft.api.research.*;
import thaumcraft.common.Thaumcraft;

/** Common obfuscated-runtime checks for scripted cycling recipe pages. */
public final class CyclingPageChecks {

    public int checks;
    public final List<String> errors = new ArrayList<>();
    public final List<String> warnings = new ArrayList<>();
    static final String[] ELEMENTS = { "aer", "ignis", "aqua", "terra", "ordo", "perditio" };
    static final String PROBE_PLAYER = "TDCycleProbe";
    private static final Path VALIDATION = Paths.get("scripts/zz-cycling-validation.zs");

    public void check(boolean value, String message) {
        checks++;
        if (!value) throw new AssertionError(message);
    }

    // ---- items -------------------------------------------------------------------------------------------------

    static Item item(String mod, String name) {
        Item item = (Item) Item.field_150901_e.func_82594_a(mod + ":" + name);
        if (item == null) throw new AssertionError("missing item " + mod + ":" + name);
        return item;
    }

    public static ItemStack tc(String name, int meta) { return new ItemStack(item("Thaumcraft", name), 1, meta); }
    public static ItemStack mc(String name, int meta) { return new ItemStack(item("minecraft", name), 1, meta); }

    public static ItemStack ring(int element) {
        String e = ELEMENTS[element];
        ItemStack stack = tc("ItemBaubleBlanks", 1);
        NBTTagCompound tag = new NBTTagCompound(), display = new NBTTagCompound();
        display.func_74778_a("Name", "Ring of " + Character.toUpperCase(e.charAt(0)) + e.substring(1));
        tag.func_74782_a("display", display);
        tag.func_74778_a("tdElement", e);
        stack.func_77982_d(tag);
        return stack;
    }

    static boolean same(ItemStack a, ItemStack b) {
        return a != null && b != null && a.func_77969_a(b) && ItemStack.func_77970_a(a, b);
    }

    // ---- independent oracle for the documented selection rules -------------------------------------------------

    static ItemStack output(String kind, Object recipe) {
        if (kind.equals("crafting")) return recipe instanceof IRecipe ? ((IRecipe) recipe).func_77571_b() : null;
        if (kind.equals("arcane")) return recipe instanceof IArcaneRecipe ? ((IArcaneRecipe) recipe).getRecipeOutput() : null;
        if (kind.equals("crucible")) return recipe instanceof CrucibleRecipe ? ((CrucibleRecipe) recipe).getRecipeOutput() : null;
        if (!(recipe instanceof InfusionRecipe)) return null;
        Object out = ((InfusionRecipe) recipe).getRecipeOutput();
        return out instanceof ItemStack ? (ItemStack) out : null;
    }

    static boolean drawable(String kind, Object recipe) {
        if (kind.equals("crafting")) return recipe instanceof ShapedRecipes || recipe instanceof ShapelessRecipes
            || recipe instanceof ShapedOreRecipe || recipe instanceof ShapelessOreRecipe;
        if (kind.equals("arcane")) return recipe instanceof ShapedArcaneRecipe || recipe instanceof ShapelessArcaneRecipe;
        return true;
    }

    static List<Object> expected(String kind, ItemStack... wanted) {
        List<?> source = kind.equals("crafting") ? CraftingManager.func_77594_a().func_77592_b() : ThaumcraftApi.getCraftingRecipes();
        List<Object> result = new ArrayList<>();
        for (ItemStack target : wanted) {
            for (Object recipe : source) {
                ItemStack out = output(kind, recipe);
                if (out == null || out.func_77973_b() != target.func_77973_b()) continue;
                if (target.func_77960_j() != 32767 && target.func_77960_j() != out.func_77960_j()) continue;
                if (target.func_77942_o() && !ItemStack.func_77970_a(target, out)) continue;
                if (!drawable(kind, recipe)) continue;
                boolean dup = false;
                for (Object r : result) dup |= r == recipe;
                if (!dup) result.add(recipe);
            }
        }
        return result;
    }

    static int undrawable(String kind, ItemStack target) {
        List<?> source = kind.equals("crafting") ? CraftingManager.func_77594_a().func_77592_b() : ThaumcraftApi.getCraftingRecipes();
        int count = 0;
        for (Object recipe : source) {
            ItemStack out = output(kind, recipe);
            if (out != null && out.func_77969_a(target) && !drawable(kind, recipe)) count++;
        }
        return count;
    }

    /** Warnings the fixture legitimately produces, such as Salis Arcana's undrawable order-insensitive Primal Charm recipe. */
    private List<String> unexpected(List<String> log, String... keys) {
        int charm = undrawable("arcane", tc("ItemResource", 15));
        List<String> left = new ArrayList<>(log);
        for (String key : keys) {
            String skip = "Cycling arcane page for " + key + ": skipped " + charm + " matching recipe(s) that the Thaumonomicon cannot draw";
            if (charm > 0) check(left.remove(skip), "addon's undrawable charm recipe reported for " + key + ": " + log);
        }
        return left;
    }

    // ---- research helpers --------------------------------------------------------------------------------------

    static ResearchItem research(String key) { return ResearchCategories.getResearch(key); }

    CyclingRecipePage cycling(ResearchItem owner, int index, String kind) {
        check(owner.getPages() != null && owner.getPages().length > index, owner.key + " has page " + index + "; errors " + errors + ", warnings " + warnings);
        ResearchPage page = owner.getPages()[index];
        check(page instanceof CyclingRecipePage, owner.key + " page " + index + " is a cycling page");
        CyclingRecipePage cycling = (CyclingRecipePage) page;
        Class<?> array = kind.equals("crafting") ? IRecipe[].class : kind.equals("arcane") ? IArcaneRecipe[].class
            : kind.equals("crucible") ? CrucibleRecipe[].class : InfusionRecipe[].class;
        ResearchPage.PageType type = kind.equals("crafting") ? ResearchPage.PageType.NORMAL_CRAFTING
            : kind.equals("arcane") ? ResearchPage.PageType.ARCANE_CRAFTING
            : kind.equals("crucible") ? ResearchPage.PageType.CRUCIBLE_CRAFTING : ResearchPage.PageType.INFUSION_CRAFTING;
        check(cycling.type == type, owner.key + " page " + index + " has native " + kind + " page type");
        check(cycling.recipe != null && cycling.recipe.getClass() == array, owner.key + " page " + index + " uses native " + kind + " array type");
        check(cycling.recipeOutput == null && cycling.text == null, "array page leaves single-recipe fields empty");
        check(cycling.recipes().length > 0, "cycling page is never empty");
        return cycling;
    }

    void same(CyclingRecipePage page, List<Object> expected, String message) {
        Object[] actual = page.recipes();
        boolean equal = actual.length == expected.size();
        for (int i = 0; equal && i < actual.length; i++) equal = actual[i] == expected.get(i);
        check(equal, message + " (expected " + expected.size() + ", got " + actual.length + ")");
    }

    // ---- fixture -----------------------------------------------------------------------------------------------

    public void baseline() {
        ResearchItem rings = research("TD_ELEMENTAL_RINGS");
        check(rings != null, "fixture compiled against the Research expansion");
        check(rings.getPages().length == 4 && rings.getPages()[0].type == ResearchPage.PageType.TEXT, "rings page layout");
        check(rings.isAutoUnlock(), "rings demo unlocks automatically");

        CyclingRecipePage infusion = cycling(rings, 1, "infusion");
        ItemStack[] wanted = new ItemStack[6];
        for (int i = 0; i < 6; i++) wanted[i] = ring(i);
        same(infusion, expected("infusion", wanted), "infusion page matches oracle");
        check(infusion.recipes().length == 6, "six elemental ring recipes");
        for (int i = 0; i < 6; i++) {
            InfusionRecipe recipe = (InfusionRecipe) infusion.recipes()[i];
            check(same((ItemStack) recipe.getRecipeOutput(), ring(i)), "ring " + i + " keeps listed order and exact NBT");
            check(recipe.getAspects().getAmount(Aspect.getAspect(ELEMENTS[i])) == 16, "ring " + i + " uses its own element");
            check(infusion.produces(ring(i), true), "page reports exact ring output " + i);
        }

        CyclingRecipePage crafting = cycling(rings, 2, "crafting");
        same(crafting, expected("crafting", tc("ItemBaubleBlanks", 32767)), "wildcard crafting page matches oracle");
        Set<Integer> metas = new HashSet<>();
        for (Object recipe : crafting.recipes()) metas.add(((IRecipe) recipe).func_77571_b().func_77960_j());
        check(metas.containsAll(Arrays.asList(0, 1, 2)), "wildcard collects mundane amulet, ring and belt");

        CyclingRecipePage crucible = cycling(rings, 3, "crucible");
        same(crucible, expected("crucible", tc("ItemShard", 6)), "crucible page matches oracle");
        CrucibleRecipe[] nativeShards = null;
        for (ResearchPage page : research("CRUCIBLE").getPages()) if (page.recipe instanceof CrucibleRecipe[]) nativeShards = (CrucibleRecipe[]) page.recipe;
        check(nativeShards != null && Arrays.equals(nativeShards, crucible.recipes()), "same six recipes, in order, as the native Balanced Shard page");

        ResearchItem charms = research("TD_CYCLE_CHARMS");
        check(charms != null && charms.getPages().length == 2, "charm page layout");
        CyclingRecipePage arcane = cycling(charms, 1, "arcane");
        same(arcane, expected("arcane", tc("ItemResource", 15), tc("ItemResource", 10)), "arcane page matches oracle");
        Object[] a = arcane.recipes();
        check(a.length == 3 && a[0] == research("BASICARTIFACE").getPages()[1].recipe, "native Primal Charm recipe first");
        check(a[1] instanceof ShapelessArcaneRecipe && ((IArcaneRecipe) a[1]).getRecipeOutput().func_77960_j() == 15, "scripted charm alternative second");
        check(a[2] == research("BASICARTIFACE").getPages()[5].recipe, "native Mirrored Glass recipe third");

        for (String key : new String[] { "CRUCIBLE", "BASICARTIFACE" })
            for (ResearchPage page : research(key).getPages()) check(!(page instanceof CyclingRecipePage), "native " + key + " pages untouched");
    }

    // ---- logging -----------------------------------------------------------------------------------------------

    private void installLogger() {
        ((MTLogger) MineTweakerAPI.getLogger()).addLogger(new ILogger() {
            public void logCommand(String message) {}
            public void logInfo(String message) {}
            public void logWarning(String message) { warnings.add(message); }
            public void logError(String message) { errors.add(message); }
            public void logError(String message, Throwable error) { errors.add(message); }
        });
    }

    private boolean logged(List<String> log, String fragment) {
        for (String line : log) if (line.contains(fragment)) return true;
        return false;
    }

    private void script(String source) throws Exception {
        errors.clear();
        warnings.clear();
        Files.write(VALIDATION, ("import mods.thaumcraft.Research;\n" + source).getBytes(StandardCharsets.UTF_8));
        MineTweakerImplementationAPI.reload();
    }

    private static String page(String kind, String key, String outputs) {
        String method = "addCycling" + Character.toUpperCase(kind.charAt(0)) + kind.substring(1) + "Page";
        return "Research." + method + "(\"" + key + "\", " + outputs + ");\n";
    }

    private static final String AER = "<Thaumcraft:ItemBaubleBlanks:1>.withTag({display: {Name: \"Ring of Aer\"}, tdElement: \"aer\"})";
    private static final String ADVANCED = "[<minecraft:dirt> | <minecraft:sand>, <minecraft:cobblestone>]";

    // ---- links -------------------------------------------------------------------------------------------------

    private Map<String, ArrayList<String>> completed() { return Thaumcraft.proxy.getCompletedResearch(); }

    private void grant(String... keys) { completed().put(PROBE_PLAYER, new ArrayList<>(Arrays.asList(keys))); }

    private EntityPlayer probePlayer() {
        WorldServer world = MinecraftServer.func_71276_C().func_71218_a(0);
        GameProfile profile = new GameProfile(UUID.nameUUIDFromBytes(PROBE_PLAYER.getBytes(StandardCharsets.UTF_8)), PROBE_PLAYER);
        // Constructed only for its name; it is never added to the world or given a connection.
        return new EntityPlayerMP(MinecraftServer.func_71276_C(), world, profile, new ItemInWorldManager(world));
    }

    void link(EntityPlayer player, ItemStack stack, String key, int page, String message) {
        Object[] ref = ThaumcraftApi.getCraftingRecipeKey(player, stack);
        if (key == null) {
            check(ref == null, message + " (expected no link, got " + (ref == null ? null : ref[0] + "#" + ref[1]) + ")");
        } else {
            check(ref != null && key.equals(ref[0]) && ((Integer) ref[1]) == page,
                message + " (expected " + key + "#" + page + ", got " + (ref == null ? null : ref[0] + "#" + ref[1]) + ")");
        }
    }

    private void links() {
        EntityPlayer player = probePlayer();
        check(PROBE_PLAYER.equals(player.func_70005_c_()), "fake player name");
        ItemStack aer = ring(0), plain = tc("ItemBaubleBlanks", 1), amulet = tc("ItemBaubleBlanks", 0);
        ItemStack foreign = plain.func_77946_l();
        NBTTagCompound tag = new NBTTagCompound();
        tag.func_74778_a("foo", "bar");
        foreign.func_77982_d(tag);
        try {
            grant();
            link(player, aer, null, 0, "no link without research");
            link(player, plain, null, 0, "plain ring has no link without research");
            grant("BASICARTIFACE");
            link(player, aer, "BASICARTIFACE", 3, "incomplete cycling research does not replace native link");
            grant("BASICARTIFACE", "TD_ELEMENTAL_RINGS");
            link(player, aer, "TD_ELEMENTAL_RINGS", 1, "exact tagged output opens cycling infusion page before NBT-blind native link");
            link(player, ring(3), "TD_ELEMENTAL_RINGS", 1, "every listed infusion output links");
            link(player, plain, "BASICARTIFACE", 3, "untagged ring keeps native page");
            link(player, amulet, "BASICARTIFACE", 2, "native amulet link preserved");
            grant("TD_ELEMENTAL_RINGS");
            link(player, plain, "TD_ELEMENTAL_RINGS", 2, "untagged ring falls back to exact-tag crafting output");
            link(player, amulet, "TD_ELEMENTAL_RINGS", 2, "crafting cycling outputs link when native target locked");
            link(player, foreign, "TD_ELEMENTAL_RINGS", 1, "unknown NBT falls back to first item/metadata match");
            link(player, tc("ItemShard", 6), "TD_ELEMENTAL_RINGS", 3, "crucible array uses Thaumcraft's own array link");
            link(player, mc("dirt", 0), null, 0, "unrelated items stay unlinked");
            grant("TD_CYCLE_CHARMS");
            link(player, tc("ItemResource", 15), "TD_CYCLE_CHARMS", 1, "arcane cycling output links when native target locked");
            link(player, tc("ItemResource", 10), "TD_CYCLE_CHARMS", 1, "second arcane output links");
            link(player, aer, null, 0, "other research does not unlock rings link");
            grant("CRUCIBLE", "TD_CYCLE_CHARMS", "TD_ELEMENTAL_RINGS", "BASICARTIFACE");
            Object[] shard = ThaumcraftApi.getCraftingRecipeKey(player, tc("ItemShard", 6));
            check(shard != null && (shard[0].equals("CRUCIBLE") || shard[0].equals("TD_ELEMENTAL_RINGS")), "native shard lookup still resolves");
        } finally {
            completed().remove(PROBE_PLAYER);
        }
    }

    // ---- full server suite -------------------------------------------------------------------------------------

    public void run() throws Exception {
        check(Boolean.FALSE.equals(Launch.blackboard.get("fml.deobfuscatedEnvironment")), "obfuscated environment");
        installLogger();
        baseline();
        links();
        ResearchPage[] original = { new ResearchPage("original") };
        ResearchItem base = new ResearchItem("TD_CYCLE_BASE", "BASICS", new AspectList(), 100, 100, 0, mc("stick", 0)).setPages(original).registerResearchItem();
        ResearchItem empty = new ResearchItem("TD_CYCLE_NULL", "BASICS", new AspectList(), 102, 100, 0, mc("stick", 0)).registerResearchItem();
        try {
            // All four kinds, retained identities, reload stability and exact undo.
            script(page("crafting", "TD_CYCLE_BASE", "[<minecraft:planks:*>]") + page("arcane", "TD_CYCLE_BASE", "[<Thaumcraft:ItemResource:15>]")
                + page("crucible", "TD_CYCLE_BASE", "[<Thaumcraft:ItemShard:6>]") + page("infusion", "TD_CYCLE_BASE", "[" + AER + "]"));
            check(errors.isEmpty() && unexpected(warnings, "TD_CYCLE_CHARMS", "TD_CYCLE_BASE").isEmpty(), "valid pages log nothing unexpected: " + errors + warnings);
            check(base.getPages().length == 5 && base.getPages()[0] == original[0], "four pages appended, original page retained");
            same(cycling(base, 1, "crafting"), expected("crafting", mc("planks", 32767)), "planks wildcard");
            check(cycling(base, 1, "crafting").recipes().length >= 4, "vanilla plank recipes found");
            same(cycling(base, 2, "arcane"), expected("arcane", tc("ItemResource", 15)), "single arcane output, native and scripted");
            check(cycling(base, 3, "crucible").recipes().length == 6, "balanced shards");
            same(cycling(base, 4, "infusion"), Collections.<Object>singletonList(((CyclingRecipePage) research("TD_ELEMENTAL_RINGS").getPages()[1]).recipes()[0]), "tagged infusion output");
            for (int i = 0; i < 3; i++) {
                MineTweakerImplementationAPI.reload();
                check(base.getPages().length == 5, "reload does not duplicate pages");
            }
            baseline();
            script("");
            check(base.getPages() == original, "undo restores original page array");

            script(page("crucible", "TD_CYCLE_NULL", "[<Thaumcraft:ItemShard:6>]"));
            check(empty.getPages().length == 1, "append to research without pages");
            script("");
            check(empty.getPages() == null, "undo restores null pages");

            // Selection rules.
            script(page("crucible", "TD_CYCLE_BASE", "[<Thaumcraft:ItemShard:6>, <Thaumcraft:ItemShard:6>]")
                + page("infusion", "TD_CYCLE_BASE", "[" + AER + ", <Thaumcraft:ItemBaubleBlanks:1>]"));
            check(cycling(base, 1, "crucible").recipes().length == 6, "repeated output does not duplicate recipes");
            Object[] untagged = cycling(base, 2, "infusion").recipes();
            Object[] rings = ((CyclingRecipePage) research("TD_ELEMENTAL_RINGS").getPages()[1]).recipes();
            check(untagged.length == 6 && Arrays.equals(untagged, rings), "listed tagged ring first, untagged output matches remaining NBT variants once");

            script(page("infusion", "TD_CYCLE_BASE", "[<Thaumcraft:ItemBaubleBlanks:1>.withTag({tdElement: \"aer\"})]"));
            check(base.getPages() == original, "partial NBT does not match tagged outputs");
            check(logged(errors, "Cannot add cycling infusion page to TD_CYCLE_BASE: no drawable recipe"), "missing recipes reported");
            check(logged(warnings, "no recipe produces <Thaumcraft:ItemBaubleBlanks:1>"), "unmatched output named");

            script(page("infusion", "TD_CYCLE_BASE", "[" + AER + ", <minecraft:bedrock>]"));
            check(cycling(base, 1, "infusion").recipes().length == 1, "matched outputs kept despite unmatched output");
            check(logged(warnings, "no recipe produces <minecraft:bedrock:0>"), "unmatched output warned");

            script("recipes.addShapeless(<minecraft:bedrock>, " + ADVANCED + ");\n"
                + "recipes.addShapeless(<minecraft:bedrock>, [<minecraft:dirt>, <minecraft:dirt>], function(output, inputs, crafting) { return output; });\n" + page("crafting", "TD_CYCLE_BASE", "[<minecraft:bedrock>]"));
            CyclingRecipePage drawable = cycling(base, 1, "crafting");
            List<String> classes = new ArrayList<>();
            for (Object r : drawable.recipes()) classes.add(r.getClass().getName());
            check(drawable.recipes().length == 1 && drawable.recipes()[0] instanceof ShapelessRecipes, "basic recipe (even with a recipe function) kept, OR-ingredient recipe skipped: " + classes + " warnings " + warnings);
            check(logged(warnings, "skipped 1 matching recipe(s) that the Thaumonomicon cannot draw"), "undrawable recipe warned");

            script("recipes.addShapeless(<minecraft:bedrock>, " + ADVANCED + ");\n" + page("crafting", "TD_CYCLE_BASE", "[<minecraft:bedrock>]"));
            check(base.getPages() == original, "only undrawable recipes adds no page");
            check(logged(errors, "no drawable recipe produces the listed items"), "undrawable-only page rejected");

            // Invalid calls change nothing; the valid call after them still applies.
            script(page("crafting", "", "[<minecraft:planks:0>]") + page("crafting", "TD_DOES_NOT_EXIST", "[<minecraft:planks:0>]")
                + page("crafting", "TD_CYCLE_BASE", "null") + page("crafting", "TD_CYCLE_BASE", "[<minecraft:planks:0>, null]")
                + page("crucible", "TD_CYCLE_BASE", "[<Thaumcraft:ItemShard:6>]"));
            check(logged(errors, "Cannot add cycling crafting page: research key must not be empty"), "empty key rejected");
            check(logged(errors, "Cannot add cycling crafting page to TD_DOES_NOT_EXIST: missing research"), "missing research rejected");
            check(logged(errors, "Cannot add cycling crafting page to TD_CYCLE_BASE: list at least one output item"), "null output list rejected");
            check(logged(errors, "outputs must be valid items, without null entries"), "null output entry rejected");
            check(base.getPages().length == 2 && base.getPages()[1].type == ResearchPage.PageType.CRUCIBLE_CRAFTING, "only the valid later call applied");

            // Final recipe lists after scripts finish.
            script("recipes.addShapeless(<minecraft:bedrock>, [<minecraft:dirt>, <minecraft:dirt>]);\n"
                + page("crafting", "TD_CYCLE_BASE", "[<minecraft:bedrock>, <minecraft:obsidian>]")
                + "recipes.addShapeless(<minecraft:obsidian>, [<minecraft:cobblestone>, <minecraft:cobblestone>]);\n"
                + "recipes.addShapeless(<minecraft:bedrock>, [<minecraft:stone>, <minecraft:stone>]);\n");
            CyclingRecipePage later = cycling(base, 1, "crafting");
            same(later, expected("crafting", mc("bedrock", 0), mc("obsidian", 0)), "later recipe additions included after scripts finish");
            check(later.recipes().length == 3 && later.recipes()[2].getClass().getSimpleName().contains("Shapeless")
                && ((IRecipe) later.recipes()[2]).func_77571_b().func_77969_a(mc("obsidian", 0)), "listed output order kept");
            // Removals use pre-existing recipes: GTNH CraftTweaker applies batched removals before batched additions.
            int planks = expected("crafting", mc("planks", 32767)).size();
            int spruce = expected("crafting", mc("planks", 1)).size();
            check(spruce > 0 && planks > spruce, "vanilla spruce plank recipe present");
            script(page("crafting", "TD_CYCLE_BASE", "[<minecraft:planks:*>]") + "recipes.remove(<minecraft:planks:1>);\n");
            same(cycling(base, 1, "crafting"), expected("crafting", mc("planks", 32767)), "later removal reflected");
            check(cycling(base, 1, "crafting").recipes().length == planks - spruce, "later removal shrinks page");
            script(page("crafting", "TD_CYCLE_BASE", "[<minecraft:golden_apple:1>]") + "recipes.remove(<minecraft:golden_apple:1>);\n");
            check(base.getPages() == original, "crafting page whose recipes are all removed later is removed");
            check(logged(errors, "Cannot add cycling crafting page to TD_CYCLE_BASE: no drawable recipe produces the listed items after scripts finished"), "final crafting removal reported");
            script(page("crucible", "TD_CYCLE_BASE", "[<Thaumcraft:ItemShard:6>]") + "mods.thaumcraft.Crucible.removeRecipe(<Thaumcraft:ItemShard:6>);\n");
            check(base.getPages() == original, "crucible page whose recipes are removed by ModTweaker is removed");
            check(logged(errors, "Cannot add cycling crucible page to TD_CYCLE_BASE: no drawable recipe produces the listed items after scripts finished"), "final crucible removal reported");

            // Page calls may precede their recipes; pages keep their position among other pages.
            script("Research.addPage(\"TD_CYCLE_BASE\", \"td.first\");\n" + page("crafting", "TD_CYCLE_BASE", "[<minecraft:bedrock>]")
                + page("infusion", "TD_CYCLE_BASE", "[<minecraft:bedrock>]") + "Research.addPage(\"TD_CYCLE_BASE\", \"td.last\");\n"
                + "recipes.addShapeless(<minecraft:bedrock>, [<minecraft:dirt>, <minecraft:dirt>]);\n"
                + "mods.thaumcraft.Infusion.addRecipe(\"TD_CYCLE_BASE\", <minecraft:dirt>, [<minecraft:stone>], \"terra 4\", <minecraft:bedrock>, 1);\n");
            check(errors.isEmpty() && unexpected(warnings, "TD_CYCLE_CHARMS").isEmpty(), "recipes added after the page call log nothing unexpected: " + errors + warnings);
            check(base.getPages().length == 5 && "td.first".equals(base.getPages()[1].text) && "td.last".equals(base.getPages()[4].text), "page order retained around deferred pages");
            same(cycling(base, 2, "crafting"), expected("crafting", mc("bedrock", 0)), "crafting recipe added after page call");
            same(cycling(base, 3, "infusion"), expected("infusion", mc("bedrock", 0)), "infusion recipe added after page call");
            check(cycling(base, 3, "infusion").recipes().length == 1, "one later infusion recipe");
            script(""); check(base.getPages() == original, "deferred pages undo");

            // Interaction with ModTweaker's research editing and unrelated changes.
            String shards = page("crucible", "TD_CYCLE_BASE", "[<Thaumcraft:ItemShard:6>]");
            script("Research.clearPages(\"TD_CYCLE_BASE\");\n" + shards);
            check(base.getPages().length == 1, "clear then append");
            script(""); check(base.getPages() == original, "clear then append undo");
            script(shards + "Research.clearPages(\"TD_CYCLE_BASE\");\n");
            check(base.getPages().length == 0, "append then clear");
            script(""); check(base.getPages() == original, "append then clear undo");
            script(shards + "Research.refreshResearchRecipe(\"TD_CYCLE_BASE\");\n");
            check(cycling(base, 1, "crucible").recipes().length == 6, "ModTweaker refresh leaves cycling page intact");
            script(shards + "Research.moveResearch(\"TD_CYCLE_BASE\", \"ALCHEMY\", 100, 100);\n");
            check("ALCHEMY".equals(base.category) && base.getPages().length == 2, "moved research keeps cycling page");
            script(""); check("BASICS".equals(base.category) && base.getPages() == original, "moved research undo");
            script(shards + "Research.removeResearch(\"TD_CYCLE_BASE\");\n");
            check(research("TD_CYCLE_BASE") == null, "remove research with cycling page");
            script(""); check(research("TD_CYCLE_BASE") == base && base.getPages() == original, "removed research undo");
            script(shards);
            ResearchPage foreign = new ResearchPage("foreign");
            base.setPages(base.getPages()[0], base.getPages()[1], foreign);
            script("");
            check(base.getPages().length == 2 && base.getPages()[1] == foreign, "undo preserves unrelated page changes");
            base.setPages(original);
            script(shards);
            ResearchItem replacement = new ResearchItem("TD_CYCLE_BASE", "BASICS", new AspectList(), 100, 100, 0, mc("stick", 0)).setPages(foreign);
            ResearchCategories.getResearchList("BASICS").research.put("TD_CYCLE_BASE", replacement);
            script("");
            check(replacement.getPages().length == 1 && replacement.getPages()[0] == foreign, "undo does not touch replacement research");
            check(base.getPages() == original, "undo cleans detached original research");
            ResearchCategories.getResearchList("BASICS").research.put("TD_CYCLE_BASE", base);

            // Removing the demo script removes its research and links.
            Path demo = Paths.get("scripts/cycling-pages.zs");
            byte[] demoText = Files.readAllBytes(demo);
            try {
                Files.delete(demo);
                script("");
                check(research("TD_ELEMENTAL_RINGS") == null && research("TD_CYCLE_CHARMS") == null, "removing demo removes research");
                check(expected("infusion", ring(0)).isEmpty(), "removing demo removes ring recipes");
                grant("BASICARTIFACE", "TD_ELEMENTAL_RINGS");
                link(probePlayer(), ring(0), "BASICARTIFACE", 3, "removed cycling page no longer links");
                completed().remove(PROBE_PLAYER);
            } finally {
                Files.write(demo, demoText);
            }
            script("");
            baseline();
            links();
        } finally {
            completed().remove(PROBE_PLAYER);
            Files.deleteIfExists(VALIDATION);
            MineTweakerImplementationAPI.reload();
            ResearchCategories.getResearchList("BASICS").research.remove("TD_CYCLE_BASE");
            ResearchCategories.getResearchList("BASICS").research.remove("TD_CYCLE_NULL");
        }
    }
}
