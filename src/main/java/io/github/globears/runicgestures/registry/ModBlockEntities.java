package io.github.globears.runicgestures.registry;

import io.github.globears.runicgestures.RunicGestures;
import io.github.globears.runicgestures.block.RuneTableBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, RunicGestures.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RuneTableBlockEntity>> RUNE_DRAWING_TABLE =
            BLOCK_ENTITIES.register("rune_drawing_table", () -> BlockEntityType.Builder
                    .of(RuneTableBlockEntity::new, ModBlocks.RUNE_DRAWING_TABLE.get())
                    .build(null));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }

    private ModBlockEntities() {
    }
}