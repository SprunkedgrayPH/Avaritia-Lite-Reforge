package reforge;

import net.minecraft.client.model.HumanoidModel;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.api.distmarker.Dist;
import java.util.stream.Collectors;
import java.util.List;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import reforge.client.InfinityArmorModel;

/** Each piece has a power of its own, and the full set stops all damage. Only the Sword of the Cosmos still hurts a little. */
@Mod.EventBusSubscriber(modid = Reforge.MOD_ID)
public class InfinityArmorItem extends ArmorItem {
    private static final String FLIGHT_GRANTED = Reforge.MOD_ID + ".flight";
    private static final String NIGHT_VISION_GRANTED = Reforge.MOD_ID + ".night_vision";
    private static final int NIGHT_VISION_TICKS = 400;
    /** The screen starts to flicker when less than 200 ticks are left. */
    private static final int NIGHT_VISION_RENEW = 220;
    private static final float BOOST = 0.15F;
    private static final double JUMP_BOOST = 0.4;

    public InfinityArmorItem(EquipmentSlot slot, Properties properties) {
        super(Material.INSTANCE, slot, properties);
    }

    private static boolean isWearing(LivingEntity wearer, EquipmentSlot slot) {
        return wearer.getItemBySlot(slot).getItem() instanceof InfinityArmorItem;
    }

    public static boolean hasFullSet(LivingEntity wearer) {
        return isWearing(wearer, EquipmentSlot.HEAD) && isWearing(wearer, EquipmentSlot.CHEST)
                && isWearing(wearer, EquipmentSlot.LEGS) && isWearing(wearer, EquipmentSlot.FEET);
    }

    @Override
    public void onArmorTick(ItemStack stack, Level level, Player player) {
        switch (slot) {
            case HEAD:
                player.setAirSupply(player.getMaxAirSupply());
                player.getFoodData().eat(20, 20.0F);
                if (!level.isClientSide) {
                    giveNightVision(player);
                }
                break;
            case CHEST:
                if (!level.isClientSide) {
                    List<MobEffect> harmful = player.getActiveEffects().stream().map(MobEffectInstance::getEffect)
                            .filter(effect -> effect.getCategory() == MobEffectCategory.HARMFUL).collect(Collectors.toList());
                    harmful.forEach(player::removeEffect);
                }
                break;
            case LEGS:
                player.clearFire();
                break;
            case FEET:
                // The player's own game decides how they move; the server follows.
                if (level.isClientSide && player.isLocalPlayer()) {
                    boost(player);
                }
                break;
            default:
                break;
        }
    }

    /** Leaves a longer potion alone. */
    private static void giveNightVision(Player player) {
        MobEffectInstance current = player.getEffect(MobEffects.NIGHT_VISION);
        if (current == null || current.getDuration() <= NIGHT_VISION_RENEW) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, NIGHT_VISION_TICKS, 0, true, false, false));
            player.getPersistentData().putBoolean(NIGHT_VISION_GRANTED, true);
        }
    }

    private static void takeNightVision(Player player) {
        if (player.getPersistentData().getBoolean(NIGHT_VISION_GRANTED)) {
            player.getPersistentData().remove(NIGHT_VISION_GRANTED);
            MobEffectInstance current = player.getEffect(MobEffects.NIGHT_VISION);
            if (current != null && current.getDuration() <= NIGHT_VISION_TICKS && !current.isVisible()) {
                player.removeEffect(MobEffects.NIGHT_VISION);
            }
        }
    }

    private static void boost(Player player) {
        boolean flying = player.abilities.flying;
        if (!player.isOnGround() && !flying && !player.isInWater()) {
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
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level.isClientSide) {
            return;
        }
        if (!isWearing(player, EquipmentSlot.HEAD)) {
            takeNightVision(player);
        }
        boolean granted = player.getPersistentData().getBoolean(FLIGHT_GRANTED);
        if (isWearing(player, EquipmentSlot.CHEST)) {
            if (!granted || !player.abilities.mayfly) {
                player.getPersistentData().putBoolean(FLIGHT_GRANTED, true);
                player.abilities.mayfly = true;
                player.onUpdateAbilities();
            }
        } else if (granted) {
            player.getPersistentData().remove(FLIGHT_GRANTED);
            if (!player.isCreative() && !player.isSpectator()) {
                player.abilities.mayfly = false;
                player.abilities.flying = false;
                player.onUpdateAbilities();
            }
        }
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (event.getEntity() instanceof Player && isWearing(((Player) event.getEntity()), EquipmentSlot.FEET)) {
            Player player = (Player) event.getEntity();
            player.setDeltaMovement(player.getDeltaMovement().add(0.0, JUMP_BOOST, 0.0));
        }
    }

    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent event) {
        if (event.getEntity() instanceof Player && hasFullSet(((Player) event.getEntity())) && !InfinitySwordItem.isFromSword(event.getSource())) {
            event.setCanceled(true);
        }
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String layer) {
        return Reforge.MOD_ID + ":textures/models/armor/infinity_armor.png";
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public <A extends HumanoidModel<?>> A getArmorModel(LivingEntity wearer, ItemStack stack, EquipmentSlot slot, A original) {
        return InfinityArmorModel.of(wearer, slot);
    }

    /** The glint would draw the whole model, stars and all, a second time. */
    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

    private enum Material implements ArmorMaterial {
        INSTANCE;

        /** Zero means it never wears out. */
        @Override
        public int getDurabilityForSlot(EquipmentSlot slot) {
            return 0;
        }

        @Override
        public int getDefenseForSlot(EquipmentSlot slot) {
            switch (slot) {
                case HEAD:
                case FEET:
                    return 6;
                case CHEST:
                    return 16;
                case LEGS:
                    return 12;
                default:
                    return 0;
            }
        }

        @Override
        public int getEnchantmentValue() {
            return 1000;
        }

        @Override
        public SoundEvent getEquipSound() {
            return SoundEvents.ARMOR_EQUIP_NETHERITE;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.EMPTY;
        }

        @Override
        public String getName() {
            return Reforge.MOD_ID + ":infinity";
        }

        @Override
        public float getToughness() {
            return 0.0F;
        }

        @Override
        public float getKnockbackResistance() {
            return 0.0F;
        }
    }
}
