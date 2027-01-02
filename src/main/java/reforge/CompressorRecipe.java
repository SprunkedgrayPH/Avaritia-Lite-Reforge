package reforge;

import net.minecraftforge.registries.ForgeRegistryEntry;
import com.google.gson.JsonObject;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;

/** So many of one ingredient make one result. */
public class CompressorRecipe implements Recipe<Container> {
    private final ResourceLocation id;
    private final Ingredient ingredient;
    private final int count;
    private final ItemStack result;

    public CompressorRecipe(ResourceLocation id, Ingredient ingredient, int count, ItemStack result) {
        this.id = id;
        this.ingredient = ingredient;
        this.count = count;
        this.result = result;
    }

    public ResourceLocation id() {
        return id;
    }

    public Ingredient ingredient() {
        return ingredient;
    }

    public int count() {
        return count;
    }

    public ItemStack result() {
        return result;
    }

    @Override
    public boolean matches(Container container, Level level) {
        return ingredient.test(container.getItem(0));
    }

    @Override
    public ItemStack assemble(Container container) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem() {
        return result;
    }

    @Override
    public ResourceLocation getId() {
        return id;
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

    public static class Serializer extends ForgeRegistryEntry<RecipeSerializer<?>> implements RecipeSerializer<CompressorRecipe> {
        @Override
        public CompressorRecipe fromJson(ResourceLocation id, JsonObject json) {
            int count = GsonHelper.getAsInt(json, "count");
            if (Grind.current() == Grind.LITE) {
                count = GsonHelper.getAsInt(json, "lite_count", count);
            }
            return new CompressorRecipe(id, Ingredient.fromJson(json.get("ingredient")), count,
                    ShapedRecipe.itemFromJson(GsonHelper.getAsJsonObject(json, "result")));
        }

        @Override
        public CompressorRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            return new CompressorRecipe(id, Ingredient.fromNetwork(buffer), buffer.readVarInt(), buffer.readItem());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, CompressorRecipe recipe) {
            recipe.ingredient.toNetwork(buffer);
            buffer.writeVarInt(recipe.count);
            buffer.writeItem(recipe.result);
        }
    }
}
