package reforge.test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/** Runs one test after the other, each in a fresh place of its own, far away from the others. */
class TestRun {
    private static final List<Class<?>> TESTS = Arrays.asList(FabricTests.class, ToolTests.class, MachineTests.class, ArmorAndVoidTests.class);
    private static final Logger LOGGER = LogManager.getLogger();
    private static final int DISTANCE = 160;
    private static final int HEIGHT = 100;
    private static final int SIZE = 17;
    private static final int PATIENCE = 600;

    private final Deque<Method> left = new ArrayDeque<>();
    private final int total;
    private int failures;
    private int started;
    private int waited;
    private BlockPos corner;
    private TestHelper current;

    TestRun() {
        String only = System.getenv("ONLY");
        for (Class<?> holder : TESTS) {
            for (Method method : holder.getDeclaredMethods()) {
                if (method.isAnnotationPresent(GameTest.class) && (only == null || method.getName().contains(only))) {
                    left.add(method);
                }
            }
        }
        total = left.size();
    }

    /** Returns whether everything is done. */
    boolean tick(ServerLevel level) {
        if (left.isEmpty()) {
            return true;
        }
        Method test = left.peek();
        try {
            if (current == null) {
                if (!isPlaceReady(level)) {
                    return false;
                }
                current = new TestHelper(level, corner);
                test.invoke(null, current);
            } else {
                current.tick();
            }
            Check.that(current.hasSucceeded() || current.age() < test.getAnnotation(GameTest.class).timeoutTicks(), "took too long");
            if (current.hasSucceeded()) {
                finish(level, test, null);
            }
        } catch (InvocationTargetException failure) {
            finish(level, test, failure.getCause());
        } catch (Throwable failure) {
            finish(level, test, failure);
        }
        return left.isEmpty();
    }

    private void finish(ServerLevel level, Method test, Throwable failure) {
        if (failure != null) {
            failures++;
            LOGGER.error("{} failed! {}", test.getName(), failure, failure);
        }
        forceChunks(level, false);
        left.remove();
        current = null;
        corner = null;
    }

    /** Nothing moves until the game has loaded everything around. */
    private boolean isPlaceReady(ServerLevel level) {
        if (corner == null) {
            corner = new BlockPos(started++ * DISTANCE, HEIGHT, 0);
            waited = 0;
            forceChunks(level, true);
        }
        if (!level.getChunkSource().isEntityTickingChunk(new ChunkPos(corner)) || !level.getChunkSource().isEntityTickingChunk(new ChunkPos(corner.offset(SIZE, 0, SIZE)))) {
            Check.that(waited++ < PATIENCE, "the world did not load");
            return false;
        }
        for (BlockPos pos : BlockPos.betweenClosed(corner.offset(-2, -1, -2), corner.offset(SIZE + 1, -1, SIZE + 1))) {
            level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
        return true;
    }

    private void forceChunks(ServerLevel level, boolean forced) {
        ChunkPos first = new ChunkPos(corner);
        for (int x = -1; x <= 2; x++) {
            for (int z = -1; z <= 2; z++) {
                level.setChunkForced(first.x + x, first.z + z, forced);
            }
        }
    }

    /** Logs the result and returns how many failed. */
    int report() {
        if (failures == 0 && total > 0) {
            LOGGER.info("All {} required tests passed", total);
        } else {
            LOGGER.error("{} of {} required tests failed!", failures, total);
        }
        return total == 0 ? 1 : failures;
    }
}
