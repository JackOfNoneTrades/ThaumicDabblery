package org.fentanylsolutions.thaumicdabblery.api;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import thaumcraft.api.wands.IWandRodOnUpdate;

/**
 * Lets wand caps run code the way Thaumcraft lets cores do through {@link IWandRodOnUpdate}.
 * <p>
 * A handler runs on the server every tick a wand, staff or sceptre with that cap is in a player's inventory, right
 * after its core's own handler, for any core. Casting items without a cap, such as Thaumic Bases bracelets, are
 * skipped. Each cap has at most one handler; setting another replaces it. Register during or after init, and guard
 * the call with {@code Loader.isModLoaded("thaumicdabblery")} when Thaumic Dabblery is optional.
 */
public final class WandCapHooks {

    private static final Map<String, IWandRodOnUpdate> ON_UPDATE = new ConcurrentHashMap<>();

    private WandCapHooks() {}

    /** Sets the handler for the cap with this tag, as in {@code WandCap.getTag()}; null removes it. */
    public static void setOnUpdate(String capTag, IWandRodOnUpdate handler) {
        if (capTag == null) throw new IllegalArgumentException("Cap tag cannot be null");
        if (handler == null) ON_UPDATE.remove(capTag);
        else ON_UPDATE.put(capTag, handler);
    }

    public static IWandRodOnUpdate getOnUpdate(String capTag) {
        return capTag == null ? null : ON_UPDATE.get(capTag);
    }
}
