package io.github.globears.runicgestures.gesture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

public record Point2(float x, float y) {
    public static final Codec<Point2> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.fieldOf("x").forGetter(Point2::x),
            Codec.FLOAT.fieldOf("y").forGetter(Point2::y)
    ).apply(instance, Point2::new));

    public static final StreamCodec<FriendlyByteBuf, Point2> STREAM_CODEC = StreamCodec.of(
            (buf, point) -> {
                buf.writeFloat(point.x);
                buf.writeFloat(point.y);
            },
            buf -> new Point2(buf.readFloat(), buf.readFloat())
    );
}