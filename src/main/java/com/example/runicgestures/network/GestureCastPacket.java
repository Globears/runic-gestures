package com.example.runicgestures.network;

import com.example.runicgestures.RunicGestures;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * M0 placeholder. The server-side cast will be implemented in M3.
 */
public record GestureCastPacket(int slotIndex, float yaw, float pitch) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<GestureCastPacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(RunicGestures.MODID, "gesture_cast"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GestureCastPacket> STREAM_CODEC =
            CustomPacketPayload.codec(GestureCastPacket::write, GestureCastPacket::new);

    public GestureCastPacket(FriendlyByteBuf buffer) {
        this(buffer.readInt(), buffer.readFloat(), buffer.readFloat());
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeInt(this.slotIndex);
        buffer.writeFloat(this.yaw);
        buffer.writeFloat(this.pitch);
    }

    public static void handle(GestureCastPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> RunicGestures.LOGGER.info(
                "Gesture cast packet received: slot={}, yaw={}, pitch={}. Server cast is implemented in M3.",
                packet.slotIndex, packet.yaw, packet.pitch));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}