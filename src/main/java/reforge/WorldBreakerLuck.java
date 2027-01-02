package reforge;

import net.minecraft.world.level.material.Material;
import java.util.List;

import com.google.gson.JsonObject;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.GlobalLootModifierSerializer;
import net.minecraftforge.common.loot.LootModifier;

/** The World Breaker gets four times as much from ores, on top of its Fortune. Blocks that drop as blocks are not multiplied. */
public class WorldBreakerLuck extends LootModifier {
    private static final int MULTIPLIER = 4;

    public WorldBreakerLuck(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected List<ItemStack> doApply(List<ItemStack> loot, LootContext context) {
        BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
        if (state != null && (state.getMaterial() == Material.STONE || state.getMaterial() == Material.METAL)) {
            for (ItemStack drop : loot) {
                // Redstone dust counts as a block item too, because it can be placed.
                boolean isBlock = drop.getItem() instanceof BlockItem && !(drop.getItem() instanceof ItemNameBlockItem);
                if (!isBlock && drop.getItem() != state.getBlock().asItem()) {
                    drop.setCount(Math.max(drop.getCount(), Math.min(drop.getCount() * MULTIPLIER, drop.getMaxStackSize())));
                }
            }
        }
        return loot;
    }

    public static class Serializer extends GlobalLootModifierSerializer<WorldBreakerLuck> {
        @Override
        public WorldBreakerLuck read(ResourceLocation id, JsonObject json, LootItemCondition[] conditions) {
            return new WorldBreakerLuck(conditions);
        }

        @Override
        public JsonObject write(WorldBreakerLuck modifier) {
            return makeConditions(modifier.conditions);
        }
    }
}
