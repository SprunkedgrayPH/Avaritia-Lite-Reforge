package reforge;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/** So many of one ingredient make one result. */
public record CompressorRecipe(Ingredient ingredient, int count, ItemStack result) implements Recipe<SingleRecipeInput> {
    /** Players' games are only told about recipes on request. The machine's screen needs these to know what fits. */
    public static List<CompressorRecipe> onClient = List.of();

    /** All of them, on their way to a player's game. */
    public record Sync(List<CompressorRecipe> recipes) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Reforge.MOD_ID, "compressor_recipes"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Sync> CODEC = Serializer.STREAM_CODEC.apply(ByteBufCodecs.list()).map(Sync::new, Sync::recipes);

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }

    /** When a player joins, and again after every /reload. */
    static void sendToClient(ServerPlayer player, boolean joined) {
        ServerPlayNetworking.send(player, new Sync(player.serverLevel().recipeAccess().getRecipes().stream().map(RecipeHolder::value)
                .filter(CompressorRecipe.class::isInstance).map(CompressorRecipe.class::cast).toList()));
    }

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
    public RecipeSerializer<CompressorRecipe> getSerializer() {
        return Reforge.COMPRESSING_SERIALIZER.get();
    }

    @Override
    public RecipeType<CompressorRecipe> getType() {
        return Reforge.COMPRESSING.get();
    }

    /** The next three keep it out of the vanilla recipe book, which has no page for it. */
    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    public static class Serializer implements RecipeSerializer<CompressorRecipe> {
        private static final MapCodec<CompressorRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Ingredient.CODEC.fieldOf("ingredient").forGetter(CompressorRecipe::ingredient),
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
