package reforge.test;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import org.apache.commons.io.FileUtils;

/** Writes the settings of the test server. By the time mods start, the server has already read them. */
public class TestWorld implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch() {
        if (FabricLoader.getInstance().getEnvironmentType() != EnvType.SERVER) {
            return;
        }
        try {
            // Blocks left from the last run would get in the way.
            FileUtils.deleteDirectory(new File("test-world"));
            FileUtils.write(new File("eula.txt"), "eula=true\n", StandardCharsets.UTF_8);
            FileUtils.write(new File("server.properties"), "level-name=test-world\nlevel-type=flat\n"
                    + "generator-settings=minecraft\\:air;minecraft\\:plains;\n"
                    + "generate-structures=false\nonline-mode=false\nspawn-monsters=true\nspawn-animals=true\nspawn-npcs=true\n"
                    + "difficulty=normal\npvp=true\nspawn-protection=0\nmax-tick-time=-1\nserver-port=0\nserver-ip=127.0.0.1\nenable-command-block=true\n", StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
