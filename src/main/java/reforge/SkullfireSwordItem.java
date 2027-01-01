package reforge;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Sets targets on fire, and every skeleton it kills drops a wither skeleton skull. */
@EventBusSubscriber(modid = Reforge.MOD_ID)
public class SkullfireSwordItem extends SwordItem {
    public SkullfireSwordItem(Properties properties) {
        super(Tiers.DIAMOND, properties.attributes(createAttributes(Tiers.DIAMOND, 4, -2.4F)));
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        target.igniteForSeconds(4.0F);
        return super.hurtEnemy(stack, target, attacker);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim instanceof AbstractSkeleton && event.getSource().getDirectEntity() instanceof LivingEntity attacker
                && attacker.getMainHandItem().getItem() instanceof SkullfireSwordItem
                && event.getDrops().stream().noneMatch(drop -> drop.getItem().is(Items.WITHER_SKELETON_SKULL))) {
            event.getDrops().add(new ItemEntity(victim.level(), victim.getX(), victim.getY(), victim.getZ(), new ItemStack(Items.WITHER_SKELETON_SKULL)));
        }
    }
}
