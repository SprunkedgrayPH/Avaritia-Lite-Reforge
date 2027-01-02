package reforge.test;

import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.dimension.DimensionType;

/**
 * Runs the tests. This version of the game has nothing for that, so it takes over a real server that starts with an
 * empty world, see {@link TestWorld}. The exit code is the number of failed tests.
 */
public class TestServer implements DedicatedServerModInitializer {
    private TestRun tests;

    @Override
    public void onInitializeServer() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (tests == null) {
                server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
                tests = new TestRun();
            }
            if (tests.tick(server.getLevel(DimensionType.OVERWORLD))) {
                Runtime.getRuntime().halt(tests.report());
            }
        });
    }
}
