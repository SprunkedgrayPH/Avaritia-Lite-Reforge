package reforge.test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import reforge.CompressorBlockEntity;
import reforge.CompressorRecipe;
import reforge.NeutronCollectorBlockEntity;
import reforge.Reforge;

@GameTestHolder(Reforge.MOD_ID)
@PrefixGameTestTemplate(false)
public class MachineTests {
    private static final BlockPos CENTER = new BlockPos(8, 4, 8);
    private static final int OUTPUT = 0;
    private static final int INPUT = 1;

    private static BlockEntity place(GameTestHelper helper, Block block) {
        helper.setBlock(CENTER, block);
        return helper.getBlockEntity(CENTER);
    }

    /** What a hopper sees. */
    private static IItemHandler automation(BlockEntity machine) {
        return machine.getCapability(ForgeCapabilities.ITEM_HANDLER).orElseThrow(AssertionError::new);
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

    @GameTest(template = "empty")
    public static void collectorMakesPilesUntilFull(GameTestHelper helper) {
        BlockEntity collector = place(helper, Reforge.NEUTRON_COLLECTOR.get());
        IItemHandler slots = automation(collector);
        run(collector, NeutronCollectorBlockEntity.TICKS_PER_PILE - 1);
        helper.assertTrue(slots.getStackInSlot(OUTPUT).isEmpty(), "made a pile too early");
        run(collector, 1);
        helper.assertTrue(slots.getStackInSlot(OUTPUT).is(Reforge.NEUTRON_PILE.get()), "made no pile");
        run(collector, NeutronCollectorBlockEntity.TICKS_PER_PILE * 70);
        helper.assertTrue(slots.getStackInSlot(OUTPUT).getCount() == 64, "did not stop at a full stack");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void compressorMakesEverySingularity(GameTestHelper helper) {
        List<CompressorRecipe> recipes = helper.getLevel().getRecipeManager().getAllRecipesFor(Reforge.COMPRESSING.get());
        helper.assertTrue(recipes.size() == Reforge.SINGULARITIES.size(), recipes.size() + " recipes");
        for (CompressorRecipe recipe : recipes) {
            helper.setBlock(CENTER, Blocks.AIR);
            BlockEntity compressor = place(helper, Reforge.COMPRESSOR.get());
            IItemHandler slots = automation(compressor);
            ItemStack input = recipe.ingredient().getItems()[0].copyWithCount(recipe.count());
            helper.assertTrue(slots.insertItem(INPUT, input, false).isEmpty(), recipe.id() + " refused its input");
            run(compressor, recipe.count() - 1);
            helper.assertTrue(slots.getStackInSlot(OUTPUT).isEmpty(), recipe.id() + " finished early");
            run(compressor, 1);
            helper.assertTrue(slots.getStackInSlot(OUTPUT).is(recipe.result().getItem()), recipe.id() + " did not finish");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void compressorKeepsToOneMaterialAndLosesNothing(GameTestHelper helper) {
        BlockEntity compressor = place(helper, Reforge.COMPRESSOR.get());
        IItemHandler slots = automation(compressor);
        helper.assertFalse(slots.insertItem(INPUT, new ItemStack(Items.DIRT), false).isEmpty(), "took dirt");
        helper.assertFalse(slots.insertItem(OUTPUT, new ItemStack(Items.IRON_BLOCK), false).isEmpty(), "filled the output");
        slots.insertItem(INPUT, new ItemStack(Items.IRON_BLOCK, 40), false);
        helper.assertTrue(slots.extractItem(INPUT, 1, false).isEmpty(), "a hopper can steal the input");
        run(compressor, 40);
        helper.assertFalse(slots.insertItem(INPUT, new ItemStack(Items.GOLD_BLOCK), false).isEmpty(), "mixed materials");

        CompressorBlockEntity reloaded = new CompressorBlockEntity(compressor.getBlockPos(), compressor.getBlockState());
        reloaded.load(compressor.saveWithoutMetadata());
        reloaded.setLevel(helper.getLevel());
        automation(reloaded).insertItem(INPUT, new ItemStack(Items.IRON_BLOCK, 24), false);
        run(reloaded, 24);
        helper.assertTrue(automation(reloaded).getStackInSlot(OUTPUT).is(Reforge.SINGULARITIES.get("iron").get()), "progress was lost on save");

        helper.setBlock(CENTER, Blocks.AIR);
        helper.assertItemEntityCountIs(Items.IRON_BLOCK, CENTER, 3.0, 40);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void compressorRecipeReachesClients(GameTestHelper helper) {
        CompressorRecipe recipe = helper.getLevel().getRecipeManager().getAllRecipesFor(Reforge.COMPRESSING.get()).get(0);
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        Reforge.COMPRESSING_SERIALIZER.get().toNetwork(buffer, recipe);
        CompressorRecipe received = Reforge.COMPRESSING_SERIALIZER.get().fromNetwork(recipe.id(), buffer);
        helper.assertTrue(received.count() == recipe.count() && ItemStack.matches(received.result(), recipe.result())
                && received.ingredient().test(recipe.ingredient().getItems()[0]) && buffer.readableBytes() == 0, "recipe changed on the way");
        helper.succeed();
    }

    /** Starting from vanilla items, every item of ours can be made, and nothing needs itself. */
    @GameTest(template = "empty")
    public static void everythingCanBeMadeInSurvival(GameTestHelper helper) {
        List<Recipe<?>> recipes = helper.getLevel().getRecipeManager().getRecipes().stream()
                .filter(recipe -> recipe.getId().getNamespace().equals(Reforge.MOD_ID)).toList();
        Set<Item> obtainable = new HashSet<>();
        boolean foundMore = true;
        while (foundMore) {
            foundMore = false;
            for (Recipe<?> recipe : recipes) {
                Stream<Ingredient> ingredients = recipe instanceof CompressorRecipe compressing
                        ? Stream.of(compressing.ingredient()) : recipe.getIngredients().stream().filter(ingredient -> !ingredient.isEmpty());
                boolean compressorMissing = recipe instanceof CompressorRecipe && !obtainable.contains(Reforge.COMPRESSOR.get().asItem());
                if (!compressorMissing && ingredients.allMatch(ingredient -> Stream.of(ingredient.getItems())
                        .anyMatch(stack -> isVanilla(stack.getItem()) || obtainable.contains(stack.getItem())))) {
                    foundMore |= obtainable.add(recipe.getResultItem(helper.getLevel().registryAccess()).getItem());
                }
            }
            if (obtainable.contains(Reforge.NEUTRON_COLLECTOR.get().asItem())) {
                foundMore |= obtainable.add(Reforge.NEUTRON_PILE.get());
            }
        }
        for (RegistryObject<Item> item : Reforge.ITEMS.getEntries()) {
            helper.assertTrue(item == Reforge.MATTER_CLUSTER || obtainable.contains(item.get()), item.getId() + " cannot be made");
        }
        helper.succeed();
    }

    private static boolean isVanilla(Item item) {
        return ForgeRegistries.ITEMS.getKey(item).getNamespace().equals("minecraft");
    }
}
