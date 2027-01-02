package reforge;

import com.google.gson.JsonObject;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.common.crafting.conditions.IConditionSerializer;

/** How much work everything takes: as much as in the original Avaritia, or this mod's own lighter balance. */
public enum Grind {
    ORIGINAL(7111),
    LITE(100);

    private static final ForgeConfigSpec.EnumValue<Grind> SETTING;
    static final ForgeConfigSpec CONFIG;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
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
    static class Condition implements ICondition {
        private static final ResourceLocation ID = new ResourceLocation(Reforge.MOD_ID, "grind");

        private final Grind grind;

        Condition(Grind grind) {
            this.grind = grind;
        }

        @Override
        public ResourceLocation getID() {
            return ID;
        }

        @Override
        public boolean test() {
            return grind == current();
        }

        static class Serializer implements IConditionSerializer<Condition> {
            @Override
            public void write(JsonObject json, Condition condition) {
                json.addProperty("mode", condition.grind.name());
            }

            @Override
            public Condition read(JsonObject json) {
                return new Condition(Grind.valueOf(GsonHelper.getAsString(json, "mode")));
            }

            @Override
            public ResourceLocation getID() {
                return ID;
            }
        }
    }
}
