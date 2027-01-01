package tdtest;

import java.io.File;
import java.lang.reflect.Method;
import java.util.Random;

import net.minecraft.init.Blocks;
import net.minecraft.launchwrapper.Launch;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraftforge.common.config.Configuration;

import org.fentanylsolutions.thaumicdabblery.ThaumicDabblery;
import org.fentanylsolutions.thaumicdabblery.feature.auranodes.AuraNodeGenerationFeature;
import org.fentanylsolutions.thaumicdabblery.feature.auranodes.AuraNodeGenerationFeature.Source;

import thaumcraft.common.config.Config;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.lib.world.ThaumcraftWorldGenerator;
import thaumcraft.common.lib.world.WorldGenSilverwoodTrees;
import thaumcraft.common.tiles.TileNode;

/** Run once on a disposable flat server, then stop it. Edits terrain in both dimensions. */
public final class AuraNodeGenerationChecks {
    private final AuraNodeGenerationFeature feature = new AuraNodeGenerationFeature();
    private final ThaumcraftWorldGenerator generator = new ThaumcraftWorldGenerator();
    private int checks;

    private void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
        checks++;
    }

    private void configure(String mode, boolean structures, boolean trees, int... ids) {
        Configuration c = new Configuration(new File("config/aura-probe.cfg"));
        String category = "features.auraNodeGeneration";
        c.get(category, "enabled", false).set(true);
        c.get(category, "mode", "whitelist").set(mode);
        c.get(category, "dimensions", new int[0]).set(ids);
        c.get(category, "filterStructures", false).set(structures);
        c.get(category, "filterSilverwoods", false).set(trees);
        feature.configure(c);
    }

    private void wild(World world, boolean fresh, boolean expected) {
        for (int y = 6; y < 11; y++) world.func_147468_f(0, y, 0);
        Random random = new Random(111) {
            int calls;
            // Force the rarity roll, x, z and vertical offset, then let TC choose aspects normally.
            public int nextInt(int bound) { return calls++ < 4 ? 0 : super.nextInt(bound); }
        };
        generator.worldGeneration(random, 0, 0, world, fresh);
        check((world.func_147438_o(0, 6, 0) instanceof TileNode) == expected,
            "wild dim=" + world.field_73011_w.field_76574_g + " fresh=" + fresh + " expected=" + expected);
    }

    private void totem(World world, boolean shortCap, boolean expected) throws Exception {
        for (int y = 70; y < 80; y++) world.func_147468_f(0, y, 0);
        world.func_147465_d(0, 70, 0, Blocks.field_150349_c, 0, 2);
        Random random = new Random(12) {
            int calls;
            public int nextInt(int bound) {
                if (calls++ < 3) return 0;
                if (bound == 4) return shortCap ? 0 : 1;
                return super.nextInt(bound);
            }
        };
        Method method = ThaumcraftWorldGenerator.class.getDeclaredMethod("generateTotem", World.class, Random.class,
            int.class, int.class, boolean.class, boolean.class);
        method.setAccessible(true);
        method.invoke(generator, world, random, 0, 0, false, true);
        int y = shortCap ? 72 : 75;
        check(world.func_147439_a(0, y, 0) == ConfigBlocks.blockCosmeticSolid, "totem retained");
        check(world.func_72805_g(0, y, 0) == (expected ? 8 : 0), "totem cap metadata");
        check((world.func_147438_o(0, y, 0) instanceof TileNode) == expected, "totem node");
    }

    private void silverwood(World world, int x, boolean sapling, boolean expected) {
        world.func_147465_d(x, 70, 0, Blocks.field_150349_c, 0, 2);
        Random random = new Random(1234) {
            public int nextInt(int bound) { return bound == 10 ? 0 : super.nextInt(bound); }
        };
        check(new WorldGenSilverwoodTrees(sapling, 7, 1).func_76484_a(world, random, x, 71, 0), "tree grew");
        check(world.func_147439_a(x, 72, 0) == ConfigBlocks.blockMagicalLog, "log retained");
        check(world.func_72805_g(x, 72, 0) == (expected ? 2 : 1), "log metadata");
        check((world.func_147438_o(x, 72, 0) instanceof TileNode) == expected, "Silverwood node");
    }

    private void hilltop(World world, int chunk, boolean expected) {
        int x = chunk * 16;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) world.func_147465_d(x + dx, 90, dz, Blocks.field_150349_c, 0, 2);
        }
        Random random = new Random(123) {
            int calls;
            public int nextInt(int bound) {
                // Position, skip mound and ring, then select hilltop stones.
                if (calls < 5) return new int[] { 0, 0, 1, 1, 0 }[calls++];
                return super.nextInt(bound);
            }
        };
        WorldType previous = world.func_72912_H().func_76067_t();
        world.func_72912_H().func_76085_a(WorldType.field_77137_b);
        try {
            generator.worldGeneration(random, chunk, 0, world, true);
        } finally {
            world.func_72912_H().func_76085_a(previous);
        }
        check(world.func_147439_a(x, 92, 0) == ConfigBlocks.blockCosmeticSolid, "hilltop retained");
        check((world.func_147438_o(x, 96, 0) instanceof TileNode) == expected, "hilltop node");
    }

    public void run(MinecraftServer server) throws Exception {
        check(Boolean.FALSE.equals(Launch.blackboard.get("fml.deobfuscatedEnvironment")), "obfuscated runtime");
        World surface = server.func_71218_a(0);
        World nether = server.func_71218_a(-1);
        Config.genCinnibar = Config.genAmber = Config.genInfusedStone = Config.genTrees = Config.genStructure = false;
        Config.genAura = Config.regenAura = true;
        Configuration disk = new Configuration(ThaumicDabblery.configFile);
        check(disk.hasKey("features.auranodegeneration", "dimensions"), "config registered");
        check(AuraNodeGenerationFeature.allows(42, Source.AURA), "disabled by default");
        wild(surface, true, true);
        configure("whitelist", false, false, -1, -1, 42);
        check(AuraNodeGenerationFeature.allows(42, Source.AURA), "custom dimension");
        check(surface.func_147438_o(0, 6, 0) instanceof TileNode, "existing node retained");
        for (boolean fresh : new boolean[] { true, false }) {
            wild(surface, fresh, false);
            wild(nether, fresh, true);
        }
        configure("BLACKLIST", false, false, -1);
        for (boolean fresh : new boolean[] { true, false }) {
            wild(surface, fresh, true);
            wild(nether, fresh, false);
        }
        Config.regenAura = false;
        wild(surface, false, false);
        Config.genAura = false;
        wild(surface, true, false);
        Config.genAura = true;
        ThaumcraftWorldGenerator.addDimBlacklist(0, 2);
        wild(surface, true, false);
        ThaumcraftWorldGenerator.dimensionBlacklist.remove(0);
        configure("blacklist", false, false);
        wild(surface, true, true);
        configure("whitelist", false, false);
        wild(surface, true, false);
        ThaumcraftWorldGenerator.createRandomNodeAt(surface, 0, 6, 0, new Random(1), false, false, true);
        check(surface.func_147438_o(0, 6, 0) instanceof TileNode, "direct creation still works");
        Config.genStructure = true;
        hilltop(surface, 5, true);
        totem(surface, true, true);
        totem(surface, false, true);
        configure("blacklist", true, false, 0);
        hilltop(surface, 6, false);
        totem(surface, true, false);
        totem(surface, false, false);
        silverwood(surface, 16, false, true);
        configure("blacklist", false, true, 0);
        totem(surface, true, true);
        silverwood(surface, 32, false, false);
        silverwood(surface, 48, true, true);
        configure("whitelist", true, true, 0);
        silverwood(surface, 64, false, true);
        totem(surface, false, true);
        configure("invalid", true, true);
        check(AuraNodeGenerationFeature.allows(0, Source.AURA), "invalid mode falls back to native");
        System.out.println("TD_AURA_PASS checks=" + checks);
    }
}
