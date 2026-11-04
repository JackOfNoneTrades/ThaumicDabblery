package tdtest;

import cpw.mods.fml.common.*;
import cpw.mods.fml.common.event.*;

@Mod(modid = "tdcycleserverprobe", name = "Cycling page server probe", version = "1", dependencies = "required-after:thaumicdabblery", acceptableRemoteVersions = "*")
public final class CyclingPageServerProbe {

    @Mod.EventHandler
    public void started(FMLServerStartedEvent event) {
        CyclingPageChecks checks = new CyclingPageChecks();
        try {
            checks.run();
            System.out.println("TD_CYCLING_SERVER_PASS checks=" + checks.checks);
        } catch (Throwable t) {
            System.out.println("TD_CYCLING_SERVER_FAILED checks=" + checks.checks);
            t.printStackTrace();
        } finally {
            if (!Boolean.getBoolean("td.cycling.network")) FMLCommonHandler.instance().getMinecraftServerInstance().func_71263_m();
        }
    }
}
