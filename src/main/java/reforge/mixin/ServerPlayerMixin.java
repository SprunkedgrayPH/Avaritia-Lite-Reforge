package reforge.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import reforge.PetBlackHole;

@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
    /** The player has just arrived. */
    @Inject(method = "triggerDimensionChangeTriggers", at = @At("TAIL"))
    private void bringPet(ServerLevel oldLevel, CallbackInfo info) {
        PetBlackHole.onChangedDimension((ServerPlayer) (Object) this, oldLevel);
    }
}
