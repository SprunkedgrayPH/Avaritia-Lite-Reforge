package reforge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.layers.AbstractArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import reforge.InfinityArmorItem;
import reforge.client.InfinityArmorModel;

/** This version of Fabric has nothing for armor with a model of its own. */
@Mixin(AbstractArmorLayer.class)
abstract class AbstractArmorLayerMixin {
    @ModifyExpressionValue(method = "renderArmorPiece", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/layers/AbstractArmorLayer;getArmorModel(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/client/model/HumanoidModel;"))
    private HumanoidModel<?> useOurModel(HumanoidModel<?> original, LivingEntity wearer, float limbSwing, float limbSwingAmount, float partialTick,
            float age, float headYaw, float headPitch, float scale, EquipmentSlot slot) {
        return isOurs(wearer, slot) ? InfinityArmorModel.of(wearer, slot) : original;
    }

    @ModifyExpressionValue(method = "renderArmorPiece", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/layers/AbstractArmorLayer;getArmorLocation(Lnet/minecraft/world/item/ArmorItem;Z)Lnet/minecraft/resources/ResourceLocation;"))
    private ResourceLocation useOurTexture(ResourceLocation original, LivingEntity wearer, float limbSwing, float limbSwingAmount, float partialTick,
            float age, float headYaw, float headPitch, float scale, EquipmentSlot slot) {
        return isOurs(wearer, slot) ? InfinityArmorModel.TEXTURE : original;
    }

    private static boolean isOurs(LivingEntity wearer, EquipmentSlot slot) {
        return wearer.getItemBySlot(slot).getItem() instanceof InfinityArmorItem;
    }
}
