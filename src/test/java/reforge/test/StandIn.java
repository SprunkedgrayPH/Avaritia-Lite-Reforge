package reforge.test;

import com.mojang.authlib.GameProfile;
import io.netty.util.concurrent.Future;
import io.netty.util.concurrent.GenericFutureListener;
import net.minecraft.network.IPacket;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.PacketDirection;
import net.minecraft.network.play.ServerPlayNetHandler;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.common.util.FakePlayer;

/** In this version Forge's own fake player always claims to be at 0, 0, 0, and the game crashes on players without a connection. */
class StandIn extends FakePlayer {
    StandIn(ServerWorld level, GameProfile profile) {
        super(level, profile);
        connection = new ServerPlayNetHandler(level.getServer(), new NetworkManager(PacketDirection.SERVERBOUND), this) {
            @Override
            public void send(IPacket<?> packet, GenericFutureListener<? extends Future<? super Void>> listener) {
            }
        };
    }

    @Override
    public Vec3d getCommandSenderWorldPosition() {
        return new Vec3d(getX(), getY(), getZ());
    }
}
