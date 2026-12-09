package io.github.globears.runicgestures.network;

import io.github.globears.runicgestures.RunicGestures;
import io.github.globears.runicgestures.gesture.CastSwitchPolicy;
import io.github.globears.runicgestures.gesture.GestureTemplate;
import io.github.globears.runicgestures.registry.ModDataComponents;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastResult;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.network.casting.CancelCastPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client -> server: the player finished a gesture stroke and matched it to a spellbook slot.
 *
 * <p>The server re-resolves everything from the player's equipped spellbook: it does not trust a
 * spell id or level from the client. Only the slot index and the final view direction are used.
 * Validation mirrors the design doc (section 6):
 * <ol>
 *     <li>equipped Curios spellbook with a spell container,</li>
 *     <li>slot holds a spell and a gesture template whose recorded spell id still matches.</li>
 * </ol>
 *
 * <p>A cast that is already running is handled like a vanilla quick cast (see
 * {@link CastSwitchPolicy}): drawing the same spell's glyph interrupts it, drawing another spell's
 * glyph cancels it and starts the new one. Casting then reuses
 * {@link io.redspace.ironsspellbooks.api.spells.AbstractSpell#attemptInitiateCast} exactly like a
 * normal spellbook cast, so mana/cooldown/unlearned errors stay vanilla.
 */
public record GestureCastPacket(int slotIndex, float yaw, float pitch) implements CustomPacketPayload {
    /** Matches {@code io.redspace.ironsspellbooks.compat.Curios.SPELLBOOK_SLOT}. */
    private static final String SPELLBOOK_EQUIPMENT_SLOT = "spellbook";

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
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (!Float.isFinite(packet.yaw) || !Float.isFinite(packet.pitch)) {
                return;
            }
            if (player.isSpectator() || !player.isAlive()) {
                return;
            }

            ItemStack book = Utils.getPlayerSpellbookStack(player);
            if (book == null || book.isEmpty() || !ISpellContainer.isSpellContainer(book)) {
                debug("Ignored gesture cast for {}: no equipped spellbook", player.getGameProfile().getName());
                return;
            }

            ISpellContainer container = ISpellContainer.get(book);
            if (container == null
                    || packet.slotIndex < 0
                    || packet.slotIndex >= container.getMaxSpellCount()) {
                debug("Ignored gesture cast for {}: invalid slot {}", player.getGameProfile().getName(), packet.slotIndex);
                return;
            }

            SpellData data = container.getSpellAtIndex(packet.slotIndex);
            if (data == SpellData.EMPTY || data.getSpell() == null) {
                debug("Ignored gesture cast for {}: slot {} is empty", player.getGameProfile().getName(), packet.slotIndex);
                return;
            }

            GestureTemplate template = ModDataComponents.getTemplate(book, packet.slotIndex).orElse(null);
            if (template == null || !template.spellId().equals(data.getSpell().getSpellId())) {
                // Missing template, or the slot's spell changed since the gesture was drawn.
                debug("Ignored gesture cast for {}: stale or missing gesture in slot {}",
                        player.getGameProfile().getName(), packet.slotIndex);
                return;
            }

            AbstractSpell spell = data.getSpell();
            MagicData magicData = MagicData.getPlayerMagicData(player);
            int level = spell.getLevelFor(data.getLevel(), player);

            CastSwitchPolicy.Action action = CastSwitchPolicy.decide(
                    magicData.isCasting(), magicData.getCastingSpellId(), spell.getSpellId());

            // Cancelling an ongoing cast is only acceptable if the new cast can actually start.
            // canBeCastedBy() is a pure query (mana / cooldown / learned), unlike
            // checkPreCastConditions(), which mutates cast data and spawns targeting entities.
            if (action == CastSwitchPolicy.Action.SWITCH) {
                CastResult precheck = spell.canBeCastedBy(level, CastSource.SPELLBOOK, magicData, player);
                if (!precheck.isSuccess()) {
                    if (precheck.message != null) {
                        player.connection.send(new ClientboundSetActionBarTextPacket(precheck.message));
                    }
                    debug("Gesture cast from {} left the ongoing cast alone: {} cannot start",
                            player.getGameProfile().getName(), spell.getSpellId());
                    return;
                }
                // Same cooldown rule as vanilla quick cast: a long cast is abandoned for free,
                // a channeled cast pays its cooldown (otherwise channels could be reset freely).
                CancelCastPacket.cancelCast(player, magicData.getCastType() != CastType.LONG);
            }

            // Align the server-side view with the client's final direction so the spell (and its
            // onCast) casts exactly where the player was looking when they released the key.
            float yaw = Mth.wrapDegrees(packet.yaw);
            float pitch = Mth.clamp(packet.pitch, -90.0f, 90.0f);
            player.setYRot(yaw);
            player.setXRot(pitch);
            player.setYHeadRot(yaw);

            // INTERRUPT: attemptInitiateCast() sees isCasting() and calls
            // Utils.serverSideCancelCast() (cooldown only for CONTINUOUS), then returns false,
            // so the same spell is interrupted without being cast a second time.
            // CAST / SWITCH: starts the spell through the normal spellbook path.
            boolean started = spell.attemptInitiateCast(
                    ItemStack.EMPTY,
                    level,
                    player.level(),
                    player,
                    CastSource.SPELLBOOK,
                    true,
                    SPELLBOOK_EQUIPMENT_SLOT);
            if (RunicGestures.LOGGER.isDebugEnabled()) {
                RunicGestures.LOGGER.debug("Gesture cast from {}: slot={} spell={} level={} action={} started={}",
                        player.getGameProfile().getName(), packet.slotIndex,
                        spell.getSpellId(), level, action, started);
            }
        });
    }

    private static void debug(String message, Object... arguments) {
        if (RunicGestures.LOGGER.isDebugEnabled()) {
            RunicGestures.LOGGER.debug(message, arguments);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}