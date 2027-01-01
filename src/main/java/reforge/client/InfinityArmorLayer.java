package reforge.client;

import java.util.List;
import java.util.function.Consumer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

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
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.PlayerRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import reforge.InfinityArmorItem;
import reforge.Reforge;

/** Infinity armor on the body: stars, pulsing gems, wings in flight, and a starry sheen with flashing eyes for a full set. */
public class InfinityArmorLayer<S extends HumanoidRenderState, M extends HumanoidModel<S>> extends RenderLayer<S, M> {
    private static final ModelPart WINGS = wings();

    private static final ResourceLocation ARMOR = texture("infinity_armor");
    private static final ResourceLocation MASK = texture("infinity_armor_mask");
    private static final ResourceLocation SHEEN_MASK = texture("infinity_armor_mask2");
    private static final ResourceLocation EYES = texture("infinity_armor_eyes");
    private static final ResourceLocation WING = texture("infinity_armor_wing");
    private static final ResourceLocation WING_MASK = texture("infinity_armor_wingmask");
    private static final ResourceLocation WING_GLOW = texture("infinity_armor_wingglow");

    private record Models<S extends HumanoidRenderState>(HumanoidModel<S> armor, HumanoidModel<S> leggings, HumanoidModel<S> sheen) {
        /** The leggings use the lower half of the texture. */
        static <S extends HumanoidRenderState> Models<S> create(boolean baby) {
            return new Models<>(model(1.0F, 0, baby), model(0.5F, 32, baby), model(0.0F, 0, baby));
        }

        private static <S extends HumanoidRenderState> HumanoidModel<S> model(float thickness, int textureY, boolean baby) {
            LayerDefinition layer = layer(thickness, textureY);
            return new HumanoidModel<>((baby ? layer.apply(HumanoidModel.BABY_TRANSFORMER) : layer).bakeRoot());
        }
    }

    private final Models<S> adult = Models.create(false);
    private final Models<S> baby = Models.create(true);

    public InfinityArmorLayer(RenderLayerParent<S, M> parent) {
        super(parent);
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(Reforge.MOD_ID, "textures/models/armor/" + name + ".png");
    }

    private static LayerDefinition layer(float thickness, int textureY) {
        CubeDeformation grow = new CubeDeformation(thickness);
        MeshDefinition mesh = HumanoidModel.createMesh(grow, 0.0F);
        PartDefinition root = mesh.getRoot();
        // Thinner than the helmet, so the flashing eyes shine out through its eye holes.
        root.getChild("head").addOrReplaceChild("hat", CubeListBuilder.create().texOffs(32, 0)
                .addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8, new CubeDeformation(thickness * 0.5F)), PartPose.ZERO);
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
    public void render(PoseStack pose, MultiBufferSource buffers, int light, S state, float yaw, float pitch) {
        Models<S> models = state.isBaby ? baby : adult;
        drawPiece(state.chestEquipment, EquipmentSlot.CHEST, models.armor(), models, pose, buffers, light, state);
        drawPiece(state.legsEquipment, EquipmentSlot.LEGS, models.leggings(), models, pose, buffers, light, state);
        drawPiece(state.feetEquipment, EquipmentSlot.FEET, models.armor(), models, pose, buffers, light, state);
        drawPiece(state.headEquipment, EquipmentSlot.HEAD, models.armor(), models, pose, buffers, light, state);
    }

    private static boolean isInfinity(ItemStack stack) {
        return stack.getItem() instanceof InfinityArmorItem;
    }

    private void drawPiece(ItemStack stack, EquipmentSlot slot, HumanoidModel<S> model, Models<S> models, PoseStack pose, MultiBufferSource buffers,
            int light, S state) {
        if (!isInfinity(stack)) {
            return;
        }
        getParentModel().copyPropertiesTo(model);
        model.root().copyFrom(getParentModel().root());
        model.setAllVisible(false);
        switch (slot) {
            case HEAD -> model.head.visible = model.hat.visible = true;
            case CHEST -> model.body.visible = model.rightArm.visible = model.leftArm.visible = true;
            case LEGS -> model.body.visible = model.rightLeg.visible = model.leftLeg.visible = true;
            default -> model.rightLeg.visible = model.leftLeg.visible = true;
        }
        draw(RenderType.armorCutoutNoCull(ARMOR), buffers, armor -> model.renderToBuffer(pose, armor, light, OverlayTexture.NO_OVERLAY));

        boolean fullSet = slot == EquipmentSlot.HEAD
                && List.of(state.chestEquipment, state.legsEquipment, state.feetEquipment).stream().allMatch(InfinityArmorLayer::isInfinity);
        if (fullSet) {
            getParentModel().copyPropertiesTo(models.sheen());
            models.sheen().setAllVisible(true);
            drawStars(SHEEN_MASK, buffers, stars -> models.sheen().renderToBuffer(pose, stars, light, OverlayTexture.NO_OVERLAY));
        }
        drawStars(MASK, buffers, stars -> model.renderToBuffer(pose, stars, light, OverlayTexture.NO_OVERLAY));

        Minecraft minecraft = Minecraft.getInstance();
        long time = minecraft.level == null ? 0L : minecraft.level.getGameTime();
        float glow = (float) Math.pow(Math.sin(time / 10.0) * 0.5 + 0.5, 6) * 0.5F;
        int glowColor = ARGB.colorFromFloat(glow, 0.84F, 1.0F, 0.95F);
        if (slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS) {
            draw(CosmicRenderType.GLOW.apply(EYES), buffers, gems -> model.renderToBuffer(pose, gems, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, glowColor));
        }
        if (fullSet) {
            int flash = ARGB.opaque(Mth.hsvToRgb(RandomSource.create(time / 3 * 1723609L).nextFloat(), 1.0F, 1.0F));
            pose.pushPose();
            model.root().translateAndRotate(pose);
            model.head.translateAndRotate(pose);
            draw(RenderType.entityTranslucentEmissive(EYES), buffers, eyes -> model.hat.render(pose, eyes, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, flash));
            pose.popPose();
        }
        if (slot == EquipmentSlot.CHEST && isFlying(state)) {
            WINGS.copyFrom(model.body);
            draw(RenderType.entityCutoutNoCull(WING), buffers, wing -> WINGS.render(pose, wing, light, OverlayTexture.NO_OVERLAY));
            drawStars(WING_MASK, buffers, stars -> WINGS.render(pose, stars, light, OverlayTexture.NO_OVERLAY));
            draw(CosmicRenderType.GLOW.apply(WING_GLOW), buffers, wing -> WINGS.render(pose, wing, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, glowColor));
        }
    }

    private static boolean isFlying(HumanoidRenderState state) {
        return state instanceof PlayerRenderState player && Minecraft.getInstance().level != null
                && Minecraft.getInstance().level.getEntity(player.id) instanceof Player wearer && wearer.getAbilities().flying;
    }

    private static void drawStars(ResourceLocation mask, MultiBufferSource buffers, Consumer<VertexConsumer> drawing) {
        Cosmic.prepareShader(false, 1.0F);
        draw(CosmicRenderType.COSMIC.apply(mask), buffers, drawing);
    }

    private static void draw(RenderType type, MultiBufferSource buffers, Consumer<VertexConsumer> drawing) {
        drawing.accept(buffers.getBuffer(type));
        Cosmic.finish(buffers, type);
    }
}
