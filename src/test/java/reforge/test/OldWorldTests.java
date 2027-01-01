package reforge.test;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.GameData;
import net.minecraftforge.registries.RegistryManager;
import net.minecraftforge.registries.RegistryObject;
import reforge.Reforge;

@GameTestHolder(Reforge.MOD_ID)
@PrefixGameTestTemplate(false)
public class OldWorldTests {
    private static final String OLD_MOD_ID = "avaritia_reforge";

    private static String oldId(RegistryObject<?> object) {
        return OLD_MOD_ID + ":" + object.getId().getPath();
    }

    /** Loads the id list an old world has in its level.dat, the way Forge does, then reads old saved data. */
    @GameTest(template = "empty", batch = "zOldWorld")
    public static void worldsFromBeforeTheRenameKeepEverything(GameTestHelper helper) {
        Map<ResourceLocation, ForgeRegistry.Snapshot> saved = new HashMap<>(RegistryManager.ACTIVE.takeSnapshot(true));
        int renamed = 0;
        for (ForgeRegistry.Snapshot snapshot : saved.values()) {
            Map<ResourceLocation, Integer> ids = new TreeMap<>(snapshot.ids);
            snapshot.ids.clear();
            for (Map.Entry<ResourceLocation, Integer> entry : ids.entrySet()) {
                boolean ours = entry.getKey().getNamespace().equals(Reforge.MOD_ID);
                renamed += ours ? 1 : 0;
                snapshot.ids.put(ours ? new ResourceLocation(OLD_MOD_ID, entry.getKey().getPath()) : entry.getKey(), entry.getValue());
            }
        }
        helper.assertTrue(renamed > 50, "only " + renamed + " ids to rename");
        var missing = GameData.injectSnapshot(saved, true, true);
        helper.assertTrue(missing.isEmpty(), "still missing: " + missing);

        for (RegistryObject<Item> item : Reforge.ITEMS.getEntries()) {
            CompoundTag tag = new ItemStack(item.get(), 1).save(new CompoundTag());
            tag.putString("id", oldId(item));
            helper.assertTrue(ItemStack.of(tag).is(item.get()), "lost item " + oldId(item));
        }
        for (RegistryObject<Block> block : Reforge.BLOCKS.getEntries()) {
            CompoundTag tag = NbtUtils.writeBlockState(block.get().defaultBlockState());
            tag.putString("Name", oldId(block));
            // What chunks are read with.
            BlockState state = BlockState.CODEC.parse(NbtOps.INSTANCE, tag).result().orElseThrow();
            helper.assertTrue(state.is(block.get()), "lost block " + oldId(block));
        }
        for (RegistryObject<EntityType<?>> type : Reforge.ENTITY_TYPES.getEntries()) {
            helper.assertTrue(EntityType.byString(oldId(type)).orElse(null) == type.get(), "lost entity " + oldId(type));
        }
        for (RegistryObject<BlockEntityType<?>> type : Reforge.BLOCK_ENTITIES.getEntries()) {
            Block block = ForgeRegistries.BLOCKS.getValue(type.getId());
            CompoundTag tag = new CompoundTag();
            tag.putString("id", oldId(type));
            BlockEntity loaded = BlockEntity.loadStatic(BlockPos.ZERO, block.defaultBlockState(), tag);
            helper.assertTrue(loaded != null && loaded.getType() == type.get(), "lost the contents of " + oldId(type));
        }
        helper.succeed();
    }
}
