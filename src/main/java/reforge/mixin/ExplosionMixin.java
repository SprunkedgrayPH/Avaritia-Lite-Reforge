package reforge.mixin;

import java.util.List;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import reforge.GapingVoid;

@Mixin(Explosion.class)
abstract class ExplosionMixin {
    @Shadow
    @Final
    private Entity source;

    /** By now the explosion has chosen its blocks, and is about to hurt everything near it. */
    @ModifyExpressionValue(method = "explode", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private List<Entity> spareWhatTheVoidMayNotTouch(List<Entity> victims) {
        if (source instanceof GapingVoid) {
            GapingVoid gapingVoid = (GapingVoid) source;
            gapingVoid.spare(((Explosion) (Object) this).getToBlow(), victims);
        }
        return victims;
    }
}
