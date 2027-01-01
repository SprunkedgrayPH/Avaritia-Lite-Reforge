package reforge;


import com.mojang.serialization.MapCodec;
import com.mojang.serialization.Codec;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.conditions.ICondition;

/** How much work everything takes: as much as in the original Avaritia, or this mod's own lighter balance. */
public enum Grind {
    ORIGINAL(7111),
    LITE(100);

    private static final ModConfigSpec.EnumValue<Grind> SETTING;
    static final ModConfigSpec CONFIG;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        SETTING = builder.comment("ORIGINAL: recipes, singularity costs and Neutron Collector speed of the original Avaritia.",
                "LITE: cheaper recipes, small singularities and a fast Neutron Collector.",
                "Restart the game or server after changing this.").worldRestart().defineEnum("grind", ORIGINAL);
        CONFIG = builder.build();
    }

    /** How long a Neutron Collector takes to make one pile. */
    public final int ticksPerPile;

    Grind(int ticksPerPile) {
        this.ticksPerPile = ticksPerPile;
    }

    public static Grind current() {
        return SETTING.get();
    }

    /** Lets a recipe file exist in only one of the two modes. */
    record Condition(Grind grind) implements ICondition {
        static final MapCodec<Condition> CODEC = Codec.STRING.xmap(Grind::valueOf, Grind::name).fieldOf("mode").xmap(Condition::new, Condition::grind);

        @Override
        public boolean test(IContext context) {
            return grind == current();
        }

        @Override
        public MapCodec<Condition> codec() {
            return CODEC;
        }
    }
}
