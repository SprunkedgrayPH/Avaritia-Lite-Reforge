package entropy;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public class StillnessItem extends HoeItem {
    public static final int FREEZE_TICKS = 200;
    private static final double RADIUS = 16.0;

    public StillnessItem(Properties properties) {
        super(TerminalTier.INSTANCE, 0, 0.0F, properties);
    }

    /** Tilling needs a sneak, so that aiming at dirt still freezes. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        return context.isSecondaryUseActive() ? super.useOn(context) : InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            return InteractionResultHolder.pass(stack);
        }
        if (level instanceof ServerLevel serverLevel) {
            for (Entity entity : level.getEntities(player, player.getBoundingBox().inflate(RADIUS), target -> canFreeze(target, player))) {
                Freezer.freeze(entity, FREEZE_TICKS);
                serverLevel.sendParticles(ParticleTypes.SNOWFLAKE, entity.getX(), entity.getY(0.5), entity.getZ(), 12, 0.4, 0.5, 0.4, 0.0);
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.0F, 0.5F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static boolean canFreeze(Entity entity, Player player) {
        if (entity.distanceToSqr(player) > RADIUS * RADIUS) {
            return false;
        }
        if (entity instanceof Projectile projectile) {
            return projectile.getOwner() != player;
        }
        boolean isPet = entity instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null;
        return entity instanceof Mob && !isPet;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.entropy.stillness.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
