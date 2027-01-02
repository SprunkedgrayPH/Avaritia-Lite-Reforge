package reforge.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerLevel;
import net.minecraft.core.Registry;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import reforge.Reforge;

/** This version of the game only shows the entities it knows itself. */
@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
    @Shadow
    private MultiPlayerLevel level;

    @Inject(method = "handleAddEntity", cancellable = true, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/util/thread/BlockableEventLoop;)V"))
    private void addOurs(ClientboundAddEntityPacket packet, CallbackInfo info) {
        if (!Registry.ENTITY_TYPE.getKey(packet.getType()).getNamespace().equals(Reforge.MOD_ID)) {
            return;
        }
        info.cancel();
        Entity entity = packet.getType().create(level);
        entity.setPacketCoordinates(packet.getX(), packet.getY(), packet.getZ());
        entity.absMoveTo(packet.getX(), packet.getY(), packet.getZ(), packet.getyRot() * 360 / 256.0F, packet.getxRot() * 360 / 256.0F);
        entity.setDeltaMovement(packet.getXa(), packet.getYa(), packet.getZa());
        entity.setId(packet.getId());
        entity.setUUID(packet.getUUID());
        level.putNonPlayerEntity(packet.getId(), entity);
    }
}
