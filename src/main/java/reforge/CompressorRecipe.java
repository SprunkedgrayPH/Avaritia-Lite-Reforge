package reforge;

import net.minecraftforge.registries.ForgeRegistryEntry;
import com.google.gson.JsonObject;

import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.JSONUtils;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.IRecipeSerializer;
import net.minecraft.item.crafting.IRecipeType;
import net.minecraft.item.crafting.ShapedRecipe;
import net.minecraft.world.World;

/** So many of one ingredient make one result. */
public class CompressorRecipe implements IRecipe<IInventory> {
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
    public boolean matches(IInventory container, World level) {
        return ingredient.test(container.getItem(0));
    }

    @Override
    public ItemStack assemble(IInventory container) {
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
    public IRecipeSerializer<?> getSerializer() {
        return Reforge.COMPRESSING_SERIALIZER.get();
    }

    @Override
    public IRecipeType<?> getType() {
        return Reforge.COMPRESSING.get();
    }

    /** Keeps it out of the vanilla recipe book, which has no page for it. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    public static class Serializer extends ForgeRegistryEntry<IRecipeSerializer<?>> implements IRecipeSerializer<CompressorRecipe> {
        @Override
        public CompressorRecipe fromJson(ResourceLocation id, JsonObject json) {
            int count = JSONUtils.getAsInt(json, "count");
            if (Grind.current() == Grind.LITE) {
                count = JSONUtils.getAsInt(json, "lite_count", count);
            }
            return new CompressorRecipe(id, Ingredient.fromJson(json.get("ingredient")), count,
                    ShapedRecipe.itemFromJson(JSONUtils.getAsJsonObject(json, "result")));
        }

        @Override
        public CompressorRecipe fromNetwork(ResourceLocation id, PacketBuffer buffer) {
            return new CompressorRecipe(id, Ingredient.fromNetwork(buffer), buffer.readVarInt(), buffer.readItem());
        }

        @Override
        public void toNetwork(PacketBuffer buffer, CompressorRecipe recipe) {
            recipe.ingredient.toNetwork(buffer);
            buffer.writeVarInt(recipe.count);
            buffer.writeItem(recipe.result);
        }
    }
}
