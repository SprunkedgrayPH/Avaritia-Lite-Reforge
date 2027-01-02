package reforge;

import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.AbstractArrowEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.util.math.RayTraceResult;

/** Where one of these lands, a barrage of 35 more falls from the sky. */
public class HeavenArrow extends AbstractArrowEntity {
    public static final int BARRAGE_SIZE = 35;
    private static final double BASE_DAMAGE = 60.0;
    private static final double BARRAGE_HEIGHT = 25.0;

    private boolean partOfBarrage;
    private boolean landed;
    private int ticksInGround;

    public HeavenArrow(EntityType<? extends HeavenArrow> type, World level) {
        super(type, level);
        setBaseDamage(BASE_DAMAGE);
        setCritArrow(true);
        pickup = PickupStatus.DISALLOWED;
    }

    public HeavenArrow(World level, LivingEntity shooter) {
        this(Reforge.HEAVEN_ARROW.get(), level);
        setPos(shooter.getX(), shooter.getEyeY() - 0.1, shooter.getZ());
        setOwner(shooter);
    }

    public boolean isPartOfBarrage() {
        return partOfBarrage;
    }

    @Override
    protected void onHit(RayTraceResult result) {
        super.onHit(result);
        if (result.getType() == RayTraceResult.Type.BLOCK && !level.isClientSide && !partOfBarrage && !landed) {
            landed = true;
            for (int count = 0; count < BARRAGE_SIZE; count++) {
                dropArrow();
            }
        }
    }

    private void dropArrow() {
        HeavenArrow arrow = new HeavenArrow(Reforge.HEAVEN_ARROW.get(), level);
        arrow.partOfBarrage = true;
        arrow.setOwner(getOwner());
        float angle = random.nextFloat() * (float) (Math.PI * 2.0);
        double distance = random.nextGaussian() * 0.75;
        arrow.setPos(getX() + MathHelper.sin(angle) * distance, getY() + BARRAGE_HEIGHT, getZ() + MathHelper.cos(angle) * distance);
        float driftAngle = random.nextFloat() * (float) (Math.PI * 2.0);
        double drift = random.nextDouble() * 0.35;
        arrow.setDeltaMovement(MathHelper.sin(driftAngle) * drift, -(random.nextDouble() * 1.85 + 0.15), MathHelper.cos(driftAngle) * drift);
        level.addFreshEntity(arrow);
    }

    @Override
    protected void tickDespawn() {
        ticksInGround++;
        if (ticksInGround >= (partOfBarrage ? 20 : 100)) {
            remove();
        }
    }

    @Override
    protected ItemStack getPickupItem() {
        return ItemStack.EMPTY;
    }

    @Override
    public void addAdditionalSaveData(CompoundNBT tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("PartOfBarrage", partOfBarrage);
        tag.putBoolean("Landed", landed);
    }

    @Override
    public void readAdditionalSaveData(CompoundNBT tag) {
        super.readAdditionalSaveData(tag);
        partOfBarrage = tag.getBoolean("PartOfBarrage");
        landed = tag.getBoolean("Landed");
    }
}
