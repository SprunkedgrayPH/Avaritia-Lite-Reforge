package reforge;

import net.minecraft.core.Holder;
import java.util.Optional;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/** The World Breaker gets four times as much from ores, on top of its Fortune. Blocks that drop as blocks are not multiplied. */
public class WorldBreakerLuck extends LootModifier {
    public static final MapCodec<WorldBreakerLuck> CODEC = RecordCodecBuilder.mapCodec(instance -> codecStart(instance).apply(instance, WorldBreakerLuck::new));
    private static final int MULTIPLIER = 4;

    public WorldBreakerLuck(Optional<Holder<LootItemCondition>> condition, int priority) {
        super(condition, priority);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        BlockState state = context.getOptional(LootContextParams.BLOCK_STATE);
        if (state != null && state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            for (ItemStack drop : loot) {
                // Redstone dust counts as a block item too, because it can be placed, but it has a name of its own.
                boolean isBlock = drop.getItem() instanceof BlockItem item && item.getDescriptionId().equals(item.getBlock().getDescriptionId());
                if (!isBlock && !drop.is(state.getBlock().asItem())) {
                    drop.setCount(Math.max(drop.getCount(), Math.min(drop.getCount() * MULTIPLIER, drop.getMaxStackSize())));
                }
            }
        }
        return loot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
