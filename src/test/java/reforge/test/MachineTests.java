package reforge.test;

import java.util.stream.Collectors;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import io.netty.buffer.Unpooled;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.TickableBlockEntity;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.fml.RegistryObject;
import reforge.CompressorBlockEntity;
import reforge.CompressorRecipe;
import reforge.Grind;
import reforge.Reforge;

public class MachineTests {
    private static final BlockPos CENTER = new BlockPos(8, 4, 8);
    private static final int OUTPUT = 0;
    private static final int INPUT = 1;

    private static BlockEntity place(TestHelper helper, Block block) {
        helper.setBlock(CENTER, block);
        return helper.getBlockEntity(CENTER);
    }

    /** What a hopper sees. */
    private static IItemHandler automation(BlockEntity machine) {
        return machine.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY).orElseThrow(AssertionError::new);
    }

    /** Runs the machine now instead of waiting for real ticks. */
    private static void run(BlockEntity machine, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            ((TickableBlockEntity) machine).tick();
        }
    }

    /** Puts blocks in a stack at a time, like a hopper, and lets the machine swallow them. */
    private static void feed(BlockEntity compressor, ItemStack block, int amount) {
        for (int left = amount; left > 0; left -= 64) {
            ItemStack rest = automation(compressor).insertItem(INPUT, ItemHandlerHelper.copyStackWithSize(block, Math.min(left, 64)), false);
            if (!rest.isEmpty()) {
                throw new AssertionError("compressor refused " + rest);
            }
            run(compressor, 1);
        }
    }

    @GameTest
    public static void collectorMakesPilesUntilFull(TestHelper helper) {
        BlockEntity collector = place(helper, Reforge.NEUTRON_COLLECTOR.get());
        IItemHandler slots = automation(collector);
        int ticksPerPile = Grind.current().ticksPerPile;
        run(collector, ticksPerPile - 1);
        Check.that(slots.getStackInSlot(OUTPUT).isEmpty(), "made a pile too early");
        run(collector, 1);
        Check.that(slots.getStackInSlot(OUTPUT).getItem() == Reforge.NEUTRON_PILE.get(), "made no pile");
        run(collector, ticksPerPile * 70);
        Check.that(slots.getStackInSlot(OUTPUT).getCount() == 64, "did not stop at a full stack");
        helper.succeed();
    }

    @GameTest
    public static void compressorMakesEverySingularity(TestHelper helper) {
        List<CompressorRecipe> recipes = helper.getLevel().getRecipeManager().getAllRecipesFor(Reforge.COMPRESSING.get());
        Check.that(recipes.size() == Reforge.SINGULARITIES.size(), recipes.size() + " recipes");
        for (CompressorRecipe recipe : recipes) {
            helper.setBlock(CENTER, Blocks.AIR);
            BlockEntity compressor = place(helper, Reforge.COMPRESSOR.get());
            IItemHandler slots = automation(compressor);
            ItemStack input = recipe.ingredient().getItems()[0];
            feed(compressor, input, recipe.count() - 1);
            Check.that(slots.getStackInSlot(OUTPUT).isEmpty(), recipe.id() + " finished early");
            feed(compressor, input, 1);
            Check.that(slots.getStackInSlot(OUTPUT).getItem() == recipe.result().getItem(), recipe.id() + " did not finish");
        }
        helper.succeed();
    }

    @GameTest
    public static void compressorKeepsToOneMaterialAndLosesNothing(TestHelper helper) {
        BlockEntity compressor = place(helper, Reforge.COMPRESSOR.get());
        IItemHandler slots = automation(compressor);
        Check.that(!(slots.insertItem(INPUT, new ItemStack(Items.DIRT), false).isEmpty()), "took dirt");
        Check.that(!(slots.insertItem(OUTPUT, new ItemStack(Items.IRON_BLOCK), false).isEmpty()), "filled the output");
        slots.insertItem(INPUT, new ItemStack(Items.IRON_BLOCK, 40), false);
        Check.that(slots.extractItem(INPUT, 1, false).isEmpty(), "a hopper can steal the input");
        run(compressor, 1);
        Check.that(!(slots.insertItem(INPUT, new ItemStack(Items.GOLD_BLOCK), false).isEmpty()), "mixed materials");

        CompressorBlockEntity reloaded = new CompressorBlockEntity();
        reloaded.load(compressor.getBlockState(), compressor.save(new CompoundTag()));
        reloaded.setLevelAndPosition(helper.getLevel(), compressor.getBlockPos());
        int needed = ironBlocksNeeded(helper);
        feed(reloaded, new ItemStack(Items.IRON_BLOCK), needed - 40);
        Check.that(automation(reloaded).getStackInSlot(OUTPUT).getItem() == Reforge.SINGULARITIES.get("iron").get(), "progress was lost on save");

        helper.setBlock(CENTER, Blocks.AIR);
        helper.assertItemEntityCountIs(Items.IRON_BLOCK, CENTER, 3.0, 40);
        helper.succeed();
    }

    /** In whichever mode is configured, the numbers match that mode. */
    @GameTest
    public static void costsFollowTheGrindSetting(TestHelper helper) {
        boolean original = Grind.current() == Grind.ORIGINAL;
        int iron = ironBlocksNeeded(helper);
        Check.that(iron == (original ? 400 : 64), "iron singularity takes " + iron);
        Recipe<?> collector = helper.getLevel().getRecipeManager().getRecipes().stream()
                .filter(recipe -> recipe.getId().getNamespace().equals(Reforge.MOD_ID) && recipe instanceof ShapedRecipe
                        && recipe.getResultItem().getItem() == Reforge.NEUTRON_COLLECTOR.get().asItem()).reduce((first, second) -> {
                            throw new AssertionError("both modes' recipes are loaded");
                        }).orElseThrow(AssertionError::new);
        int width = ((ShapedRecipe) collector).getWidth();
        Check.that(width == (original ? 9 : 5), "collector recipe is " + width + " wide");
        helper.succeed();
    }

    private static int ironBlocksNeeded(TestHelper helper) {
        return helper.getLevel().getRecipeManager().getAllRecipesFor(Reforge.COMPRESSING.get()).stream()
                .filter(recipe -> recipe.ingredient().test(new ItemStack(Items.IRON_BLOCK))).findFirst().orElseThrow(AssertionError::new).count();
    }

    @GameTest
    public static void compressorRecipeReachesClients(TestHelper helper) {
        CompressorRecipe recipe = helper.getLevel().getRecipeManager().getAllRecipesFor(Reforge.COMPRESSING.get()).get(0);
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        Reforge.COMPRESSING_SERIALIZER.get().toNetwork(buffer, recipe);
        CompressorRecipe received = Reforge.COMPRESSING_SERIALIZER.get().fromNetwork(recipe.id(), buffer);
        Check.that(received.count() == recipe.count() && ItemStack.matches(received.result(), recipe.result())
                && received.ingredient().test(recipe.ingredient().getItems()[0]) && buffer.readableBytes() == 0, "recipe changed on the way");
        helper.succeed();
    }

    /** Starting from vanilla items, every item of ours can be made, and nothing needs itself. */
    @GameTest
    public static void everythingCanBeMadeInSurvival(TestHelper helper) {
        List<Recipe<?>> recipes = helper.getLevel().getRecipeManager().getRecipes().stream()
                .filter(recipe -> recipe.getId().getNamespace().equals(Reforge.MOD_ID)).collect(Collectors.toList());
        Set<Item> obtainable = new HashSet<>();
        boolean foundMore = true;
        while (foundMore) {
            foundMore = false;
            for (Recipe<?> recipe : recipes) {
                Stream<Ingredient> ingredients = recipe instanceof CompressorRecipe
                        ? Stream.of(((CompressorRecipe) recipe).ingredient()) : recipe.getIngredients().stream().filter(ingredient -> !ingredient.isEmpty());
                boolean compressorMissing = recipe instanceof CompressorRecipe && !obtainable.contains(Reforge.COMPRESSOR.get().asItem());
                if (!compressorMissing && ingredients.allMatch(ingredient -> Stream.of(ingredient.getItems())
                        .anyMatch(stack -> isVanilla(stack.getItem()) || obtainable.contains(stack.getItem())))) {
                    foundMore |= obtainable.add(recipe.getResultItem().getItem());
                }
            }
            if (obtainable.contains(Reforge.NEUTRON_COLLECTOR.get().asItem())) {
                foundMore |= obtainable.add(Reforge.NEUTRON_PILE.get());
            }
        }
        for (RegistryObject<Item> item : Reforge.ITEMS.getEntries()) {
            Check.that(item == Reforge.MATTER_CLUSTER || obtainable.contains(item.get()), item.getId() + " cannot be made");
        }
        helper.succeed();
    }

    private static boolean isVanilla(Item item) {
        return ForgeRegistries.ITEMS.getKey(item).getNamespace().equals("minecraft");
    }
}
