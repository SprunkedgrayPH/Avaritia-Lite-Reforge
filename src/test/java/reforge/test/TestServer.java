package reforge.test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestBatch;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.FolderRepositorySource;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoader;
import net.minecraftforge.fml.ModWorkManager;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fmllegacy.server.ServerLifecycleHooks;
import net.minecraftforge.forge.event.lifecycle.GatherDataEvent;
import reforge.Reforge;

/**
 * Runs the tests. This Forge version has no launch for that, so it borrows the one for data generation, which this mod
 * doesn't use: "gradlew runTestData". The exit code is the number of failed tests.
 */
@Mod.EventBusSubscriber(modid = Reforge.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class TestServer {
    private static final List<Class<?>> TESTS = List.of(ToolTests.class, MachineTests.class, ArmorAndVoidTests.class);

    @SubscribeEvent
    public static void onGatherData(GatherDataEvent event) {
        try {
            run();
        } catch (Throwable failure) {
            failure.printStackTrace();
            Runtime.getRuntime().halt(1);
        }
    }

    private static void run() throws Exception {
        // Data generation stops after registering things, so do the rest of what a server does.
        ModLoader.get().loadMods(ModWorkManager.syncExecutor(), ModWorkManager.parallelExecutor(), () -> { });
        ModLoader.get().finishMods(ModWorkManager.syncExecutor(), ModWorkManager.parallelExecutor(), () -> { });
        MinecraftForge.EVENT_BUS.start();

        // Tests only advance while this is on.
        SharedConstants.IS_RUNNING_IN_IDE = true;
        RegistryAccess.RegistryHolder registries = RegistryAccess.builtin();
        LevelStorageSource.LevelStorageAccess world = LevelStorageSource.createDefault(Path.of(".")).createAccess("world");
        PackRepository packs = new PackRepository(PackType.SERVER_DATA, new ServerPacksSource(),
                new FolderRepositorySource(world.getLevelPath(LevelResource.DATAPACK_DIR).toFile(), PackSource.WORLD));
        MinecraftServer.configurePackRepository(packs, DataPackConfig.DEFAULT, false);
        ServerResources resources = ServerResources.loadResources(packs.openAllSelected(), registries,
                Commands.CommandSelection.DEDICATED, 4, Util.backgroundExecutor(), Runnable::run).get();
        resources.updateGlobals();

        List<TestFunction> tests = new ArrayList<>();
        for (Class<?> holder : TESTS) {
            for (Method method : holder.getDeclaredMethods()) {
                if (method.isAnnotationPresent(GameTest.class)) {
                    tests.add(toFunction(method));
                }
            }
        }
        List<GameTestBatch> batches = List.copyOf(GameTestRunner.groupTestsIntoBatches(tests));
        MinecraftServer server = MinecraftServer.spin(thread -> new GameTestServer(thread, world, packs, resources, batches, BlockPos.ZERO, registries) {
            @Override
            public boolean initServer() {
                return ServerLifecycleHooks.handleServerAboutToStart(this) && super.initServer() && ServerLifecycleHooks.handleServerStarting(this);
            }
        });
        // The server ends the whole game when it is done.
        server.getRunningThread().join();
    }

    private static TestFunction toFunction(Method method) {
        GameTest test = method.getAnnotation(GameTest.class);
        return new TestFunction(test.batch(), method.getName().toLowerCase(), Reforge.MOD_ID + ":" + test.template(), test.timeoutTicks(),
                test.setupTicks(), test.required(), helper -> call(method, helper));
    }

    private static void call(Method method, GameTestHelper helper) {
        try {
            method.invoke(null, helper);
        } catch (InvocationTargetException exception) {
            if (exception.getCause() instanceof RuntimeException cause) {
                throw cause;
            }
            throw new IllegalStateException(exception.getCause());
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
