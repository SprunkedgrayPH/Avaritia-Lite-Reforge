package reforge;

import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/** So many of one ingredient make one result. */
@EventBusSubscriber(modid = Reforge.MOD_ID)
public record CompressorRecipe(Ingredient ingredient, int count, ItemStackTemplate result) implements Recipe<SingleRecipeInput> {
    private static final MapCodec<CompressorRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC.fieldOf("ingredient").forGetter(CompressorRecipe::ingredient),
            Codec.INT.fieldOf("count").forGetter(CompressorRecipe::count),
            Codec.INT.optionalFieldOf("lite_count").forGetter(recipe -> Optional.empty()),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(CompressorRecipe::result)).apply(instance, CompressorRecipe::forCurrentGrind));
    private static final StreamCodec<RegistryFriendlyByteBuf, CompressorRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, CompressorRecipe::ingredient,
            ByteBufCodecs.VAR_INT, CompressorRecipe::count,
            ItemStackTemplate.STREAM_CODEC, CompressorRecipe::result,
            CompressorRecipe::new);
    public static final RecipeSerializer<CompressorRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

    /** Players' games are only told about recipes on request. The machine's screen needs these to know what fits. */
    public static List<CompressorRecipe> onClient = List.of();

    @SubscribeEvent
    public static void sendToClients(OnDatapackSyncEvent event) {
        event.sendRecipes(Reforge.COMPRESSING.get());
    }

    private static CompressorRecipe forCurrentGrind(Ingredient ingredient, int count, Optional<Integer> liteCount, ItemStackTemplate result) {
        return new CompressorRecipe(ingredient, Grind.current() == Grind.LITE ? liteCount.orElse(count) : count, result);
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredient.test(input.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input) {
        return result.create();
    }

    @Override
    public RecipeSerializer<CompressorRecipe> getSerializer() {
        return Reforge.COMPRESSING_SERIALIZER.get();
    }

    @Override
    public RecipeType<CompressorRecipe> getType() {
        return Reforge.COMPRESSING.get();
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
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
}
