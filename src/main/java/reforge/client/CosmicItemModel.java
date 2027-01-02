package reforge.client;

import java.util.List;
import java.util.Optional;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import reforge.MatterClusterItem;

/**
 * Draws an item in layers: a halo behind some when they are in a slot, then the normal picture, then for cosmic items
 * the starfield wherever the "stars" model is white. The item definitions (assets/avaritia/items) say which is which.
 */
public record CosmicItemModel(BakedModel base, BakedModel picture, Optional<BakedModel> stars, Optional<Halo> halo, int[] tints)
        implements ItemModel, SpecialModelRenderer<Float> {
    private static final RandomSource RANDOM = RandomSource.create();

    /** Size is in pixels past each edge of the slot. A pulsing item also has a jittering ghost of itself behind it. */
    private record Halo(ResourceLocation texture, int color, int size, boolean pulses) {
        static final Codec<Halo> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("texture").forGetter(Halo::texture),
                Codec.INT.fieldOf("color").forGetter(Halo::color),
                Codec.INT.fieldOf("size").forGetter(Halo::size),
                Codec.BOOL.optionalFieldOf("pulses", false).forGetter(Halo::pulses)).apply(instance, Halo::new));
    }

    @Override
    public void update(ItemStackRenderState state, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext context,
            @Nullable ClientLevel level, @Nullable LivingEntity holder, int seed) {
        state.newLayer().setupSpecialModel(this, extractArgument(stack), base);
    }

    /** How strongly the stars show. A Matter Cluster gets starrier as it fills up. */
    @Override
    public Float extractArgument(ItemStack stack) {
        return stack.getItem() instanceof MatterClusterItem
                ? Math.min(1.0F, MatterClusterItem.countItems(stack) / (float) MatterClusterItem.FULL_LOOK) : 1.0F;
    }

    @Override
    public void render(Float opacity, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay, boolean foil) {
        boolean inGui = context == ItemDisplayContext.GUI;
        if (inGui && halo.isPresent()) {
            TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(halo.get().texture());
            drawSprite(sprite, halo.get().color(), halo.get().size() / 16.0F, 0.0F, pose, buffers);
            if (halo.get().pulses()) {
                float growth = (float) (RANDOM.nextGaussian() * 0.15 - 0.05) / 2.0F;
                drawSprite(picture.getParticleIcon(), 0x99FFFFFF, growth, 0.3F, pose, buffers);
            }
        }
        drawModel(picture, Sheets.cutoutBlockSheet(), context, pose, buffers, light, overlay);
        if (stars.isPresent()) {
            Cosmic.prepareShader(inGui, opacity);
            drawModel(stars.get(), CosmicRenderType.COSMIC.apply(TextureAtlas.LOCATION_BLOCKS), context, pose, buffers, light, overlay);
        }
    }

    private void drawModel(BakedModel model, RenderType type, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ItemRenderer.renderItem(context, pose, buffers, light, overlay, tints, model, type, ItemStackRenderState.FoilType.NONE);
        Cosmic.finish(buffers, type);
    }

    /** Draws a flat item texture over the slot, growing it by the given share of the slot on every side. */
    private static void drawSprite(TextureAtlasSprite sprite, int argb, float growth, float depth, PoseStack pose, MultiBufferSource buffers) {
        RenderType type = RenderType.entityTranslucentEmissive(TextureAtlas.LOCATION_BLOCKS);
        VertexConsumer consumer = buffers.getBuffer(type);
        float low = -growth;
        float high = 1.0F + growth;
        Cosmic.corner(consumer, pose, low, low, depth, argb, sprite.getU0(), sprite.getV1());
        Cosmic.corner(consumer, pose, high, low, depth, argb, sprite.getU1(), sprite.getV1());
        Cosmic.corner(consumer, pose, high, high, depth, argb, sprite.getU1(), sprite.getV0());
        Cosmic.corner(consumer, pose, low, high, depth, argb, sprite.getU0(), sprite.getV0());
        Cosmic.finish(buffers, type);
    }

    /** As written in the item definition. The base model says how the item is held. */
    record Unbaked(ResourceLocation base, ResourceLocation picture, Optional<ResourceLocation> stars, Optional<Halo> halo, List<Integer> tints)
            implements ItemModel.Unbaked {
        static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("base").forGetter(Unbaked::base),
                ResourceLocation.CODEC.fieldOf("picture").forGetter(Unbaked::picture),
                ResourceLocation.CODEC.optionalFieldOf("stars").forGetter(Unbaked::stars),
                Halo.CODEC.optionalFieldOf("halo").forGetter(Unbaked::halo),
                Codec.INT.listOf().optionalFieldOf("tints", List.of()).forGetter(Unbaked::tints)).apply(instance, Unbaked::new));

        @Override
        public void resolveDependencies(Resolver resolver) {
            resolver.resolve(base);
            resolver.resolve(picture);
            stars.ifPresent(resolver::resolve);
        }

        @Override
        public ItemModel bake(ItemModel.BakingContext context) {
            return new CosmicItemModel(context.bake(base), context.bake(picture), stars.map(context::bake), halo,
                    tints.stream().mapToInt(Integer::intValue).toArray());
        }

        @Override
        public MapCodec<Unbaked> type() {
            return CODEC;
        }
    }
}
