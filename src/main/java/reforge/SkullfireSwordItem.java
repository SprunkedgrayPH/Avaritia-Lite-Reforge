package reforge;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.ToolMaterial;

/** Sets targets on fire, and every skeleton it kills drops a wither skeleton skull. */
public class SkullfireSwordItem extends SwordItem {
    public SkullfireSwordItem(Properties properties) {
        super(ToolMaterial.DIAMOND, 4, -2.4F, properties);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        target.igniteForSeconds(4.0F);
        return super.hurtEnemy(stack, target, attacker);
    }

    /** Runs right after the skeleton dropped its own things. */
    public static void onDrops(ServerLevel level, LivingEntity victim, DamageSource source) {
        if (victim instanceof AbstractSkeleton && source.getDirectEntity() instanceof LivingEntity attacker
                && attacker.getMainHandItem().getItem() instanceof SkullfireSwordItem
                && level.getEntitiesOfClass(ItemEntity.class, victim.getBoundingBox().inflate(1.0),
                        drop -> drop.tickCount == 0 && drop.getItem().is(Items.WITHER_SKELETON_SKULL)).isEmpty()) {
            victim.spawnAtLocation(level, Items.WITHER_SKELETON_SKULL);
        }
    }
}
