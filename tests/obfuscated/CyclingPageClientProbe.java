package tdtest;

import java.io.File;
import java.lang.reflect.Field;
import java.util.*;

import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.common.*;
import cpw.mods.fml.common.event.*;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.ShapedRecipes;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import thaumcraft.api.aspects.*;
import thaumcraft.api.crafting.*;
import thaumcraft.api.research.*;
import thaumcraft.client.gui.GuiResearchRecipe;
import thaumcraft.common.lib.research.ResearchManager;

@Mod(modid = "tdcycleclientprobe", name = "Cycling page client probe", version = "1", dependencies = "required-after:thaumicdabblery", acceptableRemoteVersions = "*")
public final class CyclingPageClientProbe {

    private static final String REMOTE = System.getProperty("td.cycling.server");
    private final CyclingPageChecks c = new CyclingPageChecks();
    private int ticks, frames;
    private boolean launched, done, serverDone, ready;
    private Throwable failure;
    private GuiResearchRecipe gui;
    private final Deque<Runnable> steps = new ArrayDeque<>();
    private Runnable verify;

    // ---- recipes that record when the book draws them ----------------------------------------------------------

    static final Map<String, int[]> DRAWN = new HashMap<>();

    static void drawn(String page, int index) { DRAWN.get(page)[index]++; }

    static ItemStack stick() { return CyclingPageChecks.mc("stick", 0); }

    static final class SpyCrafting extends ShapedRecipes {
        final int index;
        SpyCrafting(int index) { super(1, 1, new ItemStack[] { stick() }, CyclingPageChecks.mc("planks", index)); this.index = index; }
        @Override public ItemStack func_77571_b() { drawn("crafting", index); return super.func_77571_b(); }
    }

    static final class SpyCrucible extends CrucibleRecipe {
        final int index;
        SpyCrucible(int index) { super("TD_CYCLE_SPY", CyclingPageChecks.tc("ItemShard", index % 7), stick(), new AspectList().add(Aspect.AIR, 1 + index)); this.index = index; }
        @Override public ItemStack getRecipeOutput() { drawn("crucible", index); return super.getRecipeOutput(); }
    }

    static final class SpyArcane extends ShapedArcaneRecipe {
        final int index;
        SpyArcane(int index) { super("TD_CYCLE_SPY", CyclingPageChecks.mc("planks", index), new AspectList().add(Aspect.FIRE, 1 + index), "S", 'S', stick()); this.index = index; }
        @Override public ItemStack getRecipeOutput() { drawn("arcane", index); return super.getRecipeOutput(); }
    }

    static final class SpyInfusion extends InfusionRecipe {
        final int index;
        SpyInfusion(int index) { super("TD_CYCLE_SPY", CyclingPageChecks.tc("ItemShard", index), 1, new AspectList().add(Aspect.WATER, 1 + index), stick(), new ItemStack[] { stick(), stick() }); this.index = index; }
        @Override public Object getRecipeOutput() { drawn("infusion", index); return super.getRecipeOutput(); }
    }

    // ---- reflection --------------------------------------------------------------------------------------------

