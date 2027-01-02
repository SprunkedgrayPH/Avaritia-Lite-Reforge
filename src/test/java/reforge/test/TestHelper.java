package reforge.test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** One running test. All positions count from its own corner of the world. Later versions have this themselves. */
class TestHelper {
    private final ServerLevel level;
    private final BlockPos corner;
    private final List<Delayed> waiting = new ArrayList<>();
    private int age;
    private boolean succeeded;

    TestHelper(ServerLevel level, BlockPos corner) {
        this.level = level;
        this.corner = corner;
    }

    void tick() {
        age++;
        for (Delayed delayed : new ArrayList<>(waiting)) {
            if (delayed.time <= age) {
                waiting.remove(delayed);
                delayed.action.run();
            }
        }
    }

    int age() {
        return age;
    }

    boolean hasSucceeded() {
        return succeeded;
    }

    void succeed() {
        succeeded = true;
    }

    void runAfterDelay(int ticks, Runnable action) {
        waiting.add(new Delayed(age + ticks, action));
    }

    ServerLevel getLevel() {
        return level;
    }

    BlockPos absolutePos(BlockPos pos) {
        return corner.offset(pos);
    }

    Vec3 absoluteVec(Vec3 position) {
        return position.add(corner.getX(), corner.getY(), corner.getZ());
    }

    void setBlock(BlockPos pos, Block block) {
        setBlock(pos, block.defaultBlockState());
    }

    void setBlock(int x, int y, int z, Block block) {
        setBlock(new BlockPos(x, y, z), block);
    }

    void setBlock(BlockPos pos, BlockState state) {
        level.setBlockAndUpdate(absolutePos(pos), state);
    }

    BlockState getBlockState(BlockPos pos) {
        return level.getBlockState(absolutePos(pos));
    }

    BlockEntity getBlockEntity(BlockPos pos) {
        return level.getBlockEntity(absolutePos(pos));
    }

    void assertBlockPresent(Block block, BlockPos pos) {
        Check.that(getBlockState(pos).getBlock() == block, "expected " + block + " but found " + getBlockState(pos) + " at " + pos);
    }

    void assertBlockPresent(Block block, int x, int y, int z) {
        assertBlockPresent(block, new BlockPos(x, y, z));
    }

    void assertBlockNotPresent(Block block, BlockPos pos) {
        Check.that(getBlockState(pos).getBlock() != block, "did not expect " + block + " at " + pos);
    }

    void assertBlockNotPresent(Block block, int x, int y, int z) {
        assertBlockNotPresent(block, new BlockPos(x, y, z));
    }

    private int countItems(Item item, BlockPos pos, double range) {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(absolutePos(pos)).inflate(range), ItemEntity::isAlive).stream()
                .map(ItemEntity::getItem).filter(stack -> stack.getItem() == item).mapToInt(ItemStack::getCount).sum();
    }

    void assertItemEntityPresent(Item item, BlockPos pos, double range) {
        Check.that(countItems(item, pos, range) > 0, "no " + item + " around " + pos);
    }

    void assertItemEntityCountIs(Item item, BlockPos pos, double range, int expected) {
        int found = countItems(item, pos, range);
        Check.that(found == expected, "expected " + expected + " " + item + " around " + pos + " but found " + found);
    }

    private <E extends Entity> E spawn(E entity, double x, double y, double z) {
        Vec3 position = absoluteVec(new Vec3(x, y, z));
        entity.moveTo(position.x, position.y, position.z, 0.0F, 0.0F);
        level.addFreshEntity(entity);
        return entity;
    }

    ItemEntity spawnItem(Item item, float x, float y, float z) {
        return spawn(new ItemEntity(level, 0.0, 0.0, 0.0, new ItemStack(item)), x, y, z);
    }

    /** It can be moved and killed, but does nothing itself. */
    <E extends Mob> E spawnWithNoFreeWill(EntityType<E> type, BlockPos pos) {
        E mob = type.create(level);
        mob.setNoAi(true);
        mob.setPersistenceRequired();
        return spawn(mob, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
    }

    static void move(Entity entity, Vec3 position) {
        entity.setPos(position.x, position.y, position.z);
    }

    @SuppressWarnings("unchecked")
    <T extends Recipe<?>> List<T> recipes(RecipeType<T> type) {
        return (List<T>) level.getRecipeManager().getRecipes().stream().filter(recipe -> recipe.getType() == type).collect(Collectors.toList());
    }

    /** A player in creative mode. */
    Player makeMockPlayer() {
        return new Player(level, new GameProfile(UUID.randomUUID(), "mock")) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return true;
            }
        };
    }

    private static class Delayed {
        private final int time;
        private final Runnable action;

        private Delayed(int time, Runnable action) {
            this.time = time;
            this.action = action;
        }
    }
}
