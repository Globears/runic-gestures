package io.github.globears.runicgestures.registry;

import io.github.globears.runicgestures.RunicGestures;
import io.github.globears.runicgestures.menu.RuneTableMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, RunicGestures.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<RuneTableMenu>> RUNE_DRAWING_TABLE =
            MENUS.register("rune_drawing_table", () -> IMenuTypeExtension.create(RuneTableMenu::new));

    public static void register(IEventBus eventBus) {
        MENUS.register(eventBus);
    }

    private ModMenus() {
    }
}