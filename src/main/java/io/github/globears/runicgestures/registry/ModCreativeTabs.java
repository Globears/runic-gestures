package io.github.globears.runicgestures.registry;

import io.github.globears.runicgestures.RunicGestures;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, RunicGestures.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> RUNIC_GESTURES =
            TABS.register("runic_gestures", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.runic_gestures"))
                    .icon(() -> new ItemStack(ModItems.RUNE_DRAWING_TABLE.get()))
                    .displayItems((parameters, output) -> output.accept(ModItems.RUNE_DRAWING_TABLE.get()))
                    .build());

    public static void register(IEventBus eventBus) {
        TABS.register(eventBus);
    }

    private ModCreativeTabs() {
    }
}