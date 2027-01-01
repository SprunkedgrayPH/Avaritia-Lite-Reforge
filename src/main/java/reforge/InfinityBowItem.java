package reforge;

import com.mojang.math.Quaternion;
import com.mojang.math.Vector3f;
import java.util.function.Consumer;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import reforge.client.CosmicRenderer;

/** Fires a fan of arrows by itself as soon as it is fully drawn, and needs no ammunition. */
public class InfinityBowItem extends Item {
    public static final int DRAW_TICKS = 13;
    /** Odd, so that one arrow goes straight ahead. */
    public static final int ARROWS_PER_SHOT = 5;
    private static final float DEGREES_BETWEEN_ARROWS = 5.0F;
    private static final float LAUNCH_SPEED = 3.0F;

    public InfinityBowItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return DRAW_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity shooter) {
        if (!level.isClientSide) {
            for (int index = 0; index < ARROWS_PER_SHOT; index++) {
                fire(level, shooter, (index - ARROWS_PER_SHOT / 2) * DEGREES_BETWEEN_ARROWS);
            }
            level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F, 1.2F);
        }
        return stack;
    }

    /** Turns around the shooter's own up direction, so the fan keeps its width when aiming steeply. */
    private static void fire(Level level, LivingEntity shooter, float degrees) {
        HeavenArrow arrow = new HeavenArrow(level, shooter);
        Vector3f direction = new Vector3f(shooter.getViewVector(1.0F));
        direction.transform(new Quaternion(new Vector3f(shooter.getUpVector(1.0F)), degrees, true));
        arrow.shoot(direction.x(), direction.y(), direction.z(), LAUNCH_SPEED, 1.0F);
        Vec3 motion = shooter.getDeltaMovement();
        arrow.setDeltaMovement(arrow.getDeltaMovement().add(motion.x, shooter.isOnGround() ? 0.0 : motion.y, motion.z));
        level.addFreshEntity(arrow);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(CosmicRenderer.EXTENSIONS);
    }
}
