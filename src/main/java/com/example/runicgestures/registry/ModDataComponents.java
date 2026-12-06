package com.example.runicgestures.registry;

import com.example.runicgestures.RunicGestures;
import com.example.runicgestures.gesture.GestureData;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, RunicGestures.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GestureData>> GESTURES =
            COMPONENTS.register("gestures", () -> DataComponentType.<GestureData>builder()
                    .persistent(GestureData.CODEC)
                    .networkSynchronized(GestureData.STREAM_CODEC)
                    .cacheEncoding()
                    .build());

    public static void register(IEventBus eventBus) {
        COMPONENTS.register(eventBus);
    }

    public static GestureData get(ItemStack stack) {
        return stack.getOrDefault(GESTURES.get(), GestureData.EMPTY);
    }

    public static void set(ItemStack stack, GestureData data) {
        stack.set(GESTURES.get(), data);
    }

    public static void clear(ItemStack stack) {
        stack.remove(GESTURES.get());
    }

    private ModDataComponents() {
    }
}