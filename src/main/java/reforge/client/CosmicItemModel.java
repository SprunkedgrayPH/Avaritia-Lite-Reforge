package reforge.client;

import net.minecraft.client.resources.model.geometry.ItemQuads;
import java.util.function.Function;
import org.joml.Matrix4fc;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import reforge.MatterClusterItem;

/**
 * Draws an item in layers: a halo behind some when they are in a slot, then the normal picture, then for cosmic items
 * the starfield wherever the "stars" model is white. The item definitions (assets/avaritia/items) say which is which.
 */
public record CosmicItemModel(ModelRenderProperties held, ItemQuads picture, Vector3fc[] outline, TextureAtlasSprite pictureSprite,
        ItemQuads stars, ItemQuads starsInGui, Optional<Halo> halo, Optional<TextureAtlasSprite> haloSprite, int[] tints) implements ItemModel, SpecialModelRenderer<CosmicItemModel.Look> {
    private static final RandomSource RANDOM = RandomSource.create();

    /** What one particular item adds: how strongly its stars show, and whether it is in a slot. */
    record Look(float opacity, boolean inGui) {
    }

    /** Size is in pixels past each edge of the slot. A pulsing item also has a jittering ghost of itself behind it. */
    private record Halo(Identifier texture, int color, int size, boolean pulses) {
        static final Codec<Halo> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("texture").forGetter(Halo::texture),
                Codec.INT.fieldOf("color").forGetter(Halo::color),
                Codec.INT.fieldOf("size").forGetter(Halo::size),
                Codec.BOOL.optionalFieldOf("pulses", false).forGetter(Halo::pulses)).apply(instance, Halo::new));
    }

    @Override
    public void update(ItemStackRenderState state, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext context,
            @Nullable ClientLevel level, @Nullable ItemOwner holder, int seed) {
        Look look = new Look(opacity(stack), context == ItemDisplayContext.GUI);
        state.appendModelIdentityElement(this);
        state.appendModelIdentityElement(look);
        if (!stars.isEmpty() || halo.filter(Halo::pulses).isPresent() || pictureSprite.contents().isAnimated()) {
            state.setAnimated();
        }
        ItemStackRenderState.LayerRenderState layer = state.newLayer();
        layer.setupSpecialModel(this, look);
        held.applyToLayer(layer, context);
        layer.setExtents(() -> look.inGui() ? outlineInGui() : outline);
    }

    /** The game looks these up for every slot in every frame. Comparing all corners of a model would be slow, and each is made once. */
    @Override
    public boolean equals(Object other) {
        return this == other;
    }

    @Override
    public int hashCode() {
        return System.identityHashCode(this);
    }

    @Override
    public Look extractArgument(ItemStack stack) {
        return new Look(opacity(stack), false);
    }

    /** A Matter Cluster gets starrier as it fills up. */
    private static float opacity(ItemStack stack) {
        return stack.getItem() instanceof MatterClusterItem
                ? Math.min(1.0F, MatterClusterItem.countItems(stack) / (float) MatterClusterItem.FULL_LOOK) : 1.0F;
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        List.of(outline).forEach(output);
    }

    /** The game only leaves room for a halo around a slot if it is told how far that goes. */
    private Vector3fc[] outlineInGui() {
        float growth = halo.map(around -> around.size() / 16.0F).orElse(0.0F);
        return new Vector3fc[] {new Vector3f(-growth, -growth, 0.5F), new Vector3f(1.0F + growth, 1.0F + growth, 0.5F)};
    }

    /** The order numbers keep the layers apart, because the game sorts everything else its own way. */
    @Override
    public void submit(Look look, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outlineColor) {
        if (look.inGui() && halo.isPresent()) {
            drawSprite(haloSprite.orElseThrow(), halo.get().color(), halo.get().size() / 16.0F, 0.0F, 0, pose, collector);
            if (halo.get().pulses()) {
                float growth = (float) (RANDOM.nextGaussian() * 0.15 - 0.05) / 2.0F;
                drawSprite(pictureSprite, 0x99FFFFFF, growth, 0.3F, 1, pose, collector);
            }
        }
        drawModel(picture, tints, 2, pose, collector, light, overlay, outlineColor);
        if (!stars.isEmpty()) {
            drawModel(look.inGui() ? starsInGui : stars, new int[] {ARGB.white(look.opacity())}, 3, pose, collector, light, overlay, 0);
        }
    }

    private static void drawModel(ItemQuads quads, int[] tints, int order, PoseStack pose, SubmitNodeCollector collector,
            int light, int overlay, int outlineColor) {
        collector.order(order).submitItem(pose, ItemDisplayContext.NONE, light, overlay, outlineColor, tints, quads, ItemStackRenderState.FoilType.NONE);
    }

    /** Draws a flat item texture over the slot, growing it by the given share of the slot on every side. */
    private static void drawSprite(TextureAtlasSprite sprite, int argb, float growth, float depth, int order, PoseStack pose, SubmitNodeCollector collector) {
        float low = -growth;
        float high = 1.0F + growth;
        collector.order(order).submitCustomGeometry(pose, RenderTypes.entityTranslucentEmissive(sprite.atlasLocation()), (corner, consumer) -> {
            Cosmic.corner(consumer, corner, low, low, depth, argb, sprite.getU0(), sprite.getV1());
            Cosmic.corner(consumer, corner, high, low, depth, argb, sprite.getU1(), sprite.getV1());
            Cosmic.corner(consumer, corner, high, high, depth, argb, sprite.getU1(), sprite.getV0());
            Cosmic.corner(consumer, corner, low, high, depth, argb, sprite.getU0(), sprite.getV0());
        });
    }

    /** As written in the item definition. The base model says how the item is held. */
    record Unbaked(Identifier base, Identifier picture, Optional<Identifier> stars, Optional<Halo> halo, List<Integer> tints)
            implements ItemModel.Unbaked {
        static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Identifier.CODEC.fieldOf("base").forGetter(Unbaked::base),
                Identifier.CODEC.fieldOf("picture").forGetter(Unbaked::picture),
                Identifier.CODEC.optionalFieldOf("stars").forGetter(Unbaked::stars),
                Halo.CODEC.optionalFieldOf("halo").forGetter(Unbaked::halo),
                Codec.INT.listOf().optionalFieldOf("tints", List.of()).forGetter(Unbaked::tints)).apply(instance, Unbaked::new));

        @Override
        public void resolveDependencies(Resolver resolver) {
            resolver.markDependency(base);
            resolver.markDependency(picture);
            stars.ifPresent(resolver::markDependency);
        }

        @Override
        public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transformation) {
            List<BakedQuad> quads = quads(context, picture);
            List<BakedQuad> mask = stars.map(model -> quads(context, model)).orElse(List.of());
            // Not the game's own item sheets: those are kept back and would be drawn after the stars.
            return new CosmicItemModel(properties(context, base), drawnWith(RenderTypes::entityCutout, quads), CuboidItemModelWrapper.computeExtents(quads), properties(context, picture).particleMaterial().sprite(),
                    drawnWith(CosmicRenderType.COSMIC, mask), drawnWith(CosmicRenderType.COSMIC_IN_GUI, mask), halo,
                    halo.map(around -> context.blockModelBaker().materials().get(new Material(around.texture()), () -> "halo").sprite()),
                    tints.stream().mapToInt(Integer::intValue).toArray());
        }

        private static List<BakedQuad> quads(ItemModel.BakingContext context, Identifier id) {
            ResolvedModel model = context.blockModelBaker().getModel(id);
            return model.bakeTopGeometry(model.getTopTextureSlots(), context.blockModelBaker(), BlockModelRotation.IDENTITY).getAll();
        }

        private static ItemQuads drawnWith(Function<Identifier, RenderType> type, List<BakedQuad> quads) {
            List<BakedQuad> drawn = quads.stream().map(quad -> {
                BakedQuad.MaterialInfo look = quad.materialInfo();
                return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
                        quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(), quad.direction(),
                        new BakedQuad.MaterialInfo(look.sprite(), look.layer(), type.apply(look.sprite().atlasLocation()), look.itemGlintRenderType(),
                                look.itemGlintSpecialRenderType(), look.tintIndex(), look.shadeDirectionOverride(), look.lightEmission(), look.ambientOcclusion()), quad.bakedNormals(), quad.bakedColors());
            }).toList();
            // Listed as solid even if it is not: see CosmicRenderType.
            return new ItemQuads(drawn, drawn, List.of());
        }

        private static ModelRenderProperties properties(ItemModel.BakingContext context, Identifier id) {
            ResolvedModel model = context.blockModelBaker().getModel(id);
            return ModelRenderProperties.fromResolvedModel(context.blockModelBaker(), model, model.getTopTextureSlots());
        }

        @Override
        public MapCodec<Unbaked> type() {
            return CODEC;
        }
    }
}
