package io.github.globears.runicgestures.gesture;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GestureDataTest {
    private static GestureData sampleData() {
        GestureTemplate line = GestureTemplate.create(0, "fireball",
                GestureTestShapes.line(-1.0f, 0.0f, 1.0f, 0.0f, 40));
        GestureTemplate circle = GestureTemplate.create(4, "frost_bolt",
                GestureTestShapes.circle(1.0f, 80));
        return new GestureData(List.of(line, circle));
    }

    @Test
    void persistentCodecRoundTrip() {
        GestureData data = sampleData();

        var encoded = GestureData.CODEC.encodeStart(JsonOps.INSTANCE, data).getOrThrow();
        GestureData decoded = GestureData.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();

        assertEquals(data, decoded);
    }

    @Test
    void missingVersionDefaultsToCurrent() {
        GestureData data = sampleData();
        JsonObject encoded = GestureData.CODEC.encodeStart(JsonOps.INSTANCE, data)
                .getOrThrow()
                .getAsJsonObject();
        encoded.remove("version");

        GestureData decoded = GestureData.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow();

        assertEquals(GestureData.CURRENT_VERSION, decoded.version());
        assertEquals(data.templates(), decoded.templates());
    }

    @Test
    void streamCodecRoundTrip() {
        GestureData data = sampleData();

        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            GestureData.STREAM_CODEC.encode(buffer, data);
            GestureData decoded = GestureData.STREAM_CODEC.decode(buffer);

            assertEquals(data, decoded);
        } finally {
            buffer.release();
        }
    }

    @Test
    void withReplacesTemplateForSlotAndWithoutRemovesIt() {
        GestureData data = sampleData();
        GestureTemplate replacement = GestureTemplate.create(0, "fireball",
                GestureTestShapes.zigzag());

        GestureData replaced = data.with(replacement);
        assertEquals(2, replaced.templates().size());
        assertEquals(replacement, replaced.get(0).orElseThrow());
        assertEquals("fireball", replaced.get(0).orElseThrow().spellId());

        GestureData removed = replaced.without(0);
        assertTrue(removed.get(0).isEmpty());
        assertEquals(1, removed.templates().size());
        assertFalse(removed.isEmpty());

        assertTrue(removed.without(4).isEmpty());
    }

    @Test
    void emptyConstantHasNoTemplates() {
        assertTrue(GestureData.EMPTY.isEmpty());
        assertEquals(GestureData.CURRENT_VERSION, GestureData.EMPTY.version());
    }
}