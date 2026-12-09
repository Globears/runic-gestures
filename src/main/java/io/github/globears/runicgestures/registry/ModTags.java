package io.github.globears.runicgestures.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class ModTags {
    /**
     * Iron's spellbooks are tagged {@code curios:spellbook}, which is also the Curios slot id
     * used by {@code Utils.getPlayerSpellbookStack}.
     */
    public static final TagKey<Item> SPELLBOOKS =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("curios", "spellbook"));

    private ModTags() {
    }
}