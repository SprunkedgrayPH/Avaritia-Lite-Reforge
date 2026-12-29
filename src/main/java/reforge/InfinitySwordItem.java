package reforge;

import java.util.List;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import reforge.client.CosmicRenderer;

public class InfinitySwordItem extends SwordItem {
    public static final ResourceKey<DamageType> DAMAGE_TYPE =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(Reforge.MOD_ID, "infinity"));

    public InfinitySwordItem(Properties properties) {
        super(InfinityTier.INSTANCE, 3, -2.4F, properties);
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        Entity target = entity instanceof PartEntity<?> part ? part.getParent() : entity;
        if (!(target instanceof LivingEntity victim)) {
            return false;
        }
        if (!player.level().isClientSide) {
            kill(player, victim);
        }
        return true;
    }

    private static void kill(Player player, LivingEntity victim) {
        if (victim instanceof Player other && (other.isCreative() || other.isSpectator() || !player.canHarmPlayer(other))) {
            return;
        }
        DamageSource source = new DamageSource(
                player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE_TYPE), player);
        // The fallback below would override mods that protect players or areas by refusing damage, so ask them first.
        boolean allowed = victim instanceof Player
                ? ForgeHooks.onPlayerAttack(victim, source, Float.MAX_VALUE)
                : ForgeHooks.onLivingAttack(victim, source, Float.MAX_VALUE);
        if (!allowed) {
            return;
        }
        victim.invulnerableTime = 0;
        victim.hurt(source, Float.MAX_VALUE);

        // A killed dragon keeps 1 health while it flies off to die, so it only looks alive.
        boolean dragonIsDying = victim instanceof EnderDragon dragon
                && dragon.getPhaseManager().getCurrentPhase().getPhase() == EnderDragonPhase.DYING;
        if (victim.isAlive() && !dragonIsDying) {
            victim.setHealth(0.0F);
            victim.die(source);
        }
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(CosmicRenderer.EXTENSIONS);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.avaritia_reforge.infinity_sword.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
