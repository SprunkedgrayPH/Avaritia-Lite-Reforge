package reforge.test;

import net.minecraft.world.level.GameRules;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import org.apache.commons.io.FileUtils;

/**
 * Runs the tests. This version of the game has nothing for that, so it takes over a real server that starts with an
 * empty world. The exit code is the number of failed tests.
 */
public class TestServer implements DedicatedServerModInitializer {
    private TestRun tests;

    @Override
    public void onInitializeServer() {
        try {
            // Blocks left from the last run would get in the way.
            FileUtils.deleteDirectory(new File("test-world"));
            FileUtils.write(new File("eula.txt"), "eula=true\n", StandardCharsets.UTF_8);
            FileUtils.write(new File("server.properties"), "level-name=test-world\nlevel-type=flat\n"
                    + "generator-settings={\"layers\"\\:[],\"biome\"\\:\"minecraft\\:plains\",\"structures\"\\:{\"structures\"\\:{}}}\n"
                    + "generate-structures=false\nonline-mode=false\nspawn-monsters=true\nspawn-animals=true\nspawn-npcs=true\n"
                    + "difficulty=normal\npvp=true\nspawn-protection=0\nmax-tick-time=-1\nserver-port=0\nserver-ip=127.0.0.1\nenable-command-block=true\n", StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (tests == null) {
                server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
                tests = new TestRun();
            }
            if (tests.tick(server.overworld())) {
                Runtime.getRuntime().halt(tests.report());
            }
        });
    }
}
