package reforge.client;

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
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.item.BlockModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.Material;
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
public record CosmicItemModel(ModelRenderProperties held, List<BakedQuad> picture, Vector3fc[] outline, TextureAtlasSprite pictureSprite,
        List<BakedQuad> stars, Optional<Halo> halo, Optional<TextureAtlasSprite> haloSprite, int[] tints) implements ItemModel, SpecialModelRenderer<Float> {
    private static final RandomSource RANDOM = RandomSource.create();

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
        Float opacity = extractArgument(stack);
        state.appendModelIdentityElement(this);
        state.appendModelIdentityElement(opacity);
        if (!stars.isEmpty() || halo.filter(Halo::pulses).isPresent() || pictureSprite.contents().isAnimated()) {
            state.setAnimated();
        }
        ItemStackRenderState.LayerRenderState layer = state.newLayer();
        layer.setupSpecialModel(this, opacity);
        held.applyToLayer(layer, context);
        layer.setExtents(() -> context == ItemDisplayContext.GUI ? outlineInGui() : outline);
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

    /** How strongly the stars show. A Matter Cluster gets starrier as it fills up. */
    @Override
    public Float extractArgument(ItemStack stack) {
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
    public void submit(Float opacity, ItemDisplayContext context, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil,
            int outlineColor) {
        boolean inGui = context == ItemDisplayContext.GUI;
        if (inGui && halo.isPresent()) {
            drawSprite(haloSprite.orElseThrow(), halo.get().color(), halo.get().size() / 16.0F, 0.0F, 0, pose, collector);
            if (halo.get().pulses()) {
                float growth = (float) (RANDOM.nextGaussian() * 0.15 - 0.05) / 2.0F;
                drawSprite(pictureSprite, 0x99FFFFFF, growth, 0.3F, 1, pose, collector);
            }
        }
        // Not the game's own item sheets: those are kept back and would be drawn after the stars.
        drawModel(picture, tints, RenderTypes.entityCutoutNoCull(atlas(picture)), 2, context, pose, collector, light, overlay, outlineColor);
        if (!stars.isEmpty()) {
            RenderType type = (inGui ? CosmicRenderType.COSMIC_IN_GUI : CosmicRenderType.COSMIC).apply(atlas(stars));
            drawModel(stars, new int[] {ARGB.white(opacity)}, type, 3, context, pose, collector, light, overlay, 0);
        }
    }

    private static Identifier atlas(List<BakedQuad> quads) {
        return quads.isEmpty() ? TextureAtlas.LOCATION_ITEMS : quads.getFirst().sprite().atlasLocation();
    }

    private static void drawModel(List<BakedQuad> quads, int[] tints, RenderType type, int order, ItemDisplayContext context, PoseStack pose,
            SubmitNodeCollector collector, int light, int overlay, int outlineColor) {
        collector.order(order).submitItem(pose, context, light, overlay, outlineColor, tints, quads, type, ItemStackRenderState.FoilType.NONE);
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
        public ItemModel bake(ItemModel.BakingContext context) {
            List<BakedQuad> quads = quads(context, picture);
            return new CosmicItemModel(properties(context, base), quads, BlockModelWrapper.computeExtents(quads), properties(context, picture).particleIcon(),
                    stars.map(model -> quads(context, model)).orElse(List.of()), halo,
                    halo.map(around -> context.blockModelBaker().sprites().get(new Material(TextureAtlas.LOCATION_ITEMS, around.texture()), () -> "halo")),
                    tints.stream().mapToInt(Integer::intValue).toArray());
        }

        private static List<BakedQuad> quads(ItemModel.BakingContext context, Identifier id) {
            ResolvedModel model = context.blockModelBaker().getModel(id);
            return model.bakeTopGeometry(model.getTopTextureSlots(), context.blockModelBaker(), BlockModelRotation.IDENTITY).getAll();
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
