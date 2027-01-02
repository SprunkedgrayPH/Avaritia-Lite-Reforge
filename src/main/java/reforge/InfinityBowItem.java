package reforge;

import net.minecraft.client.renderer.Quaternion;
import net.minecraft.client.renderer.Vector3f;

import net.minecraft.util.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ActionResultType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.UseAction;
import net.minecraft.world.World;
import net.minecraft.util.math.Vec3d;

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
    public ActionResult<ItemStack> use(World level, PlayerEntity player, Hand hand) {
        player.startUsingItem(hand);
        return new ActionResult<>(ActionResultType.SUCCESS, player.getItemInHand(hand));
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return DRAW_TICKS;
    }

    @Override
    public UseAction getUseAnimation(ItemStack stack) {
        return UseAction.BOW;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, World level, LivingEntity shooter) {
        if (!level.isClientSide) {
            for (int index = 0; index < ARROWS_PER_SHOT; index++) {
                fire(level, shooter, (index - ARROWS_PER_SHOT / 2) * DEGREES_BETWEEN_ARROWS);
            }
            level.playSound(null, shooter.x, shooter.y, shooter.z, SoundEvents.ARROW_SHOOT, SoundCategory.PLAYERS, 1.0F, 1.2F);
        }
        return stack;
    }

    /** Turns around the shooter's own up direction, so the fan keeps its width when aiming steeply. */
    private static void fire(World level, LivingEntity shooter, float degrees) {
        HeavenArrow arrow = new HeavenArrow(level, shooter);
        Vector3f direction = new Vector3f(shooter.getViewVector(1.0F));
        direction.transform(new Quaternion(new Vector3f(shooter.getUpVector(1.0F)), degrees, true));
        arrow.shoot(direction.x(), direction.y(), direction.z(), LAUNCH_SPEED, 1.0F);
        Vec3d motion = shooter.getDeltaMovement();
        arrow.setDeltaMovement(arrow.getDeltaMovement().add(motion.x, shooter.onGround ? 0.0 : motion.y, motion.z));
        level.addFreshEntity(arrow);
    }
}
