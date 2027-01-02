package reforge;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.Nullable;

/** Kills anything in one hit. Holding right-click blocks every attack, even from another of these. */
public class InfinitySwordItem extends SwordItem {
    public static final ResourceKey<DamageType> DAMAGE_TYPE =
            ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(Reforge.MOD_ID, "infinity"));

    private static final float DAMAGE_TO_INFINITY_ARMOR = 4.0F;

    public InfinitySwordItem(Properties properties) {
        super(InfinityTier.MATERIAL, 3, -2.4F, properties.component(DataComponents.UNBREAKABLE, new Unbreakable(false)));
    }

    static InteractionResult onAttack(Player player, Level level, InteractionHand hand, Entity entity, @Nullable EntityHitResult hit) {
        Entity target = entity instanceof EnderDragonPart part ? part.parentMob : entity;
        if (player.isSpectator() || !(player.getMainHandItem().getItem() instanceof InfinitySwordItem) || !(target instanceof LivingEntity victim)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            kill(serverLevel, player, victim);
        }
        return InteractionResult.SUCCESS;
    }

    private static void kill(ServerLevel level, Player player, LivingEntity victim) {
        if (victim instanceof Player other && (other.isSpectator() || !player.canHarmPlayer(other))) {
            return;
        }
        DamageSource source = new InfinityDamageSource(
                level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DAMAGE_TYPE), player);
        // The fallback below would override mods that protect players or areas by refusing damage, so ask them first.
        if (!ServerLivingEntityEvents.ALLOW_DAMAGE.invoker().allowDamage(victim, source, Float.MAX_VALUE)) {
            return;
        }
        victim.invulnerableTime = 0;
        if (victim instanceof Player && InfinityArmorItem.hasFullSet(victim)) {
            victim.hurtServer(level, source, DAMAGE_TO_INFINITY_ARMOR);
            return;
        }
        boolean wasGod = victim instanceof Player other && other.isCreative() && other.isAlive();
        victim.hurtServer(level, source, Float.MAX_VALUE);

        // A killed dragon keeps 1 health while it flies off to die, so it only looks alive.
        boolean dragonIsDying = victim instanceof EnderDragon dragon
                && dragon.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.DYING;
        if (victim.isAlive() && !dragonIsDying) {
            victim.setHealth(0.0F);
            victim.die(source);
        }
        if (wasGod && victim.isDeadOrDying()) {
            Advancements.award(player, "creative_kill");
        }
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BLOCK;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    /** Holding right-click blocks everything. */
    static boolean allowDamage(LivingEntity victim, DamageSource source, float amount) {
        return !(victim instanceof Player && victim.isUsingItem() && victim.getUseItem().getItem() instanceof InfinitySwordItem);
    }

    /** Picks one of five ways to say it. */
    private static class InfinityDamageSource extends DamageSource {
        private static final int MESSAGES = 5;
        private final int message;

        InfinityDamageSource(Holder<DamageType> type, Player attacker) {
            super(type, attacker);
            message = attacker.getRandom().nextInt(MESSAGES);
        }

        @Override
        public Component getLocalizedDeathMessage(LivingEntity victim) {
            String key = "death.attack." + getMsgId() + (message == 0 ? "" : "." + message);
            return Component.translatable(key, victim.getDisplayName(), getEntity().getDisplayName());
        }
    }
}
