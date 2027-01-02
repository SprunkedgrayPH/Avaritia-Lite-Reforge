package reforge;

import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

/** Has no uses to count, because the tools are marked unbreakable. */
public enum InfinityTier implements Tier {
    INSTANCE;

    @Override public int getUses() { return 0; }
    @Override public float getSpeed() { return 1.0E9F; }
    @Override public float getAttackDamageBonus() { return 20.0F; }
    @Override public TagKey<Block> getIncorrectBlocksForDrops() { return BlockTags.INCORRECT_FOR_NETHERITE_TOOL; }
    @Override public int getEnchantmentValue() { return 30; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
}
