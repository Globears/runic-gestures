package io.github.globears.runicgestures;

import io.github.globears.runicgestures.registry.ModBlockEntities;
import io.github.globears.runicgestures.registry.ModBlocks;
import io.github.globears.runicgestures.registry.ModCreativeTabs;
import io.github.globears.runicgestures.registry.ModDataComponents;
import io.github.globears.runicgestures.registry.ModItems;
import io.github.globears.runicgestures.registry.ModMenus;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(RunicGestures.MODID)
public class RunicGestures {
    public static final String MODID = "runic_gestures";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RunicGestures(IEventBus modEventBus, ModContainer modContainer) {
        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModMenus.register(modEventBus);
        ModDataComponents.register(modEventBus);
        ModCreativeTabs.register(modEventBus);

        modContainer.registerConfig(ModConfig.Type.CLIENT, Config.SPEC);
    }
}