package entropy;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(Entropy.MOD_ID)
public class Entropy {
    public static final String MOD_ID = "entropy";

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final RegistryObject<Item> LAST_WORD = ITEMS.register("last_word", () -> new LastWordItem(terminal()));
    public static final RegistryObject<Item> UNMAKER = ITEMS.register("unmaker", () -> new UnmakerItem(terminal()));
    public static final RegistryObject<Item> REDSHIFT = ITEMS.register("redshift", () -> new RedshiftItem(terminal().stacksTo(1)));
    public static final RegistryObject<Item> STILLNESS = ITEMS.register("stillness", () -> new StillnessItem(terminal()));
    public static final RegistryObject<Item> REMNANT = ITEMS.register("remnant", () -> new RemnantItem(new Item.Properties().stacksTo(1).fireResistant()));

    public static final RegistryObject<EntityType<RedshiftArrow>> REDSHIFT_ARROW = ENTITY_TYPES.register("redshift_arrow",
            () -> EntityType.Builder.<RedshiftArrow>of(RedshiftArrow::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(1).build("redshift_arrow"));

    public static final RegistryObject<CreativeModeTab> TAB = CREATIVE_TABS.register("entropy", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.entropy"))
            .icon(() -> LAST_WORD.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(LAST_WORD.get());
                output.accept(UNMAKER.get());
                output.accept(REDSHIFT.get());
                output.accept(STILLNESS.get());
            }).build());

    public Entropy(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();
        ITEMS.register(modEventBus);
        ENTITY_TYPES.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
    }

    private static Item.Properties terminal() {
        return new Item.Properties().rarity(Rarity.EPIC).fireResistant();
    }
}
