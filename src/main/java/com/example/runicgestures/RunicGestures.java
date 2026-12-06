package com.example.runicgestures;

import com.example.runicgestures.registry.ModBlockEntities;
import com.example.runicgestures.registry.ModBlocks;
import com.example.runicgestures.registry.ModCreativeTabs;
import com.example.runicgestures.registry.ModDataComponents;
import com.example.runicgestures.registry.ModItems;
import com.example.runicgestures.registry.ModMenus;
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