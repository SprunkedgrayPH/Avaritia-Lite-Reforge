package reforge;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.monster.AbstractSkeletonEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ItemTier;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Sets targets on fire, and every skeleton it kills drops a wither skeleton skull. */
@Mod.EventBusSubscriber(modid = Reforge.MOD_ID)
public class SkullfireSwordItem extends SwordItem {
    public SkullfireSwordItem(Properties properties) {
        super(ItemTier.DIAMOND, 4, -2.4F, properties);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        target.setSecondsOnFire(4);
        return super.hurtEnemy(stack, target, attacker);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity victim = event.getEntityLiving();
        if (victim instanceof AbstractSkeletonEntity && event.getSource().getDirectEntity() instanceof LivingEntity
                && ((LivingEntity) event.getSource().getDirectEntity()).getMainHandItem().getItem() instanceof SkullfireSwordItem
                && event.getDrops().stream().noneMatch(drop -> drop.getItem().getItem() == Items.WITHER_SKELETON_SKULL)) {
            event.getDrops().add(new ItemEntity(victim.level, victim.getX(), victim.getY(), victim.getZ(), new ItemStack(Items.WITHER_SKELETON_SKULL)));
        }
    }
}
