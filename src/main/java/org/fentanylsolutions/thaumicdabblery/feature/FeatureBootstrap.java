package org.fentanylsolutions.thaumicdabblery.feature;

import org.fentanylsolutions.thaumicdabblery.feature.customaspects.CustomAspectsFeature;
import org.fentanylsolutions.thaumicdabblery.feature.focusupgrades.FocusUpgradesFeature;
import org.fentanylsolutions.thaumicdabblery.feature.itemstats.ThaumcraftItemStatsFeature;
import org.fentanylsolutions.thaumicdabblery.feature.researchscangates.ResearchScanGatesFeature;
import org.fentanylsolutions.thaumicdabblery.feature.visdiscount.VisDiscountFeature;
import org.fentanylsolutions.thaumicdabblery.feature.wandcomponents.WandComponentStatsFeature;
import org.fentanylsolutions.thaumicdabblery.feature.wandcomponents.WandComponentVisDiscountFeature;
import org.fentanylsolutions.thaumicdabblery.feature.witcherybranch.WitcheryBranchFeature;

/** Central registration point for feature modules. */
final class FeatureBootstrap {

    private FeatureBootstrap() {}

    static void registerFeatures() {
        FeatureManager.register(new org.fentanylsolutions.thaumicdabblery.feature.champions.ChampionMobsFeature());
        FeatureManager.register(new org.fentanylsolutions.thaumicdabblery.feature.baubles.BaubleSlotsFeature());
        FeatureManager.register(new CustomAspectsFeature());
        FeatureManager.register(new org.fentanylsolutions.thaumicdabblery.feature.warpevents.WarpEventsFeature());
        FeatureManager.register(new org.fentanylsolutions.thaumicdabblery.feature.aurapylon.AuraPylonFeature());
        FeatureManager.register(new FocusUpgradesFeature());
        FeatureManager
            .register(new org.fentanylsolutions.thaumicdabblery.feature.portablehole.PortableHoleAimFeature());
        FeatureManager.register(new VisDiscountFeature());
        FeatureManager.register(new WandComponentVisDiscountFeature());
        FeatureManager.register(new WandComponentStatsFeature());
        FeatureManager.register(new ThaumcraftItemStatsFeature());
        FeatureManager.register(new ResearchScanGatesFeature());
        FeatureManager.register(new WitcheryBranchFeature());
        FeatureManager.register(
            new org.fentanylsolutions.thaumicdabblery.feature.witcheryspinningwheel.WitcherySpinningWheelFeature());
        FeatureManager
            .register(new org.fentanylsolutions.thaumicdabblery.feature.witcherybrazier.WitcheryBrazierFeature());
        FeatureManager.register(new org.fentanylsolutions.thaumicdabblery.feature.witcheryrites.WitcheryRitesFeature());
        FeatureManager.register(new org.fentanylsolutions.thaumicdabblery.feature.witcheryoven.WitcheryOvenFeature());
        FeatureManager
            .register(new org.fentanylsolutions.thaumicdabblery.feature.witcherydistillery.WitcheryDistilleryFeature());
        FeatureManager
            .register(new org.fentanylsolutions.thaumicdabblery.feature.witcherykettle.WitcheryKettleFeature());
        FeatureManager
            .register(new org.fentanylsolutions.thaumicdabblery.feature.witcherycauldron.WitcheryCauldronFeature());
    }
}
