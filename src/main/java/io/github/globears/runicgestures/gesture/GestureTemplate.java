package io.github.globears.runicgestures.gesture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;

/**
 * One gesture template bound to a spellbook slot.
 *
 * <p>{@code spellId} records which spell occupied the slot when the gesture was drawn.
 * If the slot's spell changes later, the template is considered stale and is ignored.
 *
 * <p>{@code points} are the resampled stroke in drawing-canvas coordinates (x right, y up),
 * not yet rotation/scale normalized. Normalization happens at recognition time so the stored
 * template stays inspectable and the normalization parameters can change without re-saving.
 */
public record GestureTemplate(int slotIndex, String spellId, float indicativeAngle, List<Point2> points) {
    public static final Codec<GestureTemplate> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("slot").forGetter(GestureTemplate::slotIndex),
            Codec.STRING.fieldOf("spell").forGetter(GestureTemplate::spellId),
            Codec.FLOAT.fieldOf("angle").forGetter(GestureTemplate::indicativeAngle),
            Point2.CODEC.listOf().fieldOf("points").forGetter(GestureTemplate::points)
    ).apply(instance, GestureTemplate::new));

    public static final StreamCodec<FriendlyByteBuf, GestureTemplate> STREAM_CODEC = StreamCodec.of(
            (buf, template) -> {
                buf.writeInt(template.slotIndex);
                buf.writeUtf(template.spellId);
                buf.writeFloat(template.indicativeAngle);
                buf.writeInt(template.points.size());
                for (Point2 point : template.points) {
                    Point2.STREAM_CODEC.encode(buf, point);
                }
            },
            buf -> {
                int slot = buf.readInt();
                String spell = buf.readUtf();
                float angle = buf.readFloat();
                int size = buf.readInt();
                List<Point2> points = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    points.add(Point2.STREAM_CODEC.decode(buf));
                }
                return new GestureTemplate(slot, spell, angle, points);
            }
    );

    public GestureTemplate {
        points = List.copyOf(points);
    }

    /**
     * Builds a template from a raw stroke: resamples it to {@link GestureProcessing#RESAMPLE_POINTS}
     * points and records the resulting indicative angle.
     */
    public static GestureTemplate create(int slotIndex, String spellId, List<Point2> rawPoints) {
        List<Point2> sampled = GestureProcessing.resample(rawPoints, GestureProcessing.RESAMPLE_POINTS);
        return new GestureTemplate(slotIndex, spellId, GestureProcessing.indicativeAngle(sampled), sampled);
    }
}