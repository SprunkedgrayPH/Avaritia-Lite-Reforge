package reforge;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.EntityDamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.Nullable;

/** Kills anything in one hit. Holding right-click blocks every attack, even from another of these. */
public class InfinitySwordItem extends SwordItem {
    private static final float DAMAGE_TO_INFINITY_ARMOR = 4.0F;
    /** While asking other mods, an attack event is only a question and nobody gets hurt. */
    private static boolean asking;

    public InfinitySwordItem(Properties properties) {
        super(InfinityTier.INSTANCE, 3, -2.4F, properties);
    }

    static InteractionResult onAttack(Player player, Level level, InteractionHand hand, Entity entity, @Nullable EntityHitResult hit) {
        Entity target = entity instanceof EnderDragonPart ? ((EnderDragonPart) entity).parentMob : entity;
        if (asking || player.isSpectator() || !(player.getMainHandItem().getItem() instanceof InfinitySwordItem) || !(target instanceof LivingEntity)) {
            return InteractionResult.PASS;
        }
        LivingEntity victim = (LivingEntity) target;
        if (!level.isClientSide) {
            kill(player, victim, entity);
        }
        return InteractionResult.SUCCESS;
    }

    private static void kill(Player player, LivingEntity victim, Entity attacked) {
        if (victim instanceof Player && (((Player) victim).isSpectator() || !player.canHarmPlayer(((Player) victim)))) {
            return;
        }
        // Mods that protect players or areas refuse the attack, but the ones after this mod have not been asked yet.
        if (!isAttackAllowed(player, attacked) || !allowDamage(victim)) {
            return;
        }
        DamageSource source = new InfinityDamageSource(player);
        victim.invulnerableTime = 0;
        if (victim instanceof Player && InfinityArmorItem.hasFullSet(victim)) {
            victim.hurt(source, DAMAGE_TO_INFINITY_ARMOR);
            return;
        }
        boolean wasGod = victim instanceof Player && ((Player) victim).isCreative() && ((Player) victim).isAlive();
        victim.hurt(source, Float.MAX_VALUE);

        // A killed dragon keeps 1 health while it flies off to die, so it only looks alive.
        boolean dragonIsDying = victim instanceof EnderDragon
                && ((EnderDragon) victim).getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.DYING;
        if (victim.isAlive() && !dragonIsDying) {
            victim.setHealth(0.0F);
            victim.die(source);
        }
        if (wasGod && victim.getHealth() <= 0.0F) {
            Advancements.award(player, "creative_kill");
        }
    }

    private static boolean isAttackAllowed(Player player, Entity target) {
        asking = true;
        try {
            return AttackEntityCallback.EVENT.invoker().interact(player, player.level, InteractionHand.MAIN_HAND, target, null) == InteractionResult.PASS;
        } finally {
            asking = false;
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return new InteractionResultHolder<>(InteractionResult.SUCCESS, player.getItemInHand(hand));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BLOCK;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    /** Holding right-click blocks everything. */
    public static boolean allowDamage(LivingEntity victim) {
        return !(victim instanceof Player && victim.isUsingItem() && victim.getUseItem().getItem() instanceof InfinitySwordItem);
    }

    static boolean isFromSword(DamageSource source) {
        return source instanceof InfinityDamageSource;
    }

    /** Picks one of five ways to say it. */
    private static class InfinityDamageSource extends EntityDamageSource {
        private static final int MESSAGES = 5;
        private final int message;

        InfinityDamageSource(Player attacker) {
            super("avaritia.infinity", attacker);
            bypassArmor();
            bypassInvul();
            bypassMagic();
            message = attacker.getRandom().nextInt(MESSAGES);
        }

        @Override
        public Component getLocalizedDeathMessage(LivingEntity victim) {
            String key = "death.attack." + getMsgId() + (message == 0 ? "" : "." + message);
            return new TranslatableComponent(key, victim.getDisplayName(), getEntity().getDisplayName());
        }
    }
}
