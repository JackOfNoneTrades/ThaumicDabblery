package tdtest;

import java.util.*;
import com.mojang.authlib.GameProfile;
import com.kentington.thaumichorizons.common.ThaumicHorizons;
import com.kentington.thaumichorizons.common.items.ItemInfusionCheat;
import com.kentington.thaumichorizons.common.tiles.TileVat;
import net.minecraft.entity.*;
import net.minecraft.entity.monster.*;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;
import thaumcraft.common.entities.monster.EntityPech;
import thaumcraft.common.lib.research.ResearchManager;

/** Horizons' native vat target exclusions, and exact-species opt-ins through CreatureInfusion.allowTarget. */
public final class CreatureTargetChecks {
 public static final String API="mods.thaumichorizons.CreatureInfusion.";
 public static final String SUB_GHAST="tdtest.SubGhast";
 private final CustomCreatureChecks c;
 private final WorldServer world;
 private final EntityPlayerMP player;
 public static class SubGhast extends EntityGhast{public SubGhast(World world){super(world);}}
 public CreatureTargetChecks(CustomCreatureChecks checks,WorldServer world){c=checks;this.world=world;player=FakePlayerFactory.get(world,new GameProfile(UUID.randomUUID(),"TargetProbe"));}
 public static String allow(String mob){return API+"allowTarget(\""+mob+"\");\n";}
 private boolean target(EntityLiving entity){return c.vat(world,entity,"cookie").isValidInfusionTarget();}
 private boolean cheat(EntityLiving entity){return ((ItemInfusionCheat)ThaumicHorizons.itemInfusionCheat).isValidInfusionTarget(entity);}
 @SuppressWarnings("unchecked")
 public void run()throws Exception{
  EntityList.field_75625_b.put(SUB_GHAST,SubGhast.class);EntityList.field_75626_c.put(SubGhast.class,SUB_GHAST);
  String name=player.func_70005_c_();thaumcraft.common.Thaumcraft.proxy.getPlayerKnowledge().researchCompleted.put(name,new ArrayList<String>());
  try{
   c.base.script("");
   c.check(!target(new EntityGhast(world))&&!target(new EntityIronGolem(world))&&!target(new EntitySnowman(world))&&!target(new EntityPech(world))&&!target(new EntityZombie(world)),"native exclusions apply without scripts");
   // Horizons tests its class ban list in reverse: Magma Cube bans plain Slimes, while Ghast subclasses pass.
   c.check(!target(new EntitySlime(world))&&target(new SubGhast(world))&&target(new EntityPig(world)),"reversed native ban list reproduced");
   c.check(!cheat(new EntityGhast(world))&&cheat(new EntityPig(world)),"infusion cheat item shares native exclusions");
   c.base.script(CustomCreatureChecks.add("custom:subghast","",SUB_GHAST,"Pig","cookie"));c.check(c.base.entries().containsKey("custom:subghast"),"scripts accept subclasses Horizons accepts");
   c.base.script(CustomCreatureChecks.add("custom:slime","","Slime","Pig","cookie"));c.check(!c.base.entries().containsKey("custom:slime"),"scripts reject inputs Horizons excludes");

   String allowed=allow("Ghast")+allow("VillagerGolem")+allow("Thaumcraft.Pech")+allow("Slime")+allow("Zombie")+allow("Ghast");
   c.base.script(allowed+CustomCreatureChecks.add("custom:slime","","Slime","Pig","cookie")+CreatureInfusionChecks.set("upgrade:4","",0,"","<minecraft:cookie>"));
   c.check(target(new EntityGhast(world))&&target(new EntityIronGolem(world))&&target(new EntityPech(world))&&target(new EntitySlime(world))&&target(new EntityZombie(world)),"allowed species become vat targets");
   c.check(!target(new EntityMagmaCube(world))&&!target(new EntitySnowman(world))&&!target(new EntityPigZombie(world)),"allowances are exact species, not related classes");
   c.check(cheat(new EntityGhast(world))&&!cheat(new EntityMagmaCube(world)),"infusion cheat item follows allowances");
   c.check(c.base.entries().containsKey("custom:slime"),"allowed species accepted as script inputs");
   for(EntityLiving subject:new EntityLiving[]{new EntityGhast(world),new EntityZombie(world)}){
    TileVat vat=c.vat(world,subject,"cookie");c.start(vat,world,player);c.check(vat.mode==2,"native upgrade starts on allowed "+subject.getClass().getSimpleName());c.complete(vat,world);
    c.check(c.props(vat.getEntityContained()).hasInfusion(4),"native upgrade recorded on allowed "+subject.getClass().getSimpleName());
   }
   TileVat slime=c.vat(world,new EntitySlime(world),"cookie");c.base.script(allowed+CustomCreatureChecks.add("custom:slime","","Slime","Pig","cookie"));c.start(slime,world,player);c.check(slime.mode==2,"scripted transformation starts on allowed species");c.complete(slime,world);c.check(slime.getEntityContained() instanceof EntityPig,"allowed species transforms");

   c.base.script("");
   c.check(!target(new EntityGhast(world))&&!target(new EntitySlime(world))&&!target(new EntityZombie(world))&&!cheat(new EntityGhast(world)),"reload restores native exclusions");
   c.base.script(allow("Missing")+allow("Item"));c.check(!target(new EntityGhast(world)),"invalid allowances rejected");
  }finally{c.base.script("");EntityList.field_75625_b.remove(SUB_GHAST);EntityList.field_75626_c.remove(SubGhast.class);}
 }
}
