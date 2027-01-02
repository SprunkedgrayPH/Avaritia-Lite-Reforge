package reforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import reforge.InfinityArmorItem;
import reforge.Reforge;

/** Infinity armor on the body: stars, pulsing gems, wings in flight, and a starry sheen with flashing eyes for a full set. */
public class InfinityArmorModel extends HumanoidModel<LivingEntity> {
    private static final InfinityArmorModel ARMOR = new InfinityArmorModel(1.0F, 0);
    private static final InfinityArmorModel LEGGINGS = new InfinityArmorModel(0.5F, 32);
    private static final InfinityArmorModel SHEEN = new InfinityArmorModel(0.0F, 0);
    private static final ModelPart WINGS = wings();

    private static final ResourceLocation TEXTURE = texture("infinity_armor");
    private static final ResourceLocation MASK = texture("infinity_armor_mask");
    private static final ResourceLocation SHEEN_MASK = texture("infinity_armor_mask2");
    private static final ResourceLocation EYES = texture("infinity_armor_eyes");
    private static final ResourceLocation WING = texture("infinity_armor_wing");
    private static final ResourceLocation WING_MASK = texture("infinity_armor_wingmask");
    private static final ResourceLocation WING_GLOW = texture("infinity_armor_wingglow");

    private LivingEntity wearer;
    private EquipmentSlot slot;

    /** The leggings use the lower half of the texture. */
    private InfinityArmorModel(float thickness, int textureY) {
        super(layer(thickness, textureY).bakeRoot());
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(Reforge.MOD_ID, "textures/models/armor/" + name + ".png");
    }

    static void render(PoseStack pose, MultiBufferSource buffers, ItemStack stack, LivingEntity wearer, EquipmentSlot slot, int light, HumanoidModel<LivingEntity> body) {
        InfinityArmorModel model = slot == EquipmentSlot.LEGS ? LEGGINGS : ARMOR;
        model.wearer = wearer;
        model.slot = slot;
        body.copyPropertiesTo(model);
        model.setAllVisible(false);
        model.head.visible = model.hat.visible = slot == EquipmentSlot.HEAD;
        model.body.visible = slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS;
        model.rightArm.visible = model.leftArm.visible = slot == EquipmentSlot.CHEST;
        model.rightLeg.visible = model.leftLeg.visible = slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET;
        ArmorRenderer.renderPart(pose, buffers, light, stack, model, TEXTURE);
    }

    private static LayerDefinition layer(float thickness, int textureY) {
        CubeDeformation grow = new CubeDeformation(thickness);
        MeshDefinition mesh = HumanoidModel.createMesh(grow, 0.0F);
        PartDefinition root = mesh.getRoot();
        // Thinner than the helmet, so the flashing eyes shine out through its eye holes.
        root.addOrReplaceChild("hat", CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8, new CubeDeformation(thickness * 0.5F)), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16 + textureY).addBox(-4.0F, 0.0F, -2.0F, 8, 12, 4, grow), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 16 + textureY).addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, grow),
                PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 16 + textureY).mirror().addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, grow),
                PartPose.offset(1.9F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static ModelPart wings() {
        MeshDefinition mesh = new MeshDefinition();
        float angle = Mth.PI * 0.4F;
        mesh.getRoot().addOrReplaceChild("left", CubeListBuilder.create().mirror().addBox(0.0F, -11.6F, 0.0F, 0, 32, 32),
                PartPose.offsetAndRotation(-1.5F, 0.0F, 2.0F, 0.0F, angle, 0.0F));
        mesh.getRoot().addOrReplaceChild("right", CubeListBuilder.create().addBox(0.0F, -11.6F, 0.0F, 0, 32, 32),
                PartPose.offsetAndRotation(1.5F, 0.0F, 2.0F, 0.0F, -angle, 0.0F));
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer consumer, int light, int overlay, float red, float green, float blue, float alpha) {
        super.renderToBuffer(pose, consumer, light, overlay, red, green, blue, alpha);

        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        boolean fullSet = slot == EquipmentSlot.HEAD && InfinityArmorItem.hasFullSet(wearer);
        if (fullSet) {
            copyPropertiesTo(SHEEN);
            SHEEN.setAllVisible(true);
            drawStars(SHEEN_MASK, buffers, stars -> SHEEN.renderParts(pose, stars, light, 1.0F, 1.0F, 1.0F, 1.0F));
        }
        drawStars(MASK, buffers, stars -> renderParts(pose, stars, light, 1.0F, 1.0F, 1.0F, 1.0F));

        long time = wearer.level().getGameTime();
        float glow = (float) Math.pow(Math.sin(time / 10.0) * 0.5 + 0.5, 6) * 0.5F;
        if (slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS) {
            draw(CosmicRenderType.GLOW.apply(EYES), buffers, gems -> renderParts(pose, gems, LightTexture.FULL_BRIGHT, 0.84F, 1.0F, 0.95F, glow));
        }
        if (fullSet) {
            int color = Mth.hsvToRgb(RandomSource.create(time / 3 * 1723609L).nextFloat(), 1.0F, 1.0F);
            draw(RenderType.entityTranslucentEmissive(EYES), buffers, eyes -> hat.render(pose, eyes, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    (color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F, 1.0F));
        }
        if (slot == EquipmentSlot.CHEST && wearer instanceof Player player && player.getAbilities().flying) {
            WINGS.copyFrom(body);
            draw(RenderType.entityCutoutNoCull(WING), buffers, wing -> WINGS.render(pose, wing, light, OverlayTexture.NO_OVERLAY));
            drawStars(WING_MASK, buffers, stars -> WINGS.render(pose, stars, light, OverlayTexture.NO_OVERLAY));
            draw(CosmicRenderType.GLOW.apply(WING_GLOW), buffers, wing -> WINGS.render(pose, wing, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    0.84F, 1.0F, 0.95F, glow));
        }
    }

    private void renderParts(PoseStack pose, VertexConsumer consumer, int light, float red, float green, float blue, float alpha) {
        super.renderToBuffer(pose, consumer, light, OverlayTexture.NO_OVERLAY, red, green, blue, alpha);
    }

    private interface Drawing {
        void to(VertexConsumer consumer);
    }

    private static void drawStars(ResourceLocation mask, MultiBufferSource.BufferSource buffers, Drawing drawing) {
        CosmicRenderer.prepareShader(false, 1.0F);
        draw(CosmicRenderType.COSMIC.apply(mask), buffers, drawing);
    }

    private static void draw(RenderType type, MultiBufferSource.BufferSource buffers, Drawing drawing) {
        drawing.to(buffers.getBuffer(type));
        buffers.endBatch(type);
    }
}
