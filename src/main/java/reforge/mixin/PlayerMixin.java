package reforge.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import reforge.AreaMode;
import reforge.InfinityArmorItem;

@Mixin(Player.class)
abstract class PlayerMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void tickInfinityArmor(CallbackInfo info) {
        InfinityArmorItem.onPlayerTick((Player) (Object) this);
    }

    @ModifyReturnValue(method = "getDestroySpeed", at = @At("RETURN"))
    private float digWhileFlying(float speed) {
        return AreaMode.digSpeed((Player) (Object) this, speed);
    }
}
