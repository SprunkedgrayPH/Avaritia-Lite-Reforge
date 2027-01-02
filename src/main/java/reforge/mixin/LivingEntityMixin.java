package reforge.mixin;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import reforge.InfinityArmorItem;
import reforge.InfinitySwordItem;
import reforge.SkullfireSwordItem;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Inject(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isSleeping()Z", ordinal = 0), cancellable = true)
    private void blockDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> info) {
        LivingEntity victim = (LivingEntity) (Object) this;
        if (!InfinitySwordItem.allowDamage(victim) || !InfinityArmorItem.allowDamage(victim, source)) {
            info.setReturnValue(false);
        }
    }

    @Inject(method = "jumpFromGround", at = @At("TAIL"))
    private void jumpHigher(CallbackInfo info) {
        InfinityArmorItem.onJump((LivingEntity) (Object) this);
    }

    @Inject(method = "dropAllDeathLoot", at = @At("TAIL"))
    private void dropSkull(DamageSource source, CallbackInfo info) {
        SkullfireSwordItem.onDrops((LivingEntity) (Object) this, source);
    }
}
