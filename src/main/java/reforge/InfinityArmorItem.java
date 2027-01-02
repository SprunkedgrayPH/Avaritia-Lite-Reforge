package reforge;

import net.minecraft.client.renderer.entity.model.BipedModel;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.api.distmarker.Dist;
import java.util.stream.Collectors;
import java.util.List;

import net.minecraft.util.SoundEvent;
import net.minecraft.util.SoundEvents;
import net.minecraft.potion.Effect;
import net.minecraft.potion.EffectType;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import net.minecraft.entity.Entity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.IArmorMaterial;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.world.World;
import net.minecraft.util.math.vector.Vector3d;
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

    public InfinityArmorItem(EquipmentSlotType slot, Properties properties) {
        super(Material.INSTANCE, slot, properties);
    }

    private static boolean isWearing(LivingEntity wearer, EquipmentSlotType slot) {
        return wearer.getItemBySlot(slot).getItem() instanceof InfinityArmorItem;
    }

    public static boolean hasFullSet(LivingEntity wearer) {
        return isWearing(wearer, EquipmentSlotType.HEAD) && isWearing(wearer, EquipmentSlotType.CHEST)
                && isWearing(wearer, EquipmentSlotType.LEGS) && isWearing(wearer, EquipmentSlotType.FEET);
    }

    @Override
    public void onArmorTick(ItemStack stack, World level, PlayerEntity player) {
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
                    List<Effect> harmful = player.getActiveEffects().stream().map(EffectInstance::getEffect)
                            .filter(effect -> effect.getCategory() == EffectType.HARMFUL).collect(Collectors.toList());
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
    private static void giveNightVision(PlayerEntity player) {
        EffectInstance current = player.getEffect(Effects.NIGHT_VISION);
        if (current == null || current.getDuration() <= NIGHT_VISION_RENEW) {
            player.addEffect(new EffectInstance(Effects.NIGHT_VISION, NIGHT_VISION_TICKS, 0, true, false, false));
            player.getPersistentData().putBoolean(NIGHT_VISION_GRANTED, true);
        }
    }

    private static void takeNightVision(PlayerEntity player) {
        if (player.getPersistentData().getBoolean(NIGHT_VISION_GRANTED)) {
            player.getPersistentData().remove(NIGHT_VISION_GRANTED);
            EffectInstance current = player.getEffect(Effects.NIGHT_VISION);
            if (current != null && current.getDuration() <= NIGHT_VISION_TICKS && !current.isVisible()) {
                player.removeEffect(Effects.NIGHT_VISION);
            }
        }
    }

    private static void boost(PlayerEntity player) {
        boolean flying = player.abilities.flying;
        if (!player.isOnGround() && !flying && !player.isInWater()) {
            return;
        }
        float speed = BOOST * (flying ? 1.1F : 1.0F) * (player.isShiftKeyDown() ? 0.1F : 1.0F);
        if (player.zza != 0.0F) {
            player.moveRelative(player.zza > 0.0F ? speed : speed * 0.3F, new Vector3d(0.0, 0.0, Math.signum(player.zza)));
        }
        if (player.xxa != 0.0F) {
            player.moveRelative(speed * 0.5F, new Vector3d(Math.signum(player.xxa), 0.0, 0.0));
        }
    }

    /** Runs without the armor too, because flight and night vision have to be taken away again. */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        PlayerEntity player = event.player;
        if (event.phase != TickEvent.Phase.END || player.level.isClientSide) {
            return;
        }
        if (!isWearing(player, EquipmentSlotType.HEAD)) {
            takeNightVision(player);
        }
        boolean granted = player.getPersistentData().getBoolean(FLIGHT_GRANTED);
        if (isWearing(player, EquipmentSlotType.CHEST)) {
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
        if (event.getEntity() instanceof PlayerEntity && isWearing(((PlayerEntity) event.getEntity()), EquipmentSlotType.FEET)) {
            PlayerEntity player = (PlayerEntity) event.getEntity();
            player.setDeltaMovement(player.getDeltaMovement().add(0.0, JUMP_BOOST, 0.0));
        }
    }

    @SubscribeEvent
    public static void onAttacked(LivingAttackEvent event) {
        if (event.getEntity() instanceof PlayerEntity && hasFullSet(((PlayerEntity) event.getEntity())) && !InfinitySwordItem.isFromSword(event.getSource())) {
            event.setCanceled(true);
        }
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlotType slot, String layer) {
        return Reforge.MOD_ID + ":textures/models/armor/infinity_armor.png";
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public <A extends BipedModel<?>> A getArmorModel(LivingEntity wearer, ItemStack stack, EquipmentSlotType slot, A original) {
        return InfinityArmorModel.of(wearer, slot);
    }

    /** The glint would draw the whole model, stars and all, a second time. */
    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

    private enum Material implements IArmorMaterial {
        INSTANCE;

        /** Zero means it never wears out. */
        @Override
        public int getDurabilityForSlot(EquipmentSlotType slot) {
            return 0;
        }

        @Override
        public int getDefenseForSlot(EquipmentSlotType slot) {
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
