package com.tterrag.registrate.providers;

import com.tterrag.registrate.AbstractRegistrate;
import lombok.experimental.Delegate;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import java.util.function.Consumer;

public class RegistrateAdvancementProvider implements Consumer<AdvancementHolder>, BootstrapContext<Advancement> {
    private final AbstractRegistrate<?> owner;
    @Delegate
    private final BootstrapContext<Advancement> output;

    public RegistrateAdvancementProvider(AbstractRegistrate<?> owner, BootstrapContext<Advancement> output) {
        this.owner = owner;
        this.output = output;
    }

    public MutableComponent title(String category, String name, String title) {
        return owner.addLang("advancements", Identifier.fromNamespaceAndPath(category, name), "title", title);
    }

    public MutableComponent desc(String category, String name, String desc) {
        return owner.addLang("advancements", Identifier.fromNamespaceAndPath(category, name), "description", desc);
    }

    @Override
    public void accept(AdvancementHolder holder) {
        output.register(ResourceKey.create(Registries.ADVANCEMENT, holder.id()), holder.value());
    }
}
