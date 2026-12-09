package io.github.globears.runicgestures.registry;

import io.github.globears.runicgestures.RunicGestures;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

@EventBusSubscriber(modid = RunicGestures.MODID, value = Dist.CLIENT)
public final class ModKeybinds {
    public static final String CATEGORY = "key.categories.runic_gestures";

    public static final KeyMapping GESTURE_CAST = new KeyMapping(
            "key.runic_gestures.gesture_cast",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_G,
            CATEGORY);

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(GESTURE_CAST);
    }

    private ModKeybinds() {
    }
}