package com.tterrag.registrate.providers;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import com.tterrag.registrate.AbstractRegistrate;
import com.tterrag.registrate.util.DebugMarkers;
import lombok.extern.log4j.Log4j2;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;

import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Log4j2
public class RegistrateDataProvider implements DataProvider {

    @SuppressWarnings("null")
    static final BiMap<String, ProviderType<?>> TYPES = HashBiMap.create();

    static final Map<ResourceKey<? extends Registry<?>>, ProviderType<?>> TAG_TYPES = new ConcurrentHashMap<>();

    public static @Nullable String getTypeName(GeneratorType<?> type) {
        if (type instanceof ProviderType<?> prov)
            return TYPES.inverse().get(prov);
        return type.toString();
    }

    private final String mod;

    private final Map<ProviderType<?>, CompletableFuture<RegistrateProvider>> subProviderFutures = new HashMap<>();
    private final Map<ProviderType<?>, RegistrateProvider> subProviders = new HashMap<>();
    private final Map<GeneratorType<?>, Object> subGenerators = new HashMap<>();

    public RegistrateDataProvider(AbstractRegistrate<?> parent, String modid, PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        this.mod = modid;

        log.debug(DebugMarkers.DATA, "Gathering providers");

        for (ProviderType<?> type : TYPES.values()) {
            subProviderFutures.put(type, new CompletableFuture<>());
        }

        for (Map.Entry<String, ProviderType<?>> entry : TYPES.entrySet()) {
            ProviderType<?> type = entry.getValue();
            RegistrateProvider prov = ProviderType.create(type, parent, output, subProviderFutures, registries);
            if (prov instanceof RegistrateTagsProvider<?> tagsProvider && TAG_TYPES.get(tagsProvider.registry()) != type) {
                throw new IllegalStateException("Tag providers must be registered through ProviderType::registerTag");
            }
            log.debug(DebugMarkers.DATA, "Adding provider for type: {}", entry.getKey());
            subProviders.put(type, prov);
        }
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        for (Map.Entry<ProviderType<?>, RegistrateProvider> e : subProviders.entrySet()) {
            log.debug(DebugMarkers.DATA, "Generating data for type: {}", getTypeName(e.getKey()));
            CompletableFuture<RegistrateProvider> future = subProviderFutures.get(e.getKey());
            e.getValue().run(cache).whenComplete((_, throwable) -> {
                if (throwable != null) {
                    future.completeExceptionally(throwable);
                } else {
                    future.complete(e.getValue());
                }
            });
        }

        return CompletableFuture.allOf(subProviderFutures.values().toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Registrate Provider for " + mod + " [" + subProviders.values().stream().map(DataProvider::getName).collect(Collectors.joining(", ")) + "]";
    }

    @SuppressWarnings("unchecked")
    public <P> Optional<P> getSubProvider(GeneratorType<P> type) {
        if (type instanceof ProviderType<?> prov)
            return Optional.ofNullable((P) subProviders.get(prov));
        return Optional.ofNullable((P) subGenerators.get(type));
    }

    public <T> void putSubProvider(GeneratorType<? extends T> type, T gen) {
        subGenerators.put(type, gen);
    }

}
