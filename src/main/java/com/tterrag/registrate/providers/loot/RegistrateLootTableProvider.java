package com.tterrag.registrate.providers.loot;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.Multimap;
import com.tterrag.registrate.AbstractRegistrate;
import com.tterrag.registrate.util.nullness.NonNullConsumer;
import lombok.experimental.Delegate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.util.context.ContextKeySet;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import org.apache.commons.lang3.function.TriFunction;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public class RegistrateLootTableProvider implements BootstrapContext<LootTable> {

    public interface LootType<T extends RegistrateLootTables> {

        LootType<RegistrateBlockLootTables> BLOCK = register("block", LootContextParamSets.BLOCK, RegistrateBlockLootTables::new);
        LootType<RegistrateEntityLootTables> ENTITY = register("entity", LootContextParamSets.ENTITY, RegistrateEntityLootTables::new);

        T getLootCreator(LootTableSubProvider.Context context, AbstractRegistrate<?> parent, Consumer<T> callback);

        ContextKeySet getLootSet();

        static <T extends RegistrateLootTables> LootType<T> register(String name, ContextKeySet set, TriFunction<LootTableSubProvider.Context, AbstractRegistrate<?>, Consumer<T>, T> factory) {
            LootType<T> type = new LootType<>() {
                @Override
                public T getLootCreator(LootTableSubProvider.Context context, AbstractRegistrate<?> parent, Consumer<T> callback) {
                    return factory.apply(context, parent, callback);
                }

                @Override
                public ContextKeySet getLootSet() {
                    return set;
                }
            };
            LOOT_TYPES.put(name, type);
            return type;
        }
    }

    private static final Map<String, LootType<?>> LOOT_TYPES = new HashMap<>();

    private final AbstractRegistrate<?> parent;

    @Delegate
    private final BootstrapContext<LootTable> output;
    private final Multimap<LootType<?>, Consumer<? super RegistrateLootTables>> specialLootActions = HashMultimap.create();
    private final Multimap<ContextKeySet, Consumer<LootTableSubProvider.Context>> lootActions = HashMultimap.create();

    public RegistrateLootTableProvider(AbstractRegistrate<?> parent, BootstrapContext<LootTable> output) {
        this.parent = parent;
        this.output = output;
    }

    @SuppressWarnings("unchecked")
    public <T extends RegistrateLootTables> void addLootAction(LootType<T> type, NonNullConsumer<T> action) {
        this.specialLootActions.put(type, (Consumer<RegistrateLootTables>) action);
    }

    public void addLootAction(ContextKeySet set, Consumer<LootTableSubProvider.Context> action) {
        this.lootActions.put(set, action);
    }

    private LootTableSubProvider getLootCreator(LootTableSubProvider.Context context, AbstractRegistrate<?> parent, LootType<?> type) {
        return type.getLootCreator(context, parent, cons -> specialLootActions.get(type).forEach(c -> c.accept(cons)));
    }

    public void runSubProviders() {
        ImmutableList.Builder<LootTableProvider.SubProviderEntry> subProviders = ImmutableList.builder();
        for (LootType<?> type : LOOT_TYPES.values()) {
            subProviders.add(new LootTableProvider.SubProviderEntry(context -> getLootCreator(context, parent, type), type.getLootSet()));
        }
        for (ContextKeySet set : BuiltInRegistries.CONTEXT_KEY_SET) {
            subProviders.add(new LootTableProvider.SubProviderEntry(context -> () -> lootActions.get(set).forEach(a -> a.accept(context)), set));
        }
        new LootTableProvider(Set.of(), subProviders.build()).run(output);
    }
}
