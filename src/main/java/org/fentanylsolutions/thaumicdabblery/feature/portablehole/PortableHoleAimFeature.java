package org.fentanylsolutions.thaumicdabblery.feature.portablehole;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.common.config.Configuration;

import org.fentanylsolutions.thaumicdabblery.feature.Feature;
import org.fentanylsolutions.thaumicdabblery.feature.FeatureConfig;

import thaumcraft.common.config.ConfigBlocks;

/**
 * Thaumcraft's wand trace reports the face it leaves through when it starts inside a block, so the Portable Hole
 * digs away from where the player looks; it also stops at open hole blocks, which the focus cannot extend.
 */
public final class PortableHoleAimFeature implements Feature {

    public static final String ID = "portableHoleAim";

    private static volatile boolean enabled = true;

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void configure(Configuration configuration) {
        enabled = FeatureConfig.getEnabled(
            configuration,
            ID,
            true,
            "Portable Hole focus: from inside a block, open the hole in the direction you look instead of behind you, "
                + "and aim through open holes at the next block instead of failing on them.");
    }

    public static MovingObjectPosition retarget(World world, EntityPlayer player, MovingObjectPosition hit) {
        if (!enabled || player == null || hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK)
            return hit;
        Vec3 look = player.getLookVec();
        boolean hole = world.getBlock(hit.blockX, hit.blockY, hit.blockZ) == ConfigBlocks.blockHole;
        if (!hole && !leaving(hit.sideHit, look)) return hit;
        if (hole) {
            // Mirror Item.getMovingObjectPositionFromPlayer, which produced the original trace.
            double eyes = world.isRemote ? player.getEyeHeight() - player.getDefaultEyeHeight() : player.getEyeHeight();
            Vec3 start = Vec3.createVectorHelper(player.posX, player.posY + eyes, player.posZ);
            double reach = player instanceof EntityPlayerMP
                ? ((EntityPlayerMP) player).theItemInWorldManager.getBlockReachDistance()
                : 5.0D;
            hit = trace(world, start, start.addVector(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach));
            if (hit == null || !leaving(hit.sideHit, look)) return hit;
        }
        // The trace started inside this block: dig from it along the dominant look axis.
        return new MovingObjectPosition(hit.blockX, hit.blockY, hit.blockZ, entering(look), hit.hitVec);
    }

    private static boolean leaving(int side, Vec3 look) {
        switch (side) {
            case 0:
                return look.yCoord < 0;
            case 1:
                return look.yCoord > 0;
            case 2:
                return look.zCoord < 0;
            case 3:
                return look.zCoord > 0;
            case 4:
                return look.xCoord < 0;
            case 5:
                return look.xCoord > 0;
            default:
                return false;
        }
    }

    /** The face a ray travelling along the look axis enters through; the focus digs away from it. */
    private static int entering(Vec3 look) {
        double x = Math.abs(look.xCoord), y = Math.abs(look.yCoord), z = Math.abs(look.zCoord);
        if (y >= x && y >= z) return look.yCoord > 0 ? 0 : 1;
        if (x >= z) return look.xCoord > 0 ? 4 : 5;
        return look.zCoord > 0 ? 2 : 3;
    }

    /** World.rayTraceBlocks with liquids, stepping through open hole blocks instead of stopping at them. */
    private static MovingObjectPosition trace(World world, Vec3 start, Vec3 end) {
        int x = MathHelper.floor_double(start.xCoord), y = MathHelper.floor_double(start.yCoord),
            z = MathHelper.floor_double(start.zCoord);
        double dx = end.xCoord - start.xCoord, dy = end.yCoord - start.yCoord, dz = end.zCoord - start.zCoord;
        int stepX = dx > 0 ? 1 : dx < 0 ? -1 : 0, stepY = dy > 0 ? 1 : dy < 0 ? -1 : 0,
            stepZ = dz > 0 ? 1 : dz < 0 ? -1 : 0;
        double maxX = boundary(start.xCoord, x, dx), maxY = boundary(start.yCoord, y, dy),
            maxZ = boundary(start.zCoord, z, dz);
        double deltaX = stepX == 0 ? Double.MAX_VALUE : Math.abs(1 / dx),
            deltaY = stepY == 0 ? Double.MAX_VALUE : Math.abs(1 / dy),
            deltaZ = stepZ == 0 ? Double.MAX_VALUE : Math.abs(1 / dz);
        for (int i = 0; i < 256; i++) {
            Block block = world.getBlock(x, y, z);
            if (block != ConfigBlocks.blockHole && block.canCollideCheck(world.getBlockMetadata(x, y, z), true)) {
                MovingObjectPosition hit = block.collisionRayTrace(world, x, y, z, start, end);
                if (hit != null) return hit;
            }
            if (maxX < maxY && maxX < maxZ) {
                if (maxX > 1) return null;
                x += stepX;
                maxX += deltaX;
            } else if (maxY < maxZ) {
                if (maxY > 1) return null;
                y += stepY;
                maxY += deltaY;
            } else {
                if (maxZ > 1) return null;
                z += stepZ;
                maxZ += deltaZ;
            }
        }
        return null;
    }

    private static double boundary(double start, int cell, double delta) {
        if (delta > 0) return (cell + 1 - start) / delta;
        if (delta < 0) return (cell - start) / delta;
        return Double.MAX_VALUE;
    }
}
