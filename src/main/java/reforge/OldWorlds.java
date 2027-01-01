package reforge;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.MissingMappingsEvent;

/** Up to version 0.5.1 the mod id was "avaritia_reforge". This keeps everything in worlds from then. */
@Mod.EventBusSubscriber(modid = Reforge.MOD_ID)
final class OldWorlds {
    private static final String OLD_MOD_ID = "avaritia_reforge";

    /**
     * Worlds don't list their block entity ids, so Forge never reports those missing. The old names stay registered
     * instead. They create today's block entities, which save themselves under the new name.
     */
    private static final DeferredRegister<BlockEntityType<?>> OLD_BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, OLD_MOD_ID);

    private OldWorlds() {
    }

    static void register(IEventBus modEventBus) {
        OLD_BLOCK_ENTITIES.register("extreme_crafting_table", () -> BlockEntityType.Builder.of(ExtremeTableBlockEntity::new, Reforge.EXTREME_CRAFTING_TABLE.get()).build(null));
        OLD_BLOCK_ENTITIES.register("neutron_collector", () -> BlockEntityType.Builder.of(NeutronCollectorBlockEntity::new, Reforge.NEUTRON_COLLECTOR.get()).build(null));
        OLD_BLOCK_ENTITIES.register("neutronium_compressor", () -> BlockEntityType.Builder.of(CompressorBlockEntity::new, Reforge.COMPRESSOR.get()).build(null));
        OLD_BLOCK_ENTITIES.register(modEventBus);
    }

    @SubscribeEvent
    public static void onMissing(MissingMappingsEvent event) {
        rename(event, ForgeRegistries.BLOCKS);
        rename(event, ForgeRegistries.ITEMS);
        rename(event, ForgeRegistries.ENTITY_TYPES);
        rename(event, ForgeRegistries.SOUND_EVENTS);
    }

    private static <T> void rename(MissingMappingsEvent event, IForgeRegistry<T> registry) {
        for (MissingMappingsEvent.Mapping<T> mapping : event.getMappings(registry.getRegistryKey(), OLD_MOD_ID)) {
            ResourceLocation renamed = new ResourceLocation(Reforge.MOD_ID, mapping.getKey().getPath());
            if (registry.containsKey(renamed)) {
                mapping.remap(registry.getValue(renamed));
            }
        }
    }
}
