package reforge.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import reforge.InfinityArmorItem;
import reforge.SkullfireSwordItem;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Inject(method = "jumpFromGround", at = @At("TAIL"))
    private void jumpHigher(CallbackInfo info) {
        InfinityArmorItem.onJump((LivingEntity) (Object) this);
    }

    @Inject(method = "dropAllDeathLoot", at = @At("TAIL"))
    private void dropSkull(ServerLevel level, DamageSource source, CallbackInfo info) {
        SkullfireSwordItem.onDrops(level, (LivingEntity) (Object) this, source);
    }
}
