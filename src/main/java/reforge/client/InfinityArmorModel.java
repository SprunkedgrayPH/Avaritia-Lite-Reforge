package reforge.client;

import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.lwjgl.opengl.GL11;
import reforge.InfinityArmorItem;
import reforge.Reforge;

/** Infinity armor on the body: stars, pulsing gems, wings in flight, and a starry sheen with flashing eyes for a full set. */
public class InfinityArmorModel extends HumanoidModel<LivingEntity> {
    private static final InfinityArmorModel ARMOR = new InfinityArmorModel(1.0F, 0);
    private static final InfinityArmorModel LEGGINGS = new InfinityArmorModel(0.5F, 32);
    private static final InfinityArmorModel SHEEN = new InfinityArmorModel(0.0F, 0);
    private static final ModelPart WINGS = wings();

    public static final ResourceLocation TEXTURE = texture("infinity_armor");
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

    public static InfinityArmorModel of(LivingEntity wearer, EquipmentSlot slot) {
        InfinityArmorModel model = slot == EquipmentSlot.LEGS ? LEGGINGS : ARMOR;
        model.wearer = wearer;
        model.slot = slot;
        return model;
    }

    private static ResourceLocation texture(String name) {
        return new ResourceLocation(Reforge.MOD_ID, "textures/models/armor/" + name + ".png");
    }

    private static ModelPart wings() {
        ModelPart wings = new ModelPart(new Model()).setTexSize(64, 64);
        wings.addChild(wing(-1.5F, (float) Math.PI * 0.4F, true));
        wings.addChild(wing(1.5F, (float) Math.PI * -0.4F, false));
        return wings;
    }

    private static ModelPart wing(float x, float angle, boolean mirror) {
        ModelPart wing = new ModelPart(new Model()).setTexSize(64, 64);
        wing.mirror = mirror;
        wing.addBox(0.0F, -11.6F, 0.0F, 0, 32, 32);
        wing.setPos(x, 0.0F, 2.0F);
        wing.yRot = angle;
        return wing;
    }

    @Override
    public void render(LivingEntity entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch, float scale) {
        super.render(entity, limbSwing, limbSwingAmount, age, headYaw, headPitch, scale);

        boolean fullSet = slot == EquipmentSlot.HEAD && InfinityArmorItem.hasFullSet(wearer);
        if (fullSet) {
            copyPropertiesTo(SHEEN);
            SHEEN.swimAmount = swimAmount;
            SHEEN.setAllVisible(true);
            bind(SHEEN_MASK);
            Layers.stars(false, 1.0F, () -> SHEEN.renderParts(entity, limbSwing, limbSwingAmount, age, headYaw, headPitch, scale));
        }
        bind(MASK);
        Layers.stars(false, 1.0F, () -> renderParts(entity, limbSwing, limbSwingAmount, age, headYaw, headPitch, scale));

        long time = wearer.level.getGameTime();
        float glow = (float) Math.pow(Math.sin(time / 10.0) * 0.5 + 0.5, 6) * 0.5F;
        if (slot == EquipmentSlot.CHEST || slot == EquipmentSlot.LEGS) {
            bind(EYES);
            Layers.glow(() -> {
                GL11.glColor4f(0.84F, 1.0F, 0.95F, glow);
                renderParts(entity, limbSwing, limbSwingAmount, age, headYaw, headPitch, scale);
            });
        }
        if (fullSet) {
            int color = Mth.hsvToRgb(new Random(time / 3 * 1723609L).nextFloat(), 1.0F, 1.0F);
            bind(EYES);
            Layers.bright(() -> {
                GL11.glColor4f((color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F, 1.0F);
                GL11.glPushMatrix();
                if (entity.isVisuallySneaking()) {
                    // Where the game draws the rest of a sneaking body.
                    GL11.glTranslatef(0.0F, 0.2F, 0.0F);
                }
                hat.render(scale);
                GL11.glPopMatrix();
            });
        }
        if (slot == EquipmentSlot.CHEST && wearer instanceof Player && ((Player) wearer).abilities.flying) {
            WINGS.copyFrom(body);
            bind(WING);
            Layers.bothSides(() -> WINGS.render(scale));
            bind(WING_MASK);
            Layers.stars(false, 1.0F, () -> WINGS.render(scale));
            bind(WING_GLOW);
            Layers.glow(() -> {
                GL11.glColor4f(0.84F, 1.0F, 0.95F, glow);
                WINGS.render(scale);
            });
        }
    }

    private void renderParts(LivingEntity entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch, float scale) {
        super.render(entity, limbSwing, limbSwingAmount, age, headYaw, headPitch, scale);
    }

    private static void bind(ResourceLocation texture) {
        Minecraft.getInstance().getTextureManager().bind(texture);
    }
}
