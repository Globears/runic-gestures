package com.example.runicgestures.registry;

import com.example.runicgestures.RunicGestures;
import com.example.runicgestures.network.GestureCastPacket;
import com.example.runicgestures.network.SaveGesturePacket;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = RunicGestures.MODID)
public final class ModPayloads {
    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(RunicGestures.MODID).versioned("1.0.0");
        registrar.playToServer(GestureCastPacket.TYPE, GestureCastPacket.STREAM_CODEC, GestureCastPacket::handle);
        registrar.playToServer(SaveGesturePacket.TYPE, SaveGesturePacket.STREAM_CODEC, SaveGesturePacket::handle);
    }

    private ModPayloads() {
    }
}