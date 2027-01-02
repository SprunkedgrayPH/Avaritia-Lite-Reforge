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
import net.minecraft.commands.Commands;
import net.minecraft.server.ServerResources;
import net.minecraft.server.packs.repository.FolderRepositorySource;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.server.players.GameProfileCache;
import net.minecraft.Util;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.Registry;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.server.level.progress.LoggerChunkProgressListener;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.WorldGenSettings;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.PrimaryLevelData;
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

        RegistryAccess.RegistryHolder registries = RegistryAccess.builtin();
        // Blocks left from the last run would get in the way.
        FileUtils.deleteDirectory(new File("test-world"));
        LevelStorageSource.LevelStorageAccess world = LevelStorageSource.createDefault(Paths.get(".")).createAccess("test-world");
        PackRepository packs = new PackRepository(new ServerPacksSource(),
                new FolderRepositorySource(world.getLevelPath(LevelResource.DATAPACK_DIR).toFile(), PackSource.WORLD));
        DataPackConfig chosenPacks = MinecraftServer.configurePackRepository(packs, DataPackConfig.DEFAULT, false);
        ServerResources resources = ServerResources.loadResources(packs.openAllSelected(), Commands.CommandSelection.DEDICATED, 4,
                Util.backgroundExecutor(), Runnable::run).get();
        resources.updateGlobals();

        MinecraftServer server = MinecraftServer.spin(thread -> new TestServer(thread, registries, world, emptyWorld(registries, chosenPacks), packs, resources));
        // The server ends the whole game when it is done.
        server.getRunningThread().join();
    }

    private static PrimaryLevelData emptyWorld(RegistryAccess.RegistryHolder registries, DataPackConfig packs) {
        Registry<DimensionType> dimensions = registries.registryOrThrow(Registry.DIMENSION_TYPE_REGISTRY);
        Registry<Biome> biomes = registries.registryOrThrow(Registry.BIOME_REGISTRY);
        FlatLevelGeneratorSettings nothing = FlatLevelGeneratorSettings.getDefault(biomes);
        nothing.getLayersInfo().clear();
        nothing.updateLayers();
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        return new PrimaryLevelData(new LevelSettings("tests", GameType.SURVIVAL, false, Difficulty.NORMAL, true, rules, packs),
                new WorldGenSettings(1L, false, false, WorldGenSettings.withOverworld(dimensions,
                        DimensionType.defaultDimensions(dimensions, biomes, registries.registryOrThrow(Registry.NOISE_GENERATOR_SETTINGS_REGISTRY), 1L),
                        new FlatLevelSource(nothing))), Lifecycle.stable());
    }

    private TestServer(Thread thread, RegistryAccess.RegistryHolder registries, LevelStorageSource.LevelStorageAccess world, PrimaryLevelData info, PackRepository packs,
            ServerResources resources) {
        // No session service and nobody to look players up with: these tests never go online.
        super(thread, registries, world, info, packs, Proxy.NO_PROXY, DataFixers.getDataFixer(), resources, (MinecraftSessionService) null, null,
                new GameProfileCache((names, agent, callback) -> { }, new File("usercache.json")), LoggerChunkProgressListener::new);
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
