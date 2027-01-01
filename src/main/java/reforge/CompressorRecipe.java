package reforge;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/** So many of one ingredient make one result. */
public record CompressorRecipe(Ingredient ingredient, int count, ItemStack result) implements Recipe<SingleRecipeInput> {
    private static CompressorRecipe forCurrentGrind(Ingredient ingredient, int count, Optional<Integer> liteCount, ItemStack result) {
        return new CompressorRecipe(ingredient, Grind.current() == Grind.LITE ? liteCount.orElse(count) : count, result);
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredient.test(input.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Reforge.COMPRESSING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return Reforge.COMPRESSING.get();
    }

    /** Keeps it out of the vanilla recipe book, which has no page for it. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    public static class Serializer implements RecipeSerializer<CompressorRecipe> {
        private static final MapCodec<CompressorRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(CompressorRecipe::ingredient),
                Codec.INT.fieldOf("count").forGetter(CompressorRecipe::count),
                Codec.INT.optionalFieldOf("lite_count").forGetter(recipe -> Optional.empty()),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(CompressorRecipe::result)).apply(instance, CompressorRecipe::forCurrentGrind));
        private static final StreamCodec<RegistryFriendlyByteBuf, CompressorRecipe> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, CompressorRecipe::ingredient,
                ByteBufCodecs.VAR_INT, CompressorRecipe::count,
                ItemStack.STREAM_CODEC, CompressorRecipe::result,
                CompressorRecipe::new);

        @Override
        public MapCodec<CompressorRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CompressorRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
