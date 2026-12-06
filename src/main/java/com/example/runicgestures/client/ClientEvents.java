package com.example.runicgestures.client;

import com.example.runicgestures.RunicGestures;
import com.example.runicgestures.registry.ModKeybinds;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = RunicGestures.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    private static boolean wasGestureKeyDown;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        boolean down = ModKeybinds.GESTURE_CAST.isDown();
        if (down && !wasGestureKeyDown) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null) {
                minecraft.player.displayClientMessage(Component.translatable("message.runic_gestures.m0_key"), true);
            }
        }
        wasGestureKeyDown = down;
    }

    private ClientEvents() {
    }
}