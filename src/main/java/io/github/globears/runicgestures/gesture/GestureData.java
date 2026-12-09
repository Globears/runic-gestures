package io.github.globears.runicgestures.gesture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * All gesture templates stored on a single spellbook item.
 *
 * <p>The {@code version} field is persisted so the on-item format can be migrated later.
 * A missing version when reading defaults to {@link #CURRENT_VERSION}.
 */
public record GestureData(int version, List<GestureTemplate> templates) {
    public static final int CURRENT_VERSION = 1;

    public static final GestureData EMPTY = new GestureData(CURRENT_VERSION, List.of());

    public static final Codec<GestureData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("version", CURRENT_VERSION).forGetter(GestureData::version),
            GestureTemplate.CODEC.listOf().fieldOf("templates").forGetter(GestureData::templates)
    ).apply(instance, GestureData::new));

    public static final StreamCodec<FriendlyByteBuf, GestureData> STREAM_CODEC = StreamCodec.of(
            (buf, data) -> {
                buf.writeInt(data.version);
                buf.writeInt(data.templates.size());
                for (GestureTemplate template : data.templates) {
                    GestureTemplate.STREAM_CODEC.encode(buf, template);
                }
            },
            buf -> {
                int version = buf.readInt();
                int size = buf.readInt();
                List<GestureTemplate> templates = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    templates.add(GestureTemplate.STREAM_CODEC.decode(buf));
                }
                return new GestureData(version, templates);
            }
    );

    public GestureData {
        templates = List.copyOf(templates);
    }

    public GestureData(List<GestureTemplate> templates) {
        this(CURRENT_VERSION, templates);
    }

    public Optional<GestureTemplate> get(int slotIndex) {
        return templates.stream().filter(template -> template.slotIndex() == slotIndex).findFirst();
    }

    public GestureData with(GestureTemplate template) {
        List<GestureTemplate> next = new ArrayList<>(templates.size() + 1);
        for (GestureTemplate existing : templates) {
            if (existing.slotIndex() != template.slotIndex()) {
                next.add(existing);
            }
        }
        next.add(template);
        return new GestureData(version, next);
    }

    public GestureData without(int slotIndex) {
        List<GestureTemplate> next = new ArrayList<>(templates.size());
        for (GestureTemplate existing : templates) {
            if (existing.slotIndex() != slotIndex) {
                next.add(existing);
            }
        }
        return new GestureData(version, next);
    }

    public boolean isEmpty() {
        return templates.isEmpty();
    }
}