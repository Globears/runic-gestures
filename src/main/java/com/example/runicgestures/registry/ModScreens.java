package com.example.runicgestures.registry;

import com.example.runicgestures.RunicGestures;
import com.example.runicgestures.client.RuneTableScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = RunicGestures.MODID, value = Dist.CLIENT)
public final class ModScreens {
    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(ModMenus.RUNE_DRAWING_TABLE.get(), RuneTableScreen::new);
    }

    private ModScreens() {
    }
}