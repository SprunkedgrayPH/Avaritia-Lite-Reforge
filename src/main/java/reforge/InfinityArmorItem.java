package reforge;

import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.Holder;
import java.util.Map;
import java.util.List;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Each piece has a power of its own, and the full set stops all damage. Only the Sword of the Cosmos still hurts a little. */
@EventBusSubscriber(modid = Reforge.MOD_ID)
public class InfinityArmorItem extends ArmorItem {
    /** There is no such asset, so the game draws nothing and leaves it to our own InfinityArmorLayer. */
    private static final ResourceKey<EquipmentAsset> ASSET = ResourceKey.create(EquipmentAssets.ROOT_ID, ResourceLocation.fromNamespaceAndPath(Reforge.MOD_ID, "infinity"));
    private static final ArmorMaterial MATERIAL = new ArmorMaterial(1,
            Map.of(ArmorType.HELMET, 6, ArmorType.CHESTPLATE, 16, ArmorType.LEGGINGS, 12, ArmorType.BOOTS, 6), 1000, SoundEvents.ARMOR_EQUIP_NETHERITE,
            0.0F, 0.0F, InfinityTier.MATERIAL.repairItems(), ASSET);
    private static final String FLIGHT_GRANTED = Reforge.MOD_ID + ".flight";
    private static final String NIGHT_VISION_GRANTED = Reforge.MOD_ID + ".night_vision";
    private static final int NIGHT_VISION_TICKS = 400;
    /** The screen starts to flicker when less than 200 ticks are left. */
    private static final int NIGHT_VISION_RENEW = 220;
    private static final float BOOST = 0.15F;
    private static final double JUMP_BOOST = 0.4;

    public InfinityArmorItem(ArmorType type, Properties properties) {
        super(MATERIAL, type, properties.component(DataComponents.UNBREAKABLE, new Unbreakable(false)));
    }

    private static boolean isWearing(LivingEntity wearer, EquipmentSlot slot) {
        return wearer.getItemBySlot(slot).getItem() instanceof InfinityArmorItem;
    }

    public static boolean hasFullSet(LivingEntity wearer) {
        return isWearing(wearer, EquipmentSlot.HEAD) && isWearing(wearer, EquipmentSlot.CHEST)
                && isWearing(wearer, EquipmentSlot.LEGS) && isWearing(wearer, EquipmentSlot.FEET);
    }

    private static void tickHelmet(Player player) {
        player.setAirSupply(player.getMaxAirSupply());
        player.getFoodData().eat(20, 20.0F);
        if (!player.level().isClientSide) {
            giveNightVision(player);
        }
    }

    private static void removeHarmfulEffects(Player player) {
        List<Holder<MobEffect>> harmful = player.getActiveEffects().stream().map(MobEffectInstance::getEffect)
                .filter(effect -> effect.value().getCategory() == MobEffectCategory.HARMFUL).toList();
        harmful.forEach(player::removeEffect);
    }

    /** Leaves a longer potion alone. */
    private static void giveNightVision(Player player) {
        MobEffectInstance current = player.getEffect(MobEffects.NIGHT_VISION);
        if (current == null || current.endsWithin(NIGHT_VISION_RENEW)) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, NIGHT_VISION_TICKS, 0, true, false, false));
            player.getPersistentData().putBoolean(NIGHT_VISION_GRANTED, true);
        }
    }

    private static void takeNightVision(Player player) {
        if (player.getPersistentData().getBoolean(NIGHT_VISION_GRANTED)) {
            player.getPersistentData().remove(NIGHT_VISION_GRANTED);
            MobEffectInstance current = player.getEffect(MobEffects.NIGHT_VISION);
            if (current != null && current.endsWithin(NIGHT_VISION_TICKS) && !current.isVisible()) {
                player.removeEffect(MobEffects.NIGHT_VISION);
            }
        }
    }

    private static void boost(Player player) {
        boolean flying = player.getAbilities().flying;
        if (!player.onGround() && !flying && !player.isInWater()) {
            return;
        }
        float speed = BOOST * (flying ? 1.1F : 1.0F) * (player.isShiftKeyDown() ? 0.1F : 1.0F);
        if (player.zza != 0.0F) {
            player.moveRelative(player.zza > 0.0F ? speed : speed * 0.3F, new Vec3(0.0, 0.0, Math.signum(player.zza)));
        }
        if (player.xxa != 0.0F) {
            player.moveRelative(speed * 0.5F, new Vec3(Math.signum(player.xxa), 0.0, 0.0));
        }
    }

    /** Runs without the armor too, because flight and night vision have to be taken away again. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (isWearing(player, EquipmentSlot.HEAD)) {
            tickHelmet(player);
        }
        if (isWearing(player, EquipmentSlot.LEGS)) {
            player.clearFire();
        }
        if (player.level().isClientSide) {
            // The player's own game decides how they move; the server follows.
            if (isWearing(player, EquipmentSlot.FEET) && player.isLocalPlayer()) {
                boost(player);
            }
            return;
        }
        if (isWearing(player, EquipmentSlot.CHEST)) {
            removeHarmfulEffects(player);
        }
        if (!isWearing(player, EquipmentSlot.HEAD)) {
            takeNightVision(player);
        }
        boolean granted = player.getPersistentData().getBoolean(FLIGHT_GRANTED);
        if (isWearing(player, EquipmentSlot.CHEST)) {
            if (!granted || !player.getAbilities().mayfly) {
                player.getPersistentData().putBoolean(FLIGHT_GRANTED, true);
                player.getAbilities().mayfly = true;
                player.onUpdateAbilities();
            }
        } else if (granted) {
            player.getPersistentData().remove(FLIGHT_GRANTED);
            if (!player.isCreative() && !player.isSpectator()) {
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
            }
        }
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof Player player && isWearing(player, EquipmentSlot.FEET)) {
            player.setDeltaMovement(player.getDeltaMovement().add(0.0, JUMP_BOOST, 0.0));
        }
    }

    @SubscribeEvent
    public static void onAttacked(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player player && hasFullSet(player) && !event.getSource().is(InfinitySwordItem.DAMAGE_TYPE)) {
            event.setCanceled(true);
        }
    }

    /** The glint would draw the whole model, stars and all, a second time. */
    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

}
