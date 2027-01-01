package reforge;

import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/** Where one of these lands, a barrage of 35 more falls from the sky. */
public class HeavenArrow extends AbstractArrow {
    public static final int BARRAGE_SIZE = 35;
    private static final double BASE_DAMAGE = 60.0;
    private static final double BARRAGE_HEIGHT = 25.0;

    private boolean partOfBarrage;
    private boolean landed;
    private int ticksInGround;

    public HeavenArrow(EntityType<? extends HeavenArrow> type, Level level) {
        super(type, level);
        setBaseDamage(BASE_DAMAGE);
        setCritArrow(true);
        pickup = Pickup.DISALLOWED;
    }

    public HeavenArrow(Level level, LivingEntity shooter) {
        this(Reforge.HEAVEN_ARROW.get(), level);
        setPos(shooter.getX(), shooter.getEyeY() - 0.1, shooter.getZ());
        setOwner(shooter);
    }

    public boolean isPartOfBarrage() {
        return partOfBarrage;
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!level().isClientSide() && !partOfBarrage && !landed) {
            landed = true;
            for (int count = 0; count < BARRAGE_SIZE; count++) {
                dropArrow();
            }
        }
    }

    private void dropArrow() {
        HeavenArrow arrow = new HeavenArrow(Reforge.HEAVEN_ARROW.get(), level());
        arrow.partOfBarrage = true;
        arrow.setOwner(getOwner());
        float angle = random.nextFloat() * Mth.TWO_PI;
        double distance = random.nextGaussian() * 0.75;
        arrow.setPos(getX() + Mth.sin(angle) * distance, getY() + BARRAGE_HEIGHT, getZ() + Mth.cos(angle) * distance);
        float driftAngle = random.nextFloat() * Mth.TWO_PI;
        double drift = random.nextDouble() * 0.35;
        arrow.setDeltaMovement(Mth.sin(driftAngle) * drift, -(random.nextDouble() * 1.85 + 0.15), Mth.cos(driftAngle) * drift);
        level().addFreshEntity(arrow);
    }

    @Override
    protected void tickDespawn() {
        ticksInGround++;
        if (ticksInGround >= (partOfBarrage ? 20 : 100)) {
            discard();
        }
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        // Nobody can pick it up, but the game can't save an arrow without one.
        return new ItemStack(Items.ARROW);
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("PartOfBarrage", partOfBarrage);
        output.putBoolean("Landed", landed);
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        partOfBarrage = input.getBooleanOr("PartOfBarrage", false);
        landed = input.getBooleanOr("Landed", false);
    }
}
