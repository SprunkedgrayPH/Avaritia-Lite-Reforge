package reforge.mixin;

import java.util.List;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import reforge.WorldBreakerLuck;

@Mixin(BlockBehaviour.BlockStateBase.class)
abstract class BlockStateMixin {
    @ModifyReturnValue(method = "getDrops", at = @At("RETURN"))
    private List<ItemStack> multiplyDrops(List<ItemStack> drops, LootContext.Builder params) {
        ItemStack tool = params.getOptionalParameter(LootContextParams.TOOL);
        if (tool != null) {
            WorldBreakerLuck.apply((BlockState) (Object) this, tool, drops);
        }
        return drops;
    }
}
