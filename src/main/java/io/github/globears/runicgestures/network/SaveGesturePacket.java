package io.github.globears.runicgestures.network;

import io.github.globears.runicgestures.RunicGestures;
import io.github.globears.runicgestures.gesture.GestureProcessing;
import io.github.globears.runicgestures.gesture.GestureTemplate;
import io.github.globears.runicgestures.gesture.Point2;
import io.github.globears.runicgestures.menu.RuneTableMenu;
import io.github.globears.runicgestures.registry.ModDataComponents;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Client -> server: store (or, for an empty point list, delete) the gesture for one spellbook slot.
 *
 * <p>The client only sends the stroke; the server resolves the spellbook, the slot's current
 * spell id and the final template itself. An empty point list means "delete this slot's gesture".
 */
public record SaveGesturePacket(int containerId, int slotIndex, List<Point2> points, float indicativeAngle)
        implements CustomPacketPayload {
    public static final int MAX_POINTS = 256;
    /** Minimum normalized stroke length accepted by the server (canvas units, roughly [-1, 1]). */
    public static final double MIN_PATH_LENGTH = 0.1;

    public static final CustomPacketPayload.Type<SaveGesturePacket> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(
                    RunicGestures.MODID, "save_gesture"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SaveGesturePacket> STREAM_CODEC =
            CustomPacketPayload.codec(SaveGesturePacket::write, SaveGesturePacket::new);

    public SaveGesturePacket {
        points = List.copyOf(points);
    }

    public SaveGesturePacket(FriendlyByteBuf buffer) {
        this(buffer.readInt(), buffer.readInt(), readPoints(buffer), buffer.readFloat());
    }

    private static List<Point2> readPoints(FriendlyByteBuf buffer) {
        int size = buffer.readInt();
        if (size < 0 || size > MAX_POINTS) {
            throw new IllegalArgumentException("Invalid gesture point count: " + size);
        }
        List<Point2> result = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            result.add(Point2.STREAM_CODEC.decode(buffer));
        }
        return result;
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeInt(this.containerId);
        buffer.writeInt(this.slotIndex);
        buffer.writeInt(this.points.size());
        for (Point2 point : this.points) {
            Point2.STREAM_CODEC.encode(buffer, point);
        }
        buffer.writeFloat(this.indicativeAngle);
    }

    public static void handle(SaveGesturePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!(player.containerMenu instanceof RuneTableMenu menu)
                    || menu.containerId != packet.containerId) {
                reject(player, packet, "no matching rune table menu");
                return;
            }

            ItemStack book = menu.getSpellbookSlot().getItem();
            if (book.isEmpty() || !ISpellContainer.isSpellContainer(book)) {
                reject(player, packet, "slot does not contain a spellbook");
                return;
            }

            ISpellContainer container = ISpellContainer.get(book);
            if (container == null
                    || packet.slotIndex < 0
                    || packet.slotIndex >= container.getMaxSpellCount()) {
                reject(player, packet, "invalid slot index");
                return;
            }

            SpellData data = container.getSpellAtIndex(packet.slotIndex);
            if (data == SpellData.EMPTY || data.getSpell() == null) {
                reject(player, packet, "slot has no spell");
                return;
            }

            if (!validPoints(packet.points)) {
                reject(player, packet, "invalid gesture points");
                return;
            }

            if (packet.points.isEmpty()) {
                ModDataComponents.removeTemplate(book, packet.slotIndex);
            } else {
                if (GestureProcessing.pathLength(packet.points) < MIN_PATH_LENGTH) {
                    reject(player, packet, "gesture too short");
                    return;
                }
                // Recompute the angle instead of trusting the packet: the stored template must be
                // self-consistent with its own points.
                GestureTemplate template = GestureTemplate.create(
                        packet.slotIndex, data.getSpell().getSpellId(), packet.points);
                ModDataComponents.setTemplate(book, template);
            }

            menu.getSpellbookSlot().setChanged();
            menu.broadcastChanges();
            if (RunicGestures.LOGGER.isDebugEnabled()) {
                RunicGestures.LOGGER.debug("Saved gesture for slot {} ({} points) for {}",
                        packet.slotIndex, packet.points.size(), player.getGameProfile().getName());
            }
        });
    }

    private static boolean validPoints(List<Point2> points) {
        if (points.size() > MAX_POINTS) {
            return false;
        }
        for (Point2 point : points) {
            if (!Float.isFinite(point.x()) || !Float.isFinite(point.y())) {
                return false;
            }
            // Client canvas is [-1, 1]; allow some slack but reject absurd values.
            if (Math.abs(point.x()) > 4.0f || Math.abs(point.y()) > 4.0f) {
                return false;
            }
        }
        return true;
    }

    private static void reject(ServerPlayer player, SaveGesturePacket packet, String reason) {
        RunicGestures.LOGGER.warn("Rejected save gesture packet from {} for slot {}: {}",
                player.getGameProfile().getName(), packet.slotIndex, reason);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}