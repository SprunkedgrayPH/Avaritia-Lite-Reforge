package entropy;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public class RedshiftArrow extends AbstractArrow {
    private static final double ACCELERATION = 1.15;
    private static final double MAX_SPEED = 8.0;
    private static final double BASE_DAMAGE = 20.0;
    private static final double DAMAGE_PER_BLOCK = 4.0;
    private static final int MAX_FLIGHT_TICKS = 200;

    private Vec3 origin = Vec3.ZERO;

    public RedshiftArrow(EntityType<? extends RedshiftArrow> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public RedshiftArrow(Level level, LivingEntity shooter) {
        super(Entropy.REDSHIFT_ARROW.get(), shooter, level);
        setNoGravity(true);
        pickup = Pickup.DISALLOWED;
        origin = position();
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 velocity = getDeltaMovement();
        if (velocity.length() * ACCELERATION <= MAX_SPEED) {
            setDeltaMovement(velocity.scale(ACCELERATION));
        }
        if (!level().isClientSide && tickCount > MAX_FLIGHT_TICKS) {
            discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        double damage = BASE_DAMAGE + DAMAGE_PER_BLOCK * result.getEntity().position().distanceTo(origin);
        // Arrows multiply base damage by speed; divide it out so only distance counts.
        setBaseDamage(damage / getDeltaMovement().length());
        super.onHitEntity(result);
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        discard();
    }

    @Override
    protected ItemStack getPickupItem() {
        return ItemStack.EMPTY;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putDouble("OriginX", origin.x);
        tag.putDouble("OriginY", origin.y);
        tag.putDouble("OriginZ", origin.z);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        origin = new Vec3(tag.getDouble("OriginX"), tag.getDouble("OriginY"), tag.getDouble("OriginZ"));
    }
}
