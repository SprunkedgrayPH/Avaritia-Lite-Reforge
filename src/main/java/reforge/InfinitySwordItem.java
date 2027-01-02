package reforge;

import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.util.EntityDamageSource;

import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.DamageSource;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.boss.dragon.phase.PhaseType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.UseAction;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import net.minecraft.entity.boss.dragon.EnderDragonPartEntity;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Kills anything in one hit. Holding right-click blocks every attack, even from another of these. */
@Mod.EventBusSubscriber(modid = Reforge.MOD_ID)
public class InfinitySwordItem extends SwordItem {
    private static final float DAMAGE_TO_INFINITY_ARMOR = 4.0F;

    public InfinitySwordItem(Properties properties) {
        super(InfinityTier.INSTANCE, 3, -2.4F, properties);
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, PlayerEntity player, Entity entity) {
        Entity target = entity instanceof EnderDragonPartEntity ? ((EnderDragonPartEntity) entity).parentMob : entity;
        if (!(target instanceof LivingEntity)) {
            return false;
        }
        LivingEntity victim = (LivingEntity) target;
        if (!player.level.isClientSide) {
            kill(player, victim);
        }
        return true;
    }

    private static void kill(PlayerEntity player, LivingEntity victim) {
        if (victim instanceof PlayerEntity && (((PlayerEntity) victim).isSpectator() || !player.canHarmPlayer(((PlayerEntity) victim)))) {
            return;
        }
        DamageSource source = new InfinityDamageSource(player);
        // The fallback below would override mods that protect players or areas by refusing damage, so ask them first.
        boolean allowed = victim instanceof PlayerEntity
                ? ForgeHooks.onPlayerAttack(victim, source, Float.MAX_VALUE)
                : ForgeHooks.onLivingAttack(victim, source, Float.MAX_VALUE);
        if (!allowed) {
            return;
        }
        victim.invulnerableTime = 0;
        if (victim instanceof PlayerEntity && InfinityArmorItem.hasFullSet(victim)) {
            victim.hurt(source, DAMAGE_TO_INFINITY_ARMOR);
            return;
        }
        boolean wasGod = victim instanceof PlayerEntity && ((PlayerEntity) victim).isCreative() && ((PlayerEntity) victim).isAlive();
        victim.hurt(source, Float.MAX_VALUE);

        // A killed dragon keeps 1 health while it flies off to die, so it only looks alive.
        boolean dragonIsDying = victim instanceof EnderDragonEntity
                && ((EnderDragonEntity) victim).getPhaseManager().getCurrentPhase().getPhase() == PhaseType.DYING;
        if (victim.isAlive() && !dragonIsDying) {
            victim.setHealth(0.0F);
            victim.die(source);
        }
        if (wasGod && victim.getHealth() <= 0.0F) {
            Advancements.award(player, "creative_kill");
        }
    }

    @Override
    public ActionResult<ItemStack> use(World level, PlayerEntity player, Hand hand) {
        player.startUsingItem(hand);
        return new ActionResult<>(ActionResultType.SUCCESS, player.getItemInHand(hand));
    }

    @Override
    public UseAction getUseAnimation(ItemStack stack) {
        return UseAction.BLOCK;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent event) {
        if (event.getEntity() instanceof PlayerEntity && ((PlayerEntity) event.getEntity()).isUsingItem() && ((PlayerEntity) event.getEntity()).getUseItem().getItem() instanceof InfinitySwordItem) {
            event.setCanceled(true);
        }
    }

    static boolean isFromSword(DamageSource source) {
        return source instanceof InfinityDamageSource;
    }

    /** Picks one of five ways to say it. */
    private static class InfinityDamageSource extends EntityDamageSource {
        private static final int MESSAGES = 5;
        private final int message;

        InfinityDamageSource(PlayerEntity attacker) {
            super("avaritia.infinity", attacker);
            bypassArmor();
            bypassInvul();
            bypassMagic();
            message = attacker.getRandom().nextInt(MESSAGES);
        }

        @Override
        public ITextComponent getLocalizedDeathMessage(LivingEntity victim) {
            String key = "death.attack." + getMsgId() + (message == 0 ? "" : "." + message);
            return new TranslationTextComponent(key, victim.getDisplayName(), getEntity().getDisplayName());
        }
    }
}
