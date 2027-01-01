package reforge;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

public class EndestPearl extends ThrowableItemProjectile {
    public EndestPearl(EntityType<? extends EndestPearl> type, Level level) {
        super(type, level);
    }

    public EndestPearl(Level level, LivingEntity thrower, ItemStack stack) {
        super(Reforge.ENDEST_PEARL_ENTITY.get(), thrower, level, stack);
    }

    @Override
    protected Item getDefaultItem() {
        return Reforge.ENDEST_PEARL.get();
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide()) {
            GapingVoid.open(level(), result.getLocation(), getOwner());
            discard();
        }
    }
}
