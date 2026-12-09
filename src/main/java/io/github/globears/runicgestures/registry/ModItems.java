package io.github.globears.runicgestures.registry;

import io.github.globears.runicgestures.RunicGestures;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, RunicGestures.MODID);

    public static final DeferredHolder<Item, BlockItem> RUNE_DRAWING_TABLE =
            ITEMS.register("rune_drawing_table", () -> new BlockItem(
                    ModBlocks.RUNE_DRAWING_TABLE.get(),
                    new Item.Properties()));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }

    private ModItems() {
    }
}