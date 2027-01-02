package reforge;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ToolMaterial;

/** What the infinity tools are made of. Their one use never runs out, because they are marked unbreakable. */
final class InfinityTier {
    static final float SPEED = 1.0E9F;
    static final ToolMaterial MATERIAL = new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 1, SPEED, 20.0F, 30,
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(Reforge.MOD_ID, "repairs_infinity")));

    private InfinityTier() {
    }
}
