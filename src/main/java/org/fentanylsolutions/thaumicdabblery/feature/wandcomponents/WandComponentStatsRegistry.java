package org.fentanylsolutions.thaumicdabblery.feature.wandcomponents;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.wands.IWandRodOnUpdate;
import thaumcraft.api.wands.WandCap;
import thaumcraft.api.wands.WandRod;
import thaumcraft.common.items.wands.ItemWandCasting;
import thaumcraft.common.items.wands.WandRodPrimalOnUpdate;

/** Reloadable rules. An absent regeneration program inherits; an empty one explicitly disables TC regeneration. */
public final class WandComponentStatsRegistry {

    // Leave room for sceptre scaling and adding another full charge in Thaumcraft's integer arithmetic.
    public static final int MAX_CAPACITY = Integer.MAX_VALUE / 300;
    private static final Map<String, NativeValue> NATIVE_VALUES = new LinkedHashMap<>();
    private static final Map<Object, Integer> CAPACITIES = new HashMap<>();
    private static final Map<Object, Integer> POTENCY = new HashMap<>();
    private static final Map<Object, Map<Aspect, Regeneration>> REGENERATION = new HashMap<>();
    // Keyed by CapKey: a rule for one cap and one core replaces that cap's rule for every core.
    private static final Map<Object, Integer> CAP_POTENCY = new HashMap<>();
    private static final Map<Object, Map<Aspect, Regeneration>> CAP_REGENERATION = new HashMap<>();

    private WandComponentStatsRegistry() {}

    public static synchronized Runnable setCapCost(WandCap cap, int cost) {
        requireCraftCost(cost);
        return setNative("cap:" + cap.getTag(), cap::getCraftCost, cap::setCraftCost, cost);
    }

    public static synchronized Runnable setCoreCost(WandRod rod, int cost) {
        requireCraftCost(cost);
        return setNative("cost:" + rod.getTag(), rod::getCraftCost, rod::setCraftCost, cost);
    }

    public static synchronized Runnable setCoreCapacity(WandRod rod, int capacity) {
        requireCapacity(capacity);
        return setNative("capacity:" + rod.getTag(), rod::getCapacity, rod::setCapacity, capacity);
    }

    public static synchronized Runnable setCastingCapacity(ItemStack stack, int capacity) {
        requireCapacity(capacity);
        return replace(CAPACITIES, castingKey(stack), capacity);
    }

    public static synchronized Runnable setPotency(Object target, int levels) {
        if (levels < 0 || levels > Short.MAX_VALUE) {
            throw new IllegalArgumentException("Innate Potency must be between 0 and 32767");
        }
        return replace(POTENCY, target, levels);
    }

    public static synchronized Runnable setRegeneration(Object target, Aspect aspect, int interval, double amount,
        int ceilingPercent) {
        return setRegeneration(REGENERATION, target, aspect, interval, amount, ceilingPercent);
    }

    /** A cap rule for every core when coreTag is null, otherwise only for wands with that core. */
    public static Object capKey(String capTag, String coreTag) {
        return new CapKey(capTag, coreTag);
    }

    public static synchronized Runnable setCapPotency(Object key, int levels) {
        if (levels < -Short.MAX_VALUE || levels > Short.MAX_VALUE) {
            throw new IllegalArgumentException("Cap Potency must be between -32767 and 32767");
        }
        return replace(CAP_POTENCY, key, levels);
    }

    public static synchronized Runnable setCapRegeneration(Object key, Aspect aspect, int interval, double amount,
        int ceilingPercent) {
        return setRegeneration(CAP_REGENERATION, key, aspect, interval, amount, ceilingPercent);
    }

    public static synchronized Runnable disableCapRegeneration(Object key) {
        return replace(CAP_REGENERATION, key, Collections.emptyMap());
    }

    public static synchronized Runnable resetCapRegeneration(Object key) {
        return replace(CAP_REGENERATION, key, null);
    }

    private static Runnable setRegeneration(Map<Object, Map<Aspect, Regeneration>> rules, Object target, Aspect aspect,
        int interval, double amount, int ceilingPercent) {
        if (aspect == null || !aspect.isPrimal()) {
            throw new IllegalArgumentException("Vis regeneration requires a primal aspect");
        }
        if (interval < 1 || !Double.isFinite(amount)
            || amount < 0.01
            || amount > MAX_CAPACITY
            || ceilingPercent < 1
            || ceilingPercent > 100) {
            throw new IllegalArgumentException(
                "Regeneration requires interval >= 1 tick, amount between 0.01 and " + MAX_CAPACITY
                    + " Vis, and a ceiling between 1 and 100 percent");
        }
        Map<Aspect, Regeneration> previous = rules.get(target);
        Map<Aspect, Regeneration> next = previous == null ? new LinkedHashMap<>() : new LinkedHashMap<>(previous);
        next.put(aspect, new Regeneration(interval, (int) Math.round(amount * 100), ceilingPercent));
        return replace(rules, target, Collections.unmodifiableMap(next));
    }

    public static synchronized Runnable disableRegeneration(Object target) {
        return replace(REGENERATION, target, Collections.emptyMap());
    }

    public static synchronized Runnable resetRegeneration(Object target) {
        return replace(REGENERATION, target, null);
    }

    public static Object castingKey(ItemStack stack) {
        return new CastingKey(stack.getItem(), stack.getItemDamage());
    }

    public static synchronized Integer getPotency(ItemStack stack) {
        return resolve(POTENCY, stack);
    }

    public static synchronized Integer getCorePotency(String coreId) {
        return POTENCY.get(coreId);
    }

    public static synchronized Map<Aspect, Regeneration> getCoreRegeneration(String coreId) {
        return REGENERATION.get(coreId);
    }

    public static synchronized Map<Aspect, Regeneration> getRegeneration(ItemStack stack) {
        return resolve(REGENERATION, stack);
    }

    public static synchronized Integer getCapPotency(ItemStack stack) {
        return resolveCap(CAP_POTENCY, stack);
    }

    public static synchronized Map<Aspect, Regeneration> getCapRegeneration(ItemStack stack) {
        return resolveCap(CAP_REGENERATION, stack);
    }

    public static synchronized Integer getCapPotency(String capTag, String coreTag) {
        return CAP_POTENCY.get(new CapKey(capTag, coreTag));
    }

    public static synchronized Map<Aspect, Regeneration> getCapRegeneration(String capTag, String coreTag) {
        return CAP_REGENERATION.get(new CapKey(capTag, coreTag));
    }

    /** Cores with their own rules for this cap, in script order. */
    public static synchronized List<String> getCapCores(String capTag) {
        List<String> cores = new ArrayList<>();
        for (Map<Object, ?> rules : Arrays.asList(CAP_POTENCY, CAP_REGENERATION)) {
            for (Object key : rules.keySet()) {
                CapKey cap = (CapKey) key;
                if (cap.cap.equals(capTag) && cap.core != null && !cores.contains(cap.core)) cores.add(cap.core);
            }
        }
        return cores;
    }

    /**
     * The cap a wand, staff or sceptre was built with. Casting items without a cap tag, such as Thaumic Bases
     * bracelets, report Thaumcraft's default iron cap, which they do not have.
     */
    public static WandCap explicitCap(ItemStack stack) {
        if (!(stack.getItem() instanceof ItemWandCasting) || !stack.hasTagCompound()
            || !stack.getTagCompound()
                .hasKey("cap"))
            return null;
        return ((ItemWandCasting) stack.getItem()).getCap(stack);
    }

    public static synchronized int capacity(ItemStack stack, int nativeCapacity) {
        if (!WandComponentStatsFeature.isEnabled()) return nativeCapacity;
        Integer capacity = resolveCasting(CAPACITIES, stack);
        return capacity == null ? nativeCapacity : capacity * 100;
    }

    public static void updateNative(IWandRodOnUpdate update, ItemStack stack, EntityPlayer player) {
        // Only replace base TC's callback. Addon conversions and other abilities remain untouched.
        if (!WandComponentStatsFeature.isEnabled() || getRegeneration(stack) == null
            || update.getClass() != WandRodPrimalOnUpdate.class) {
            update.onUpdate(stack, player);
        }
    }

    public static synchronized void tick(ItemStack stack, EntityPlayer player) {
        if (!WandComponentStatsFeature.isEnabled()) return;
        ItemWandCasting wand = (ItemWandCasting) stack.getItem();
        int maximum = wand.getMaxVis(stack);
        Map<Aspect, Regeneration> program = getRegeneration(stack);
        if (hasCapacityRule(stack)) {
            for (Aspect aspect : Aspect.getPrimalAspects()) {
                int stored = wand.getVis(stack, aspect);
                if (stored > maximum) wand.storeVis(stack, aspect, maximum);
            }
        }
        regenerate(wand, stack, player, program, maximum);
        regenerate(wand, stack, player, getCapRegeneration(stack), maximum);
    }

    private static void regenerate(ItemWandCasting wand, ItemStack stack, EntityPlayer player,
        Map<Aspect, Regeneration> program, int maximum) {
        if (program == null) return;
        for (Map.Entry<Aspect, Regeneration> entry : program.entrySet()) {
            Regeneration rule = entry.getValue();
            if (player.ticksExisted % rule.interval != 0) continue;
            int ceiling = (int) ((long) maximum * rule.ceilingPercent / 100);
            int stored = wand.getVis(stack, entry.getKey());
            if (stored < ceiling) {
                wand.storeVis(stack, entry.getKey(), (int) Math.min(ceiling, (long) stored + rule.amount));
            }
        }
    }

    private static boolean hasCapacityRule(ItemStack stack) {
        WandRod rod = ((ItemWandCasting) stack.getItem()).getRod(stack);
        return resolveCasting(CAPACITIES, stack) != null
            || rod != null && NATIVE_VALUES.containsKey("capacity:" + rod.getTag());
    }

    private static <T> T resolve(Map<Object, T> rules, ItemStack stack) {
        T value = resolveCasting(rules, stack);
        WandRod rod = ((ItemWandCasting) stack.getItem()).getRod(stack);
        return value != null || rod == null ? value : rules.get(rod.getTag());
    }

    private static <T> T resolveCap(Map<Object, T> rules, ItemStack stack) {
        WandCap cap = explicitCap(stack);
        if (cap == null) return null;
        WandRod rod = ((ItemWandCasting) stack.getItem()).getRod(stack);
        T value = rod == null ? null : rules.get(new CapKey(cap.getTag(), rod.getTag()));
        return value != null ? value : rules.get(new CapKey(cap.getTag(), null));
    }

    private static <T> T resolveCasting(Map<Object, T> rules, ItemStack stack) {
        T value = rules.get(castingKey(stack));
        return value != null ? value : rules.get(new CastingKey(stack.getItem(), OreDictionary.WILDCARD_VALUE));
    }

    private static <T> Runnable replace(Map<Object, T> rules, Object key, T value) {
        T previous = rules.get(key);
        putOrRemove(rules, key, value);
        return () -> {
            synchronized (WandComponentStatsRegistry.class) {
                putOrRemove(rules, key, previous);
            }
        };
    }

    private static <K, V> void putOrRemove(Map<K, V> map, K key, V value) {
        if (value == null) map.remove(key);
        else map.put(key, value);
    }

    private static Runnable setNative(String key, IntSupplier getter, IntConsumer setter, int value) {
        NativeValue previous = NATIVE_VALUES.get(key);
        int original = previous == null ? getter.getAsInt() : previous.original;
        NativeValue next = new NativeValue(setter, original, value);
        NATIVE_VALUES.put(key, next);
        next.apply();
        return () -> {
            synchronized (WandComponentStatsRegistry.class) {
                putOrRemove(NATIVE_VALUES, key, previous);
                if (previous == null) setter.accept(original);
                else previous.apply();
            }
        };
    }

    public static synchronized void refreshNativeValues() {
        for (NativeValue value : NATIVE_VALUES.values()) value.apply();
    }

    private static void requireCapacity(int capacity) {
        if (capacity < 1 || capacity > MAX_CAPACITY) {
            throw new IllegalArgumentException("Vis capacity must be between 1 and " + MAX_CAPACITY);
        }
    }

    private static void requireCraftCost(int cost) {
        if (cost < 0 || cost > Short.MAX_VALUE) {
            throw new IllegalArgumentException("Wand crafting cost/multiplier must be between 0 and 32767");
        }
    }

    public static final class Regeneration {

        public final int interval;
        public final int amount;
        public final int ceilingPercent;

        private Regeneration(int interval, int amount, int ceilingPercent) {
            this.interval = interval;
            this.amount = amount;
            this.ceilingPercent = ceilingPercent;
        }
    }

    private static final class NativeValue {

        private final IntConsumer setter;
        private final int original;
        private final int value;

        private NativeValue(IntConsumer setter, int original, int value) {
            this.setter = setter;
            this.original = original;
            this.value = value;
        }

        private void apply() {
            setter.accept(WandComponentStatsFeature.isEnabled() ? value : original);
        }
    }

    private static final class CapKey {

        private final String cap;
        private final String core;

        private CapKey(String cap, String core) {
            this.cap = cap;
            this.core = core;
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof CapKey)) return false;
            CapKey key = (CapKey) other;
            return cap.equals(key.cap) && Objects.equals(core, key.core);
        }

        @Override
        public int hashCode() {
            return cap.hashCode() * 31 + Objects.hashCode(core);
        }
    }

    private static final class CastingKey {

        private final Item item;
        private final int metadata;

        private CastingKey(Item item, int metadata) {
            this.item = item;
            this.metadata = metadata;
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof CastingKey)) return false;
            CastingKey key = (CastingKey) other;
            return item == key.item && metadata == key.metadata;
        }

        @Override
        public int hashCode() {
            return System.identityHashCode(item) * 31 + metadata;
        }
    }
}
