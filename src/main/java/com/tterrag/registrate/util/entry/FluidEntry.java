package com.tterrag.registrate.util.entry;

import java.util.Optional;

import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.FluidState;
import org.jspecify.annotations.Nullable;

import com.tterrag.registrate.AbstractRegistrate;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.registries.DeferredHolder;

public class FluidEntry<T extends BaseFlowingFluid> extends RegistryEntry<Fluid, T> {

    private final @Nullable BlockEntry<? extends Block> block;

    public FluidEntry(AbstractRegistrate<?> owner, DeferredHolder<Fluid, T> delegate) {
        super(owner, delegate);
        BlockEntry<? extends Block> block = null;
        try {
            block = BlockEntry.cast(getSibling(BuiltInRegistries.BLOCK));
        } catch (IllegalArgumentException _) {} // TODO add way to get entry optionally
        this.block = block;
    }

    public FluidState getSource() {
        return get().getSource();
    }

    @SuppressWarnings({ "unchecked", "null" })
    public <B extends Block> Optional<B> getBlock() {
        return (Optional<B>) Optional.ofNullable(block).map(RegistryEntry::get);
    }

    @SuppressWarnings({ "unchecked", "null" })
    public <I extends Item> Optional<I> getBucket() {
        return BuiltInRegistries.ITEM.get(get().getBucket())
                .map(Reference::value)
                .filter(item -> item != Items.AIR)
                .map(item -> (I) item);
    }
}
