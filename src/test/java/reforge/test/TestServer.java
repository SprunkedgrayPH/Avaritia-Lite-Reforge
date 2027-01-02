package reforge.test;

import java.io.File;
import java.net.Proxy;
import java.nio.file.Paths;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftSessionService;
import com.mojang.serialization.Lifecycle;
import net.minecraft.command.Commands;
import net.minecraft.resources.DataPackRegistries;
import net.minecraft.resources.FolderPackFinder;
import net.minecraft.resources.IPackNameDecorator;
import net.minecraft.resources.ResourcePackList;
import net.minecraft.resources.ServerPackFinder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.PlayerList;
import net.minecraft.server.management.PlayerProfileCache;
import net.minecraft.util.Util;
import net.minecraft.util.datafix.DataFixesManager;
import net.minecraft.util.datafix.codec.DatapackCodec;
import net.minecraft.util.registry.DynamicRegistries;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DimensionType;
import net.minecraft.world.GameRules;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.listener.LoggingChunkStatusListener;
import net.minecraft.world.gen.FlatChunkGenerator;
import net.minecraft.world.gen.FlatGenerationSettings;
import net.minecraft.world.gen.settings.DimensionGeneratorSettings;
import net.minecraft.world.storage.FolderName;
import net.minecraft.world.storage.SaveFormat;
import net.minecraft.world.storage.ServerWorldInfo;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoader;
import net.minecraftforge.fml.ModWorkManager;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.GatherDataEvent;
import net.minecraftforge.fml.server.ServerLifecycleHooks;
import org.apache.commons.io.FileUtils;
import reforge.Reforge;

/**
 * Runs the tests. This version has no launch for that, so it borrows the one for data generation, which this mod
 * doesn't use: "gradlew runTestData". The exit code is the number of failed tests.
 */
@Mod.EventBusSubscriber(modid = Reforge.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class TestServer extends MinecraftServer {
    private final TestRun tests = new TestRun();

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
        ModLoader.get().loadMods(ModWorkManager.syncExecutor(), ModWorkManager.parallelExecutor(),
                executor -> CompletableFuture.completedFuture(null), executor -> CompletableFuture.completedFuture(null), () -> { });
        ModLoader.get().finishMods(ModWorkManager.syncExecutor(), ModWorkManager.parallelExecutor(), () -> { });
        MinecraftForge.EVENT_BUS.start();

        DynamicRegistries.Impl registries = DynamicRegistries.builtin();
        // Blocks left from the last run would get in the way.
        FileUtils.deleteDirectory(new File("test-world"));
        SaveFormat.LevelSave world = SaveFormat.createDefault(Paths.get(".")).createAccess("test-world");
        ResourcePackList packs = new ResourcePackList(new ServerPackFinder(),
                new FolderPackFinder(world.getLevelPath(FolderName.DATAPACK_DIR).toFile(), IPackNameDecorator.WORLD));
        DatapackCodec chosenPacks = MinecraftServer.configurePackRepository(packs, DatapackCodec.DEFAULT, false);
        DataPackRegistries resources = DataPackRegistries.loadResources(packs.openAllSelected(), Commands.EnvironmentType.DEDICATED, 4,
                Util.backgroundExecutor(), Runnable::run).get();
        resources.updateGlobals();

        MinecraftServer server = MinecraftServer.spin(thread -> new TestServer(thread, registries, world, emptyWorld(registries, chosenPacks), packs, resources));
        // The server ends the whole game when it is done.
        server.getRunningThread().join();
    }

    private static ServerWorldInfo emptyWorld(DynamicRegistries.Impl registries, DatapackCodec packs) {
        Registry<DimensionType> dimensions = registries.registryOrThrow(Registry.DIMENSION_TYPE_REGISTRY);
        Registry<Biome> biomes = registries.registryOrThrow(Registry.BIOME_REGISTRY);
        FlatGenerationSettings nothing = FlatGenerationSettings.getDefault(biomes);
        nothing.getLayersInfo().clear();
        nothing.updateLayers();
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        return new ServerWorldInfo(new WorldSettings("tests", GameType.SURVIVAL, false, Difficulty.NORMAL, true, rules, packs),
                new DimensionGeneratorSettings(1L, false, false, DimensionGeneratorSettings.withOverworld(dimensions,
                        DimensionType.defaultDimensions(dimensions, biomes, registries.registryOrThrow(Registry.NOISE_GENERATOR_SETTINGS_REGISTRY), 1L),
                        new FlatChunkGenerator(nothing))), Lifecycle.stable());
    }

    private TestServer(Thread thread, DynamicRegistries.Impl registries, SaveFormat.LevelSave world, ServerWorldInfo info, ResourcePackList packs,
            DataPackRegistries resources) {
        // No session service and nobody to look players up with: these tests never go online.
        super(thread, registries, world, info, packs, Proxy.NO_PROXY, DataFixesManager.getDataFixer(), resources, (MinecraftSessionService) null, null,
                new PlayerProfileCache((names, agent, callback) -> { }, new File("usercache.json")), LoggingChunkStatusListener::new);
    }

    @Override
    protected boolean initServer() {
        setPlayerList(new PlayerList(this, registryHolder, playerDataStorage, 8) { });
        setMaxBuildHeight(256);
        setUsesAuthentication(false);
        setPvpAllowed(true);
        if (!ServerLifecycleHooks.handleServerAboutToStart(this)) {
            return false;
        }
        loadLevel();
        return ServerLifecycleHooks.handleServerStarting(this);
    }

    @Override
    public void tickChildren(BooleanSupplier hasTime) {
        super.tickChildren(hasTime);
        if (tests.tick(overworld())) {
            Runtime.getRuntime().halt(tests.report());
        }
    }

    @Override
    public int getOperatorUserPermissionLevel() {
        return 4;
    }

    @Override
    public int getFunctionCompilationLevel() {
        return 4;
    }

    @Override
    public boolean shouldRconBroadcast() {
        return false;
    }

    @Override
    public boolean shouldInformAdmins() {
        return false;
    }

    @Override
    public Optional<String> getModdedStatus() {
        return Optional.empty();
    }

    @Override
    public boolean isDedicatedServer() {
        return false;
    }

    @Override
    public int getRateLimitPacketsPerSecond() {
        return 0;
    }

    @Override
    public boolean isEpollEnabled() {
        return false;
    }

    @Override
    public boolean isCommandBlockEnabled() {
        return true;
    }

    @Override
    public boolean isPublished() {
        return false;
    }

    @Override
    public boolean publishServer(GameType mode, boolean cheats, int port) {
        return false;
    }

    @Override
    public boolean isSingleplayerOwner(GameProfile profile) {
        return false;
    }
}
