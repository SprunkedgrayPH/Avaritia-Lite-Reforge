package reforge.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.AbstractArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import reforge.InfinityArmorItem;
import reforge.client.InfinityArmorModel;

/** This version of Fabric has nothing for armor with a model of its own. */
@Mixin(AbstractArmorLayer.class)
abstract class AbstractArmorLayerMixin {
    @ModifyExpressionValue(method = "renderArmorPiece", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/layers/AbstractArmorLayer;getArmorModel(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/client/model/HumanoidModel;"))
    private HumanoidModel<?> useOurModel(HumanoidModel<?> original, PoseStack pose, MultiBufferSource buffers, LivingEntity wearer, float limbSwing, float limbSwingAmount,
            float partialTick, float age, float headYaw, float headPitch, EquipmentSlot slot, int light) {
        return wearer.getItemBySlot(slot).getItem() instanceof InfinityArmorItem ? InfinityArmorModel.of(wearer, slot) : original;
    }

    @ModifyExpressionValue(method = "renderModel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/layers/AbstractArmorLayer;getArmorLocation(Lnet/minecraft/world/item/ArmorItem;ZLjava/lang/String;)Lnet/minecraft/resources/ResourceLocation;"))
    private ResourceLocation useOurTexture(ResourceLocation original, PoseStack pose, MultiBufferSource buffers, int light, ArmorItem item) {
        return item instanceof InfinityArmorItem ? InfinityArmorModel.TEXTURE : original;
    }
}
