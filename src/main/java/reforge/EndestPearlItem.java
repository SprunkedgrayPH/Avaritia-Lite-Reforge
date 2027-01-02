package reforge;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Thrown like an ender pearl, but opens a black hole where it lands. */
public class EndestPearlItem extends Item {
    public EndestPearlItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_PEARL_THROW, SoundSource.PLAYERS, 0.5F, 0.4F);
        if (level instanceof ServerLevel serverLevel) {
            Projectile.spawnProjectileFromRotation(EndestPearl::new, serverLevel, stack, player, 0.0F, 1.5F, 1.0F);
        }
        stack.consume(1, player);
        return InteractionResult.SUCCESS;
    }
}
