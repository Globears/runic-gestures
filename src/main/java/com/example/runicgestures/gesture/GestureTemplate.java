package com.example.runicgestures.gesture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;

/**
 * One gesture template bound to a spellbook slot.
 * <p>
 * {@code spellId} records which spell occupied the slot when the gesture was drawn.
 * If the slot's spell changes later, the template is considered stale and is ignored.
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
                return new GestureTemplate(slot, spell, angle, List.copyOf(points));
            }
    );
}