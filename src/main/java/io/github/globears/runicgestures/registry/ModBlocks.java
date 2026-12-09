package io.github.globears.runicgestures.registry;

import io.github.globears.runicgestures.RunicGestures;
import io.github.globears.runicgestures.block.RuneTableBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    private static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(Registries.BLOCK, RunicGestures.MODID);

    public static final DeferredHolder<Block, RuneTableBlock> RUNE_DRAWING_TABLE =
            BLOCKS.register("rune_drawing_table", () -> new RuneTableBlock(
                    BlockBehaviour.Properties.of()
                            .strength(2.5F)
                            .sound(SoundType.WOOD)));

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }

    private ModBlocks() {
    }
}