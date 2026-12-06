package com.example.runicgestures.gesture;

import com.mojang.serialization.Codec;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * All gesture templates stored on a single spellbook item.
 */
public record GestureData(List<GestureTemplate> templates) {
    public static final GestureData EMPTY = new GestureData(List.of());

    public static final Codec<GestureData> CODEC = GestureTemplate.CODEC.listOf()
            .xmap(GestureData::new, GestureData::templates);

    public static final StreamCodec<FriendlyByteBuf, GestureData> STREAM_CODEC = StreamCodec.of(
            (buf, data) -> {
                buf.writeInt(data.templates.size());
                for (GestureTemplate template : data.templates) {
                    GestureTemplate.STREAM_CODEC.encode(buf, template);
                }
            },
            buf -> {
                int size = buf.readInt();
                List<GestureTemplate> templates = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    templates.add(GestureTemplate.STREAM_CODEC.decode(buf));
                }
                return new GestureData(List.copyOf(templates));
            }
    );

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
        return new GestureData(List.copyOf(next));
    }

    public GestureData without(int slotIndex) {
        List<GestureTemplate> next = new ArrayList<>(templates.size());
        for (GestureTemplate existing : templates) {
            if (existing.slotIndex() != slotIndex) {
                next.add(existing);
            }
        }
        return new GestureData(List.copyOf(next));
    }
}