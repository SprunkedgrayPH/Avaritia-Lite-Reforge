package reforge.test;

import com.mojang.authlib.GameProfile;

import io.netty.util.concurrent.Future;
import io.netty.util.concurrent.GenericFutureListener;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;

/** A player on the server with nobody behind it. Later versions of Fabric have this themselves. */
class FakePlayer extends ServerPlayer {
    FakePlayer(ServerLevel level, GameProfile profile) {
        super(level.getServer(), level, profile, new ServerPlayerGameMode(level));
        connection = new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), this) {
            @Override
            public void send(Packet<?> packet) {
            }

            @Override
            public void send(Packet<?> packet, GenericFutureListener<? extends Future<? super Void>> listener) {
            }
        };
    }

    @Override
    public Vec3 getCommandSenderWorldPosition() {
        return new Vec3(x, y, z);
    }

    @Override
    public void tick() {
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return true;
    }
}
