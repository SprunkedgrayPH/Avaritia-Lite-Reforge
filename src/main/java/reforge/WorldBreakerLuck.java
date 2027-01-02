package reforge;

import net.minecraft.block.material.Material;
import java.util.List;

import com.google.gson.JsonObject;

import net.minecraft.util.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.item.BlockItem;
import net.minecraft.item.BlockNamedItem;
import net.minecraft.item.ItemStack;
import net.minecraft.block.BlockState;
import net.minecraft.loot.LootContext;
import net.minecraft.loot.LootParameters;
import net.minecraft.loot.conditions.ILootCondition;
import net.minecraftforge.common.loot.GlobalLootModifierSerializer;
import net.minecraftforge.common.loot.LootModifier;

/** The World Breaker gets four times as much from ores, on top of its Fortune. Blocks that drop as blocks are not multiplied. */
public class WorldBreakerLuck extends LootModifier {
    private static final int MULTIPLIER = 4;

    public WorldBreakerLuck(ILootCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected List<ItemStack> doApply(List<ItemStack> loot, LootContext context) {
        BlockState state = context.getParamOrNull(LootParameters.BLOCK_STATE);
        if (state != null && (state.getMaterial() == Material.STONE || state.getMaterial() == Material.METAL)) {
            for (ItemStack drop : loot) {
                // Redstone dust counts as a block item too, because it can be placed.
                boolean isBlock = drop.getItem() instanceof BlockItem && !(drop.getItem() instanceof BlockNamedItem);
                if (!isBlock && drop.getItem() != state.getBlock().asItem()) {
                    drop.setCount(Math.max(drop.getCount(), Math.min(drop.getCount() * MULTIPLIER, drop.getMaxStackSize())));
                }
            }
        }
        return loot;
    }

    public static class Serializer extends GlobalLootModifierSerializer<WorldBreakerLuck> {
        @Override
        public WorldBreakerLuck read(ResourceLocation id, JsonObject json, ILootCondition[] conditions) {
            return new WorldBreakerLuck(conditions);
        }

        @Override
        public JsonObject write(WorldBreakerLuck modifier) {
            return makeConditions(modifier.conditions);
        }
    }
}
