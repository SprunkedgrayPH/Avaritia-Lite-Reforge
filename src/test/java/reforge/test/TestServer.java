package reforge.test;

import java.io.File;
import java.net.Proxy;
import java.util.Optional;
import java.util.function.BooleanSupplier;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import net.minecraft.commands.Commands;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.server.players.GameProfileCache;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelType;
import net.minecraft.server.level.progress.LoggerChunkProgressListener;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoader;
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
    private static final String WORLD = "test-world";

    private final TestRun tests = new TestRun();

    @SubscribeEvent
    public static void onGatherData(GatherDataEvent event) {
        try {
            start();
        } catch (Throwable failure) {
            failure.printStackTrace();
            Runtime.getRuntime().halt(1);
        }
    }

    private static void start() throws Exception {
        // Data generation stops after registering things, so do the rest of what a server does.
        ModLoader.get().loadMods(Runnable::run, event -> { }, event -> { });
        ModLoader.get().finishMods(Runnable::run);
        MinecraftForge.EVENT_BUS.start();

        // Blocks left from the last run would get in the way.
        FileUtils.deleteDirectory(new File(WORLD));
        MinecraftServer server = new TestServer();
        server.forkAndRun();
        // The server ends the whole game when it is done.
        server.getRunningThread().join();
    }

    private TestServer() {
        // No session service and nobody to look players up with: these tests never go online.
        super(new File("."), Proxy.NO_PROXY, DataFixers.getDataFixer(), new Commands(true), null, null, null,
                new GameProfileCache((names, agent, callback) -> { }, new File("usercache.json")), LoggerChunkProgressListener::new, WORLD);
    }

    @Override
    protected boolean initServer() {
        setPlayerList(new PlayerList(this, 8) { });
        setMaxBuildHeight(256);
        setUsesAuthentication(false);
        setPvpAllowed(true);
        setAnimals(true);
        setNpcsEnabled(true);
        if (!ServerLifecycleHooks.handleServerAboutToStart(this)) {
            return false;
        }
        JsonObject nothing = new JsonObject();
        JsonArray layers = new JsonArray();
        JsonObject air = new JsonObject();
        air.addProperty("block", "minecraft:air");
        layers.add(air);
        nothing.add("layers", layers);
        nothing.addProperty("biome", "minecraft:plains");
        nothing.add("structures", new JsonObject());
        loadLevel(WORLD, "tests", 1L, LevelType.FLAT, nothing);
        getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, this);
        return ServerLifecycleHooks.handleServerStarting(this);
    }

    @Override
    public void tickChildren(BooleanSupplier hasTime) {
        super.tickChildren(hasTime);
        if (tests.tick(getLevel(DimensionType.OVERWORLD))) {
            Runtime.getRuntime().halt(tests.report());
        }
    }

    @Override
    public boolean canGenerateStructures() {
        return false;
    }

    @Override
    public GameType getDefaultGameType() {
        return GameType.SURVIVAL;
    }

    @Override
    public Difficulty getDefaultDifficulty() {
        return Difficulty.NORMAL;
    }

    @Override
    public boolean isHardcore() {
        return false;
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
