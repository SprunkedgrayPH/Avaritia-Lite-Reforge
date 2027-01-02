package reforge.mixin;

import java.util.List;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import reforge.GapingVoid;

@Mixin(ServerExplosion.class)
abstract class ExplosionMixin {
    @ModifyExpressionValue(method = "explode", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/ServerExplosion;calculateExplodedPositions()Ljava/util/List;"))
    private List<BlockPos> spareBlocksTheVoidMayNotTouch(List<BlockPos> blocks) {
        if (((ServerExplosion) (Object) this).getDirectSourceEntity() instanceof GapingVoid gapingVoid) {
            gapingVoid.spareBlocks(blocks);
        }
        return blocks;
    }

    @ModifyExpressionValue(method = "hurtEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private List<Entity> spareVictimsTheVoidMayNotTouch(List<Entity> victims) {
        if (((ServerExplosion) (Object) this).getDirectSourceEntity() instanceof GapingVoid gapingVoid) {
            gapingVoid.spareVictims(victims);
        }
        return victims;
    }
}
