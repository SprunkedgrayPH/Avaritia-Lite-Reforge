package reforge.test;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;

/** In this version Forge's own fake player always claims to be at 0, 0, 0. */
class StandIn extends FakePlayer {
    StandIn(ServerLevel level, GameProfile profile) {
        super(level, profile);
    }

    @Override
    public Vec3 position() {
        return new Vec3(getX(), getY(), getZ());
    }

    @Override
    public BlockPos blockPosition() {
        return new BlockPos(getX(), getY(), getZ());
    }
}
