// Thaumic Dabblery cycling recipe page demo. Supports either ModTweaker fork.
// Open the Thaumonomicon's "Cycling Demo" tab. Each recipe page shows its recipes in turn, one per second.
// Remove this script and /mt reload to remove the demo research and its ring and charm recipes.
import mods.thaumcraft.Research;
import mods.thaumcraft.Infusion;
import mods.thaumcraft.Arcane;

Research.addTab("TD_CYCLE_DEMO", "minecraft", "textures/items/gold_nugget.png");
game.setLocalization("en_US", "tc.research_category.TD_CYCLE_DEMO", "Cycling Demo");

// Six infusion recipes for differently tagged rings: an "elemental" page like the Balanced Shard page.
val ring = <Thaumcraft:ItemBaubleBlanks:1>;
val salis = <Thaumcraft:ItemResource:14>;
val aer = ring.withTag({display: {Name: "Ring of Aer"}, tdElement: "aer"});
val ignis = ring.withTag({display: {Name: "Ring of Ignis"}, tdElement: "ignis"});
val aqua = ring.withTag({display: {Name: "Ring of Aqua"}, tdElement: "aqua"});
val terra = ring.withTag({display: {Name: "Ring of Terra"}, tdElement: "terra"});
val ordo = ring.withTag({display: {Name: "Ring of Ordo"}, tdElement: "ordo"});
val perditio = ring.withTag({display: {Name: "Ring of Perditio"}, tdElement: "perditio"});

Research.addResearch("TD_ELEMENTAL_RINGS", "TD_CYCLE_DEMO", "", 0, 0, 0, ring);
Research.setAutoUnlock("TD_ELEMENTAL_RINGS", true);
game.setLocalization("en_US", "tc.research_name.TD_ELEMENTAL_RINGS", "Elemental Rings");
game.setLocalization("en_US", "tc.research_text.TD_ELEMENTAL_RINGS", "A cycling recipe page demonstration");
game.setLocalization("en_US", "td.research_page.elemental_rings", "One page shows all six elemental rings in turn. Each ring uses the shard of its own element.<BR>The next spread cycles the three mundane baubles beside the six Balanced Shard recipes. Pages of different lengths cycle independently.<BR>This research unlocks automatically.");

Infusion.addRecipe("TD_ELEMENTAL_RINGS", ring, [<Thaumcraft:ItemShard:0>, <Thaumcraft:ItemShard:0>, salis, salis], "aer 16, praecantatio 8", aer, 2);
Infusion.addRecipe("TD_ELEMENTAL_RINGS", ring, [<Thaumcraft:ItemShard:1>, <Thaumcraft:ItemShard:1>, salis, salis], "ignis 16, praecantatio 8", ignis, 2);
Infusion.addRecipe("TD_ELEMENTAL_RINGS", ring, [<Thaumcraft:ItemShard:2>, <Thaumcraft:ItemShard:2>, salis, salis], "aqua 16, praecantatio 8", aqua, 2);
Infusion.addRecipe("TD_ELEMENTAL_RINGS", ring, [<Thaumcraft:ItemShard:3>, <Thaumcraft:ItemShard:3>, salis, salis], "terra 16, praecantatio 8", terra, 2);
Infusion.addRecipe("TD_ELEMENTAL_RINGS", ring, [<Thaumcraft:ItemShard:4>, <Thaumcraft:ItemShard:4>, salis, salis], "ordo 16, praecantatio 8", ordo, 2);
Infusion.addRecipe("TD_ELEMENTAL_RINGS", ring, [<Thaumcraft:ItemShard:5>, <Thaumcraft:ItemShard:5>, salis, salis], "perditio 16, praecantatio 8", perditio, 2);

Research.addPage("TD_ELEMENTAL_RINGS", "td.research_page.elemental_rings");
// Recipes must be added before the page that shows them. Pages list outputs, like ModTweaker's other page helpers.
Research.addCyclingInfusionPage("TD_ELEMENTAL_RINGS", [aer, ignis, aqua, terra, ordo, perditio]);
// Wildcard metadata collects every variant: Thaumcraft's mundane amulet, ring and belt.
Research.addCyclingCraftingPage("TD_ELEMENTAL_RINGS", [<Thaumcraft:ItemBaubleBlanks:*>]);
// Several recipes for one output: the same six recipes as Thaumcraft's own Balanced Shard page.
Research.addCyclingCruciblePage("TD_ELEMENTAL_RINGS", [<Thaumcraft:ItemShard:6>]);

// Native and scripted arcane recipes on one page, in the order their outputs are listed.
Research.addResearch("TD_CYCLE_CHARMS", "TD_CYCLE_DEMO", "", 2, 0, 0, <Thaumcraft:ItemResource:15>);
Research.setAutoUnlock("TD_CYCLE_CHARMS", true);
game.setLocalization("en_US", "tc.research_name.TD_CYCLE_CHARMS", "Charm Alternatives");
game.setLocalization("en_US", "tc.research_text.TD_CYCLE_CHARMS", "Native and scripted arcane recipes");
game.setLocalization("en_US", "td.research_page.cycle_charms", "The facing page cycles Thaumcraft's Primal Charm recipe, a scripted alternative, and Mirrored Glass.<BR>This research unlocks automatically.");
Arcane.addShapeless("TD_CYCLE_CHARMS", <Thaumcraft:ItemResource:15>, "aer 10, ignis 10, aqua 10, terra 10, ordo 10, perditio 10", [<Thaumcraft:ItemShard:6>, <minecraft:gold_ingot>]);
Research.addPage("TD_CYCLE_CHARMS", "td.research_page.cycle_charms");
Research.addCyclingArcanePage("TD_CYCLE_CHARMS", [<Thaumcraft:ItemResource:15>, <Thaumcraft:ItemResource:10>]);
