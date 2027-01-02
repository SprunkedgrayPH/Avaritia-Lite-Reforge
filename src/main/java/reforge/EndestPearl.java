package reforge;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ProjectileItemEntity;
import net.minecraft.item.Item;
import net.minecraft.world.World;
import net.minecraft.util.math.RayTraceResult;

public class EndestPearl extends ProjectileItemEntity {
    public EndestPearl(EntityType<? extends EndestPearl> type, World level) {
        super(type, level);
    }

    public EndestPearl(World level, LivingEntity thrower) {
        super(Reforge.ENDEST_PEARL_ENTITY.get(), thrower, level);
    }

    @Override
    protected Item getDefaultItem() {
        return Reforge.ENDEST_PEARL.get();
    }

    @Override
    protected void onHit(RayTraceResult result) {
        super.onHit(result);
        if (!level.isClientSide) {
            GapingVoid.open(level, result.getLocation(), getOwner());
            remove();
        }
    }
}
