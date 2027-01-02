package reforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import java.util.Random;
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
        super(thickness, 0.0F, 64, 64);
        // Thinner than the helmet, so the flashing eyes shine out through its eye holes.
        hat = new ModelPart(this, 32, 0);
        hat.addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8, thickness * 0.5F);
        body = new ModelPart(this, 16, 16 + textureY);
        body.addBox(-4.0F, 0.0F, -2.0F, 8, 12, 4, thickness);
        rightLeg = new ModelPart(this, 0, 16 + textureY);
        rightLeg.addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, thickness);
        rightLeg.setPos(-1.9F, 12.0F, 0.0F);
        leftLeg = new ModelPart(this, 0, 16 + textureY);
        leftLeg.mirror = true;
        leftLeg.addBox(-2.0F, 0.0F, -2.0F, 4, 12, 4, thickness);
        leftLeg.setPos(1.9F, 12.0F, 0.0F);
    }

    @SuppressWarnings("unchecked")
    public static <A extends HumanoidModel<?>> A of(LivingEntity wearer, EquipmentSlot slot) {
        InfinityArmorModel model = slot == EquipmentSlot.LEGS ? LEGGINGS : ARMOR;
        model.wearer = wearer;
        model.slot = slot;
        return (A) model;
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(Reforge.MOD_ID, "textures/models/armor/" + name + ".png");
    }

    private static ModelPart wings() {
        ModelPart wings = new ModelPart(64, 64, 0, 0);
        wings.addChild(wing(-1.5F, (float) Math.PI * 0.4F, true));
        wings.addChild(wing(1.5F, (float) Math.PI * -0.4F, false));
        return wings;
    }

    private static ModelPart wing(float x, float angle, boolean mirror) {
        ModelPart wing = new ModelPart(64, 64, 0, 0);
        wing.mirror = mirror;
        wing.addBox(0.0F, -11.6F, 0.0F, 0, 32, 32);
        wing.setPos(x, 0.0F, 2.0F);
        wing.yRot = angle;
        return wing;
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

        long time = wearer.level.getGameTime();
        float glow = (float) Math.pow(Math.sin(time / 10.0) * 0.5 + 0.5, 6) * 0.5F;
        if (slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS) {
            draw(CosmicRenderType.GLOW.apply(EYES), buffers, gems -> renderParts(pose, gems, CosmicRenderer.FULL_BRIGHT, 0.84F, 1.0F, 0.95F, glow));
        }
        if (fullSet) {
            int color = Mth.hsvToRgb(new Random(time / 3 * 1723609L).nextFloat(), 1.0F, 1.0F);
            draw(CosmicRenderType.BRIGHT.apply(EYES), buffers, eyes -> hat.render(pose, eyes, CosmicRenderer.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    (color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F, 1.0F));
        }
        if (slot == EquipmentSlot.CHEST && wearer instanceof Player && ((Player) wearer).abilities.flying) {
            WINGS.copyFrom(body);
            draw(RenderType.entityCutoutNoCull(WING), buffers, wing -> WINGS.render(pose, wing, light, OverlayTexture.NO_OVERLAY));
            drawStars(WING_MASK, buffers, stars -> WINGS.render(pose, stars, light, OverlayTexture.NO_OVERLAY));
            draw(CosmicRenderType.GLOW.apply(WING_GLOW), buffers, wing -> WINGS.render(pose, wing, CosmicRenderer.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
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
        if (CosmicShader.isWorking()) {
            CosmicShader.prepare(false, 1.0F);
            draw(CosmicRenderType.COSMIC.apply(mask), buffers, drawing);
        }
    }

    private static void draw(RenderType type, MultiBufferSource.BufferSource buffers, Drawing drawing) {
        drawing.to(buffers.getBuffer(type));
        buffers.endBatch(type);
    }
}
