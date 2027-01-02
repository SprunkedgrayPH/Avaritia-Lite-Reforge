package reforge;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.google.gson.JsonObject;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.GsonHelper;
import org.apache.logging.log4j.LogManager;

/** How much work everything takes: as much as in the original Avaritia, or this mod's own lighter balance. */
public enum Grind {
    ORIGINAL(7111),
    LITE(100);

    private static final String DEFAULT_FILE = """
            #ORIGINAL: recipes, singularity costs and Neutron Collector speed of the original Avaritia.
            #LITE: cheaper recipes, small singularities and a fast Neutron Collector.
            #Restart the game or server after changing this.
            #Allowed Values: ORIGINAL, LITE
            grind = "ORIGINAL"
            """;
    private static final Pattern SETTING = Pattern.compile("^\\s*grind\\s*=\\s*[\"']?(\\w+)", Pattern.MULTILINE);
    private static final Grind CURRENT = load(FabricLoader.getInstance().getConfigDir().resolve(Reforge.MOD_ID + "-common.toml"));

    /** How long a Neutron Collector takes to make one pile. */
    public final int ticksPerPile;

    Grind(int ticksPerPile) {
        this.ticksPerPile = ticksPerPile;
    }

    public static Grind current() {
        return CURRENT;
    }

    private static Grind load(Path file) {
        try {
            if (Files.notExists(file)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, DEFAULT_FILE);
            }
            Matcher setting = SETTING.matcher(Files.readString(file));
            if (setting.find()) {
                for (Grind grind : values()) {
                    if (grind.name().equalsIgnoreCase(setting.group(1))) {
                        return grind;
                    }
                }
            }
            LogManager.getLogger().warn("{} should say grind = \"ORIGINAL\" or grind = \"LITE\". Using ORIGINAL.", file);
        } catch (IOException exception) {
            LogManager.getLogger().warn("Could not read {}. Using the ORIGINAL grind.", file, exception);
        }
        return ORIGINAL;
    }

    /** Lets a recipe file exist in only one of the two modes. */
    static boolean matches(JsonObject condition) {
        return valueOf(GsonHelper.getAsString(condition, "mode")) == current();
    }
}
