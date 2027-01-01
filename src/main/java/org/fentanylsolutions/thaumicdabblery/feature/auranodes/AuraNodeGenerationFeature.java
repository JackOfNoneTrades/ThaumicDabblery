package org.fentanylsolutions.thaumicdabblery.feature.auranodes;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;

import org.fentanylsolutions.thaumicdabblery.ThaumicDabblery;
import org.fentanylsolutions.thaumicdabblery.feature.Feature;
import org.fentanylsolutions.thaumicdabblery.feature.FeatureConfig;

public final class AuraNodeGenerationFeature implements Feature {

    private static final String ID = "auraNodeGeneration";
    private static final String KEY = ThaumicDabblery.MODID + ".config.feature." + ID;
    private static volatile Rules rules;

    public enum Source {
        AURA,
        STRUCTURE,
        SILVERWOOD
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void configure(Configuration config) {
        String category = FeatureConfig.category(ID);
        boolean enabled = FeatureConfig.getEnabled(
            config,
            ID,
            false,
            "Restrict Thaumcraft aura node generation and regeneration by dimension on the server. "
                + "Existing nodes and player actions are unaffected. This cannot force generation.");
        Property mode = config.get(
            category,
            "mode",
            "whitelist",
            "Whitelist allows only listed dimensions. Blacklist excludes listed dimensions.");
        mode.setLanguageKey(KEY + ".mode");
        mode.setValidValues(new String[] { "whitelist", "blacklist" });
        String value = mode.getString()
            .trim()
            .toLowerCase(Locale.ROOT);
        if (!"whitelist".equals(value) && !"blacklist".equals(value)) {
            ThaumicDabblery.LOG.warn("Unknown aura node filter mode '{}', leaving node generation unchanged.", value);
            enabled = false;
        }
        Property dimensions = config.get(
            category,
            "dimensions",
            new int[] { 0, -1 },
            "Dimension IDs, one per line. An empty whitelist blocks all, an empty blacklist blocks none.");
        dimensions.setLanguageKey(KEY + ".dimensions");
        Property structures = config.get(
            category,
            "filterStructures",
            false,
            "Also filter nodes in Thaumcraft mounds, eldritch rings, hilltop stones and totems. Keep the structures.");
        structures.setLanguageKey(KEY + ".filterStructures");
        Property silverwoods = config.get(
            category,
            "filterSilverwoods",
            false,
            "Also filter nodes in naturally generated Silverwoods. Saplings can still grow nodes.");
        silverwoods.setLanguageKey(KEY + ".filterSilverwoods");
        rules = enabled
            ? new Rules(
                "whitelist".equals(value),
                dimensions.getIntList(),
                structures.getBoolean(),
                silverwoods.getBoolean())
            : null;
    }

    public static boolean allows(int dimension, Source source) {
        Rules current = rules;
        if (current == null) return true;
        if (source == Source.STRUCTURE && !current.structures) return true;
        if (source == Source.SILVERWOOD && !current.silverwoods) return true;
        return current.dimensions.contains(dimension) == current.whitelist;
    }

    private static final class Rules {

        final boolean whitelist, structures, silverwoods;
        final Set<Integer> dimensions = new HashSet<>();

        Rules(boolean whitelist, int[] ids, boolean structures, boolean silverwoods) {
            this.whitelist = whitelist;
            this.structures = structures;
            this.silverwoods = silverwoods;
            for (int id : ids) dimensions.add(id);
        }
    }
}