    private static Field field(String name) throws Exception {
        Field f = GuiResearchRecipe.class.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    private void set(String name, Object value) { try { field(name).set(gui, value); } catch (Exception e) { throw new RuntimeException(e); } }

    private int cycle() { try { return field("cycle").getInt(gui); } catch (Exception e) { throw new RuntimeException(e); } }

    private void open(ResearchItem research, int page, int cycle) {
        Minecraft mc = Minecraft.func_71410_x();
        if (gui == null || mc.field_71462_r != gui || !field0Research(research)) {
            gui = new GuiResearchRecipe(research, 0, 0, 0);
            mc.func_147108_a(gui);
        }
        set("page", page);
        set("lastCycle", Long.MAX_VALUE);
        set("cycle", cycle);
    }

    private boolean field0Research(ResearchItem research) {
        try { return field("research").get(gui) == research; } catch (Exception e) { throw new RuntimeException(e); }
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.func_71410_x();
        ScreenShotHelper.func_148259_a(new File("."), name, mc.field_71443_c, mc.field_71440_d, mc.func_147110_a());
    }

    // ---- plan --------------------------------------------------------------------------------------------------

    private void plan() {
        Minecraft mc = Minecraft.func_71410_x();
        String player = mc.field_71439_g.func_70005_c_();
        c.baseline();
        for (String key : new String[] { "TD_ELEMENTAL_RINGS", "TD_CYCLE_CHARMS", "BASICARTIFACE" })
            c.check(ResearchManager.isResearchComplete(player, key), "real player has " + key);
        c.link(mc.field_71439_g, CyclingPageChecks.ring(0), "TD_ELEMENTAL_RINGS", 1, "real player: tagged ring opens cycling page");
        c.link(mc.field_71439_g, CyclingPageChecks.ring(5), "TD_ELEMENTAL_RINGS", 1, "real player: last tagged ring opens cycling page");
        c.link(mc.field_71439_g, CyclingPageChecks.tc("ItemBaubleBlanks", 1), "BASICARTIFACE", 3, "real player: mundane ring keeps native page");
        c.link(mc.field_71439_g, CyclingPageChecks.tc("ItemResource", 15), "BASICARTIFACE", 1, "real player: native charm page keeps priority");

        // Two cycling pages of different lengths per spread, plus a lone page, using every page type.
        int[] lengths = { 3, 6, 4, 5, 6 };
        String[] kinds = { "crafting", "crucible", "arcane", "infusion", "crucible" };
        for (String kind : new String[] { "crafting", "crucible", "arcane", "infusion" }) DRAWN.put(kind, new int[6]);
        IRecipe[] crafting = new IRecipe[3];
        for (int i = 0; i < 3; i++) crafting[i] = new SpyCrafting(i);
        CrucibleRecipe[] crucible = new CrucibleRecipe[6];
        for (int i = 0; i < 6; i++) crucible[i] = new SpyCrucible(i);
        IArcaneRecipe[] arcane = new IArcaneRecipe[4];
        for (int i = 0; i < 4; i++) arcane[i] = new SpyArcane(i);
        InfusionRecipe[] infusion = new InfusionRecipe[5];
        for (int i = 0; i < 5; i++) infusion[i] = new SpyInfusion(i);
        final ResearchItem spy = new ResearchItem("TD_CYCLE_SPY", "BASICS", new AspectList(), 0, 0, 0, stick()).setPages(
            new ResearchPage("a"), new ResearchPage("b"), new ResearchPage(crafting), new ResearchPage(crucible),
            new ResearchPage(arcane), new ResearchPage(infusion), new ResearchPage(crucible), new ResearchPage("lone"));
        int[] values = { 0, 1, 2, 3, 4, 5, 6, 7, 11, 12, 29, -1 };
        for (int spread = 2; spread <= 6; spread += 2) {
            final int s = spread;
            for (final int k : values) {
                steps.add(() -> {
                    for (int[] counts : DRAWN.values()) Arrays.fill(counts, 0);
                    open(spy, s, k);
                    verify = () -> {
                        int shared = Math.max(k, 0);
                        int pages = s == 6 ? 1 : 2;
                        for (int side = 0; side < pages; side++) {
                            int slot = s - 2 + side;
                            int[] counts = DRAWN.get(kinds[slot]);
                            int expected = shared % lengths[slot];
                            for (int i = 0; i < lengths[slot]; i++) c.check((counts[i] > 0) == (i == expected),
                                "spread " + s + " side " + side + " (" + kinds[slot] + ") cycle " + k + " draws recipe " + expected + ", counts " + Arrays.toString(counts));
                        }
                        c.check(cycle() == shared, "shared counter preserved for spread " + s + " at cycle " + k + ", got " + cycle());
                    };
                });
            }
        }

        // The real demo pages.
        final ResearchItem rings = CyclingPageChecks.research("TD_ELEMENTAL_RINGS");
        final ResearchItem charms = CyclingPageChecks.research("TD_CYCLE_CHARMS");
        steps.add(() -> { open(rings, 0, 0); verify = () -> {
            Object[] ref = gui.findRecipeReference(CyclingPageChecks.ring(2));
            c.check(ref != null && "TD_ELEMENTAL_RINGS".equals(ref[0]) && ((Integer) ref[1]) == 1, "book's own reference lookup finds cycling page");
            shot("cycling-rings-0.png"); }; });
        steps.add(() -> { open(rings, 0, 3); verify = () -> shot("cycling-rings-3.png"); });
        steps.add(() -> { open(rings, 2, 4); verify = () -> shot("cycling-spread-4.png"); });
        steps.add(() -> { open(charms, 0, 1); verify = () -> shot("cycling-charms-1.png"); });
        // Native timing still advances the shared counter about once per second.
        final long[] started = new long[1];
        steps.add(() -> { open(rings, 0, 0); set("lastCycle", 0L); started[0] = System.currentTimeMillis(); verify = null; });
        final Runnable[] wait = new Runnable[1];
        wait[0] = () -> {
            if (System.currentTimeMillis() - started[0] < 3500) {
                steps.addFirst(wait[0]);
                return;
            }
            verify = () -> c.check(cycle() >= 2 && cycle() <= 5, "native timing advanced cycle to " + cycle());
        };
        steps.add(wait[0]);
    }

    // ---- events ------------------------------------------------------------------------------------------------

    @Mod.EventHandler
    public void complete(FMLLoadCompleteEvent e) { FMLCommonHandler.instance().bus().register(this); }

    @Mod.EventHandler
    public void started(FMLServerStartedEvent e) {
        try { c.run(); } catch (Throwable t) { failure = t; }
        serverDone = true;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || done || ++ticks < 30) return;
        Minecraft mc = Minecraft.func_71410_x();
        mc.field_71474_y.field_82881_y = false;
        try {
            if (!launched) {
                launched = true;
                ticks = 0;
                if (REMOTE != null) {
                    String[] address = REMOTE.split(":");
                    FMLClientHandler.instance().connectToServerAtStartup(address[0], Integer.parseInt(address[1]));
                } else {
                    mc.func_71371_a("td_cycling_" + System.currentTimeMillis(), "Cycling pages",
                        new WorldSettings(42, WorldSettings.GameType.CREATIVE, false, false, WorldType.field_77138_c).func_77166_b());
                }
                return;
            }
            if (failure != null) throw new AssertionError("integrated server checks", failure);
            if (ticks > 3000) throw new AssertionError("client timeout");
            if (ready || mc.field_71439_g == null || mc.field_71441_e == null || ticks < 100) return;
            if (REMOTE == null && !serverDone) return;
            // Wait for the server's research synchronization.
            if (!ResearchManager.isResearchComplete(mc.field_71439_g.func_70005_c_(), "TD_ELEMENTAL_RINGS") && ticks < 1500) return;
            plan();
            ready = true;
        } catch (Throwable t) {
            finish(mc, t);
        }
    }

    @SubscribeEvent
    public void frame(TickEvent.RenderTickEvent e) {
        if (e.phase != TickEvent.Phase.END || done || !ready) return;
        Minecraft mc = Minecraft.func_71410_x();
        try {
            if (verify != null) {
                // Run checks on the frame after a step was prepared, so the book has drawn it once.
                if (++frames < 2) return;
                frames = 0;
                c.check(mc.field_71462_r == gui, "book stays open");
                Runnable check = verify;
                verify = null;
                check.run();
            }
            Runnable step = steps.poll();
            if (step == null) {
                finish(mc, null);
                return;
            }
            step.run();
        } catch (Throwable t) {
            finish(mc, t);
        }
    }

    private void finish(Minecraft mc, Throwable t) {
        done = true;
        System.out.println((t == null ? "TD_CYCLING_CLIENT_PASS" : "TD_CYCLING_CLIENT_FAILED") + " checks=" + c.checks + " remote=" + (REMOTE != null));
        if (t != null) t.printStackTrace();
        if (REMOTE != null && mc.field_71439_g != null) mc.field_71439_g.func_71165_d("/stop");
        mc.func_71400_g();
    }
}
