package reforge.test;

import com.mojang.authlib.GameProfile;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.common.util.FakePlayer;

/** In this version Forge's own fake player always claims to be at 0, 0, 0. */
class StandIn extends FakePlayer {
    StandIn(ServerWorld level, GameProfile profile) {
        super(level, profile);
    }

    @Override
    public Vector3d position() {
        return new Vector3d(getX(), getY(), getZ());
    }

    @Override
    public BlockPos blockPosition() {
        return new BlockPos(getX(), getY(), getZ());
    }
}
