package reforge;

import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

/** Zero uses means the game treats the tool as unbreakable. */
public enum InfinityTier implements Tier {
    INSTANCE;

    @Override public int getUses() { return 0; }
    @Override public float getSpeed() { return 1.0E9F; }
    @Override public float getAttackDamageBonus() { return 20.0F; }
    @Override public int getLevel() { return 5; }
    @Override public int getEnchantmentValue() { return 30; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.EMPTY; }
}
