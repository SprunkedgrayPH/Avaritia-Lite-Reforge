package reforge.test;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import reforge.CompressorBlockEntity;
import reforge.CompressorRecipe;
import reforge.Grind;
import reforge.MachineBlockEntity;
import reforge.Reforge;
import reforge.Registered;

public class MachineTests {
    private static final BlockPos CENTER = new BlockPos(8, 4, 8);
    private static final int OUTPUT = 0;
    private static final int INPUT = 1;

    private static BlockEntity place(GameTestHelper helper, Block block) {
        helper.setBlock(CENTER, block);
        return helper.getBlockEntity(CENTER);
    }

    /** What a hopper sees. */
    private static Automation automation(BlockEntity machine) {
        return new Automation((MachineBlockEntity) machine);
    }

    /** Runs the machine now instead of waiting for real ticks. */
    @SuppressWarnings("unchecked")
    private static void run(BlockEntity machine, int ticks) {
        BlockEntityTicker<BlockEntity> ticker = ((EntityBlock) machine.getBlockState().getBlock())
                .getTicker(machine.getLevel(), machine.getBlockState(), (BlockEntityType<BlockEntity>) machine.getType());
        for (int tick = 0; tick < ticks; tick++) {
            ticker.tick(machine.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
        }
    }

    /** Puts blocks in a stack at a time, like a hopper, and lets the machine swallow them. */
    private static void feed(BlockEntity compressor, ItemStack block, int amount) {
        for (int left = amount; left > 0; left -= 64) {
            ItemStack rest = automation(compressor).insert(block.copyWithCount(Math.min(left, 64)));
            if (!rest.isEmpty()) {
                throw new AssertionError("compressor refused " + rest);
            }
            run(compressor, 1);
        }
    }

    @SuppressWarnings("unchecked")
    static <R extends Recipe<?>> List<RecipeHolder<R>> recipes(GameTestHelper helper, RecipeType<R> type) {
        return helper.getLevel().recipeAccess().getRecipes().stream().filter(recipe -> recipe.value().getType() == type).map(recipe -> (RecipeHolder<R>) recipe).toList();
    }

    @GameTest(template = "avaritia:empty")
    public static void collectorMakesPilesUntilFull(GameTestHelper helper) {
        BlockEntity collector = place(helper, Reforge.NEUTRON_COLLECTOR.get());
        Automation slots = automation(collector);
        int ticksPerPile = Grind.current().ticksPerPile;
        run(collector, ticksPerPile - 1);
        helper.assertTrue(slots.getStackInSlot(OUTPUT).isEmpty(), "made a pile too early");
        run(collector, 1);
        helper.assertTrue(slots.getStackInSlot(OUTPUT).is(Reforge.NEUTRON_PILE.get()), "made no pile");
        run(collector, ticksPerPile * 70);
        helper.assertTrue(slots.getStackInSlot(OUTPUT).getCount() == 64, "did not stop at a full stack");
        helper.succeed();
    }

    @GameTest(template = "avaritia:empty")
    public static void compressorMakesEverySingularity(GameTestHelper helper) {
        Collection<RecipeHolder<CompressorRecipe>> recipes = recipes(helper, Reforge.COMPRESSING.get());
        helper.assertTrue(recipes.size() == Reforge.SINGULARITIES.size(), recipes.size() + " recipes");
        for (RecipeHolder<CompressorRecipe> holder : recipes) {
            CompressorRecipe recipe = holder.value();
            helper.setBlock(CENTER, Blocks.AIR);
            BlockEntity compressor = place(helper, Reforge.COMPRESSOR.get());
            Automation slots = automation(compressor);
            ItemStack input = new ItemStack(recipe.ingredient().items().findFirst().orElseThrow());
            feed(compressor, input, recipe.count() - 1);
            helper.assertTrue(slots.getStackInSlot(OUTPUT).isEmpty(), holder.id() + " finished early");
            feed(compressor, input, 1);
            helper.assertTrue(slots.getStackInSlot(OUTPUT).is(recipe.result().getItem()), holder.id() + " did not finish");
        }
        helper.succeed();
    }

    @GameTest(template = "avaritia:empty")
    public static void compressorKeepsToOneMaterialAndLosesNothing(GameTestHelper helper) {
        BlockEntity compressor = place(helper, Reforge.COMPRESSOR.get());
        Automation slots = automation(compressor);
        helper.assertFalse(slots.insert(new ItemStack(Items.DIRT)).isEmpty(), "took dirt");
        slots.insert(new ItemStack(Items.IRON_BLOCK, 40));
        helper.assertTrue(slots.getStackInSlot(OUTPUT).isEmpty(), "filled the output");
        helper.assertTrue(slots.mayTake(OUTPUT) && !slots.mayTake(INPUT), "a hopper can steal the input");
        run(compressor, 1);
        helper.assertFalse(slots.insert(new ItemStack(Items.GOLD_BLOCK)).isEmpty(), "mixed materials");

        CompressorBlockEntity reloaded = new CompressorBlockEntity(compressor.getBlockPos(), compressor.getBlockState());
        reloaded.loadWithComponents(compressor.saveWithoutMetadata(helper.getLevel().registryAccess()), helper.getLevel().registryAccess());
        reloaded.setLevel(helper.getLevel());
        int needed = ironBlocksNeeded(helper);
        feed(reloaded, new ItemStack(Items.IRON_BLOCK), needed - 40);
        helper.assertTrue(automation(reloaded).getStackInSlot(OUTPUT).is(Reforge.SINGULARITIES.get("iron").get()), "progress was lost on save");

        helper.setBlock(CENTER, Blocks.AIR);
        helper.assertItemEntityCountIs(Items.IRON_BLOCK, CENTER, 3.0, 40);
        helper.succeed();
    }

    /** In whichever mode is configured, the numbers match that mode. */
    @GameTest(template = "avaritia:empty")
    public static void costsFollowTheGrindSetting(GameTestHelper helper) {
        boolean original = Grind.current() == Grind.ORIGINAL;
        int iron = ironBlocksNeeded(helper);
        helper.assertTrue(iron == (original ? 400 : 64), "iron singularity takes " + iron);
        Recipe<?> collector = helper.getLevel().recipeAccess().getRecipes().stream()
                .filter(recipe -> recipe.id().location().getNamespace().equals(Reforge.MOD_ID)).map(RecipeHolder::value)
                .filter(recipe -> recipe instanceof ShapedRecipe && resultOf(helper, recipe).is(Reforge.NEUTRON_COLLECTOR.get().asItem()))
                .reduce((first, second) -> {
                    throw new AssertionError("both modes' recipes are loaded");
                }).orElseThrow();
        int width = ((ShapedRecipe) collector).getWidth();
        helper.assertTrue(width == (original ? 9 : 5), "collector recipe is " + width + " wide");
        helper.succeed();
    }

    private static int ironBlocksNeeded(GameTestHelper helper) {
        return recipes(helper, Reforge.COMPRESSING.get()).stream()
                .map(RecipeHolder::value).filter(recipe -> recipe.ingredient().test(new ItemStack(Items.IRON_BLOCK))).findFirst().orElseThrow().count();
    }

    @GameTest(template = "avaritia:empty")
    public static void compressorRecipeReachesClients(GameTestHelper helper) {
        CompressorRecipe recipe = recipes(helper, Reforge.COMPRESSING.get()).iterator().next().value();
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        CompressorRecipe.Sync.CODEC.encode(buffer, new CompressorRecipe.Sync(List.of(recipe)));
        CompressorRecipe received = CompressorRecipe.Sync.CODEC.decode(buffer).recipes().get(0);
        helper.assertTrue(received.count() == recipe.count() && ItemStack.matches(received.result(), recipe.result())
                && received.ingredient().test(new ItemStack(recipe.ingredient().items().findFirst().orElseThrow())) && buffer.readableBytes() == 0, "recipe changed on the way");
        helper.succeed();
    }

    /** Starting from vanilla items, every item of ours can be made, and nothing needs itself. */
    @GameTest(template = "avaritia:empty")
    public static void everythingCanBeMadeInSurvival(GameTestHelper helper) {
        List<Recipe<?>> recipes = helper.getLevel().recipeAccess().getRecipes().stream()
                .filter(recipe -> recipe.id().location().getNamespace().equals(Reforge.MOD_ID)).<Recipe<?>>map(RecipeHolder::value).toList();
        Set<Item> obtainable = new HashSet<>();
        boolean foundMore = true;
        while (foundMore) {
            foundMore = false;
            for (Recipe<?> recipe : recipes) {
                Stream<Ingredient> ingredients = recipe instanceof CompressorRecipe compressing
                        ? Stream.of(compressing.ingredient()) : recipe.placementInfo().ingredients().stream();
                boolean compressorMissing = recipe instanceof CompressorRecipe && !obtainable.contains(Reforge.COMPRESSOR.get().asItem());
                if (!compressorMissing && ingredients.allMatch(ingredient -> ingredient.items()
                        .anyMatch(item -> isVanilla(item.value()) || obtainable.contains(item.value())))) {
                    foundMore |= obtainable.add(resultOf(helper, recipe).getItem());
                }
            }
            if (obtainable.contains(Reforge.NEUTRON_COLLECTOR.get().asItem())) {
                foundMore |= obtainable.add(Reforge.NEUTRON_PILE.get());
            }
        }
        for (Registered<Item> item : Reforge.ITEMS.getEntries()) {
            helper.assertTrue(item == Reforge.MATTER_CLUSTER || obtainable.contains(item.get()), item.getId() + " cannot be made");
        }
        helper.succeed();
    }

    /** None of our crafting recipes care about what exactly was put in. */
    private static ItemStack resultOf(GameTestHelper helper, Recipe<?> recipe) {
        return recipe instanceof CompressorRecipe compressing ? compressing.result()
                : ((CraftingRecipe) recipe).assemble(CraftingInput.EMPTY, helper.getLevel().registryAccess());
    }

    private static boolean isVanilla(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("minecraft");
    }
}
