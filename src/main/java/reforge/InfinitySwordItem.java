package reforge;

import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.damagesource.EntityDamageSource;
import java.util.function.Consumer;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.client.IItemRenderProperties;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import reforge.client.CosmicRenderer;

/** Kills anything in one hit. Holding right-click blocks every attack, even from another of these. */
@Mod.EventBusSubscriber(modid = Reforge.MOD_ID)
public class InfinitySwordItem extends SwordItem {
    private static final float DAMAGE_TO_INFINITY_ARMOR = 4.0F;

    public InfinitySwordItem(Properties properties) {
        super(InfinityTier.INSTANCE, 3, -2.4F, properties);
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        Entity target = entity instanceof PartEntity<?> part ? part.getParent() : entity;
        if (!(target instanceof LivingEntity victim)) {
            return false;
        }
        if (!player.level.isClientSide) {
            kill(player, victim);
        }
        return true;
    }

    private static void kill(Player player, LivingEntity victim) {
        if (victim instanceof Player other && (other.isSpectator() || !player.canHarmPlayer(other))) {
            return;
        }
        DamageSource source = new InfinityDamageSource(player);
        // The fallback below would override mods that protect players or areas by refusing damage, so ask them first.
        boolean allowed = victim instanceof Player
                ? ForgeHooks.onPlayerAttack(victim, source, Float.MAX_VALUE)
                : ForgeHooks.onLivingAttack(victim, source, Float.MAX_VALUE);
        if (!allowed) {
            return;
        }
        victim.invulnerableTime = 0;
        if (victim instanceof Player && InfinityArmorItem.hasFullSet(victim)) {
            victim.hurt(source, DAMAGE_TO_INFINITY_ARMOR);
            return;
        }
        boolean wasGod = victim instanceof Player other && other.isCreative() && other.isAlive();
        victim.hurt(source, Float.MAX_VALUE);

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
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BLOCK;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent event) {
        if (event.getEntity() instanceof Player player && player.isUsingItem() && player.getUseItem().getItem() instanceof InfinitySwordItem) {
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

    @Override
    public void initializeClient(Consumer<IItemRenderProperties> consumer) {
        consumer.accept(CosmicRenderer.EXTENSIONS);
    }
}
