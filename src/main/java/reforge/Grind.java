package reforge;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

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
            LogUtils.getLogger().warn("{} should say grind = \"ORIGINAL\" or grind = \"LITE\". Using ORIGINAL.", file);
        } catch (IOException exception) {
            LogUtils.getLogger().warn("Could not read {}. Using the ORIGINAL grind.", file, exception);
        }
        return ORIGINAL;
    }

    /** Lets a recipe file exist in only one of the two modes. */
    record Condition(Grind grind) implements ResourceCondition {
        static final ResourceConditionType<Condition> TYPE = ResourceConditionType.create(ResourceLocation.fromNamespaceAndPath(Reforge.MOD_ID, "grind"),
                Codec.STRING.xmap(Grind::valueOf, Grind::name).fieldOf("mode").xmap(Condition::new, Condition::grind));

        @Override
        public ResourceConditionType<?> getType() {
            return TYPE;
        }

        @Override
        public boolean test(@Nullable RegistryOps.RegistryInfoLookup registries) {
            return grind == current();
        }
    }
}
