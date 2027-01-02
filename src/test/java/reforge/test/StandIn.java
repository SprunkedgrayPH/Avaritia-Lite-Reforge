package reforge.test;

import com.mojang.authlib.GameProfile;
import io.netty.util.concurrent.Future;
import io.netty.util.concurrent.GenericFutureListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;

/** In this version Forge's own fake player always claims to be at 0, 0, 0, and the game crashes on players without a connection. */
class StandIn extends FakePlayer {
    StandIn(ServerLevel level, GameProfile profile) {
        super(level, profile);
        connection = new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), this) {
            @Override
            public void send(Packet<?> packet, GenericFutureListener<? extends Future<? super Void>> listener) {
            }
        };
    }

    @Override
    public Vec3 getCommandSenderWorldPosition() {
        return new Vec3(getX(), getY(), getZ());
    }
}
