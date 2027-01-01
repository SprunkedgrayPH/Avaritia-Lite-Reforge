package reforge.client;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.model.Model;
import java.util.function.Function;
import java.util.Map;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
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
    private static final Identifier ARMOR = texture("infinity_armor");
    private static final Identifier MASK = texture("infinity_armor_mask");
    private static final Identifier SHEEN_MASK = texture("infinity_armor_mask2");
    private static final Identifier EYES = texture("infinity_armor_eyes");
    private static final Identifier WING = texture("infinity_armor_wing");
    private static final Identifier WING_MASK = texture("infinity_armor_wingmask");
    private static final Identifier WING_GLOW = texture("infinity_armor_wingglow");

    /** How the wearer stands. Drawing happens later, when the wearer's own model may already be showing someone else. */
    private record Stance(PartPose root, PartPose head, PartPose body, PartPose rightArm, PartPose leftArm, PartPose rightLeg, PartPose leftLeg) {
        static Stance of(HumanoidModel<?> model) {
            return new Stance(model.root().storePose(), model.head.storePose(), model.body.storePose(), model.rightArm.storePose(),
                    model.leftArm.storePose(), model.rightLeg.storePose(), model.leftLeg.storePose());
        }
    }

    /** Some parts of a body, standing like the wearer does. */
    private static final class Shape extends Model<Stance> {
        private static final Map<String, Function<Stance, PartPose>> POSES = Map.of("head", Stance::head, "body", Stance::body,
                "right_arm", Stance::rightArm, "left_arm", Stance::leftArm, "right_leg", Stance::rightLeg, "left_leg", Stance::leftLeg);

        Shape(LayerDefinition layer, String... parts) {
            super(layer.bakeRoot(), RenderTypes::armorCutoutNoCull);
            for (String name : POSES.keySet()) {
                if (root.hasChild(name)) {
                    root.getChild(name).visible = List.of(parts).contains(name);
                }
            }
        }

        @Override
        public void setupAnim(Stance stance) {
            root.loadPose(stance.root());
            POSES.forEach((name, pose) -> {
                if (root.hasChild(name)) {
                    root.getChild(name).loadPose(pose.apply(stance));
                }
            });
        }
    }

    private static final Map<EquipmentSlot, Shape> SHAPES = Map.of(
            EquipmentSlot.HEAD, new Shape(layer(1.0F, 0), "head"),
            EquipmentSlot.CHEST, new Shape(layer(1.0F, 0), "body", "right_arm", "left_arm"),
            // The leggings use the lower half of the texture.
            EquipmentSlot.LEGS, new Shape(layer(0.5F, 32), "body", "right_leg", "left_leg"),
            EquipmentSlot.FEET, new Shape(layer(1.0F, 0), "right_leg", "left_leg"));
    private static final Shape SHEEN = new Shape(layer(0.0F, 0), "head", "body", "right_arm", "left_arm", "right_leg", "left_leg");
    private static final Shape EYE_HOLES = eyeHoles();
    private static final Shape WINGS = new Shape(wings(), "body");

    public InfinityArmorLayer(RenderLayerParent<S, M> parent) {
        super(parent);
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(Reforge.MOD_ID, "textures/models/armor/" + name + ".png");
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

    /** Only the thinner layer under the helmet. */
    private static Shape eyeHoles() {
        Shape shape = new Shape(layer(1.0F, 0), "head");
        shape.root().getChild("head").skipDraw = true;
        return shape;
    }

    private static LayerDefinition wings() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        float angle = Mth.PI * 0.4F;
        body.addOrReplaceChild("left", CubeListBuilder.create().mirror().addBox(0.0F, -11.6F, 0.0F, 0, 32, 32),
                PartPose.offsetAndRotation(-1.5F, 0.0F, 2.0F, 0.0F, angle, 0.0F));
        body.addOrReplaceChild("right", CubeListBuilder.create().addBox(0.0F, -11.6F, 0.0F, 0, 32, 32),
                PartPose.offsetAndRotation(1.5F, 0.0F, 2.0F, 0.0F, -angle, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, S state, float yaw, float pitch) {
        drawPiece(state.chestEquipment, EquipmentSlot.CHEST, pose, collector, light, state);
        drawPiece(state.legsEquipment, EquipmentSlot.LEGS, pose, collector, light, state);
        drawPiece(state.feetEquipment, EquipmentSlot.FEET, pose, collector, light, state);
        drawPiece(state.headEquipment, EquipmentSlot.HEAD, pose, collector, light, state);
    }

    private static boolean isInfinity(ItemStack stack) {
        return stack.getItem() instanceof InfinityArmorItem;
    }

    private void drawPiece(ItemStack stack, EquipmentSlot slot, PoseStack pose, SubmitNodeCollector collector, int light, S state) {
        if (!isInfinity(stack)) {
            return;
        }
        Stance stance = Stance.of(getParentModel());
        Shape shape = SHAPES.get(slot);
        draw(shape, 1, RenderTypes.armorCutoutNoCull(ARMOR), -1, stance, pose, collector, light, state.outlineColor);

        boolean fullSet = slot == EquipmentSlot.HEAD
                && List.of(state.chestEquipment, state.legsEquipment, state.feetEquipment).stream().allMatch(InfinityArmorLayer::isInfinity);
        if (fullSet) {
            draw(SHEEN, 2, CosmicRenderType.COSMIC.apply(SHEEN_MASK), -1, stance, pose, collector, light, 0);
        }
        draw(shape, 3, CosmicRenderType.COSMIC.apply(MASK), -1, stance, pose, collector, light, 0);

        Minecraft minecraft = Minecraft.getInstance();
        long time = minecraft.level == null ? 0L : minecraft.level.getGameTime();
        float glow = (float) Math.pow(Math.sin(time / 10.0) * 0.5 + 0.5, 6) * 0.5F;
        int glowColor = ARGB.colorFromFloat(glow, 0.84F, 1.0F, 0.95F);
        if (slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS) {
            draw(shape, 4, CosmicRenderType.GLOW.apply(EYES), glowColor, stance, pose, collector, LightTexture.FULL_BRIGHT, 0);
        }
        if (fullSet) {
            int flash = ARGB.opaque(Mth.hsvToRgb(RandomSource.create(time / 3 * 1723609L).nextFloat(), 1.0F, 1.0F));
            draw(EYE_HOLES, 4, RenderTypes.entityTranslucentEmissive(EYES), flash, stance, pose, collector, LightTexture.FULL_BRIGHT, 0);
        }
        if (slot == EquipmentSlot.CHEST && isFlying(state)) {
            draw(WINGS, 5, RenderTypes.entityCutoutNoCull(WING), -1, stance, pose, collector, light, state.outlineColor);
            draw(WINGS, 6, CosmicRenderType.COSMIC.apply(WING_MASK), -1, stance, pose, collector, light, 0);
            draw(WINGS, 7, CosmicRenderType.GLOW.apply(WING_GLOW), glowColor, stance, pose, collector, LightTexture.FULL_BRIGHT, 0);
        }
    }

    private static boolean isFlying(HumanoidRenderState state) {
        return state instanceof AvatarRenderState player && Minecraft.getInstance().level != null
                && Minecraft.getInstance().level.getEntity(player.id) instanceof Player wearer && wearer.getAbilities().flying;
    }

    /** The order number keeps the layers apart: everything with a lower one is on screen first. */
    private static void draw(Shape shape, int order, RenderType type, int argb, Stance stance, PoseStack pose, SubmitNodeCollector collector, int light,
            int outlineColor) {
        collector.order(order).submitModel(shape, stance, pose, type, light, OverlayTexture.NO_OVERLAY, argb, null, outlineColor, null);
    }
}
