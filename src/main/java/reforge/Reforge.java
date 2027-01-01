package reforge;

import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.entity.Entity;
import net.minecraft.resources.ResourceKey;
import java.util.function.Function;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.fml.ModContainer;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.Holder;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Reforge.MOD_ID)
public class Reforge {
    public static final String MOD_ID = "avaritia";

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MOD_ID);
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, MOD_ID);

    private static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, MOD_ID);
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MOD_ID);

    // What our items remember
    public static final Supplier<DataComponentType<Boolean>> AREA_MODE = COMPONENTS.registerComponentType("area_mode",
            builder -> builder.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));
    public static final Supplier<DataComponentType<List<MatterClusterItem.Entry>>> CLUSTER_CONTENTS = COMPONENTS.registerComponentType("cluster_contents",
            builder -> builder.persistent(MatterClusterItem.Entry.CODEC.listOf()).networkSynchronized(MatterClusterItem.Entry.STREAM_CODEC.apply(ByteBufCodecs.list())));
    public static final Supplier<DataComponentType<CustomData>> PET = COMPONENTS.registerComponentType("pet",
            builder -> builder.persistent(CustomData.CODEC).networkSynchronized(CustomData.STREAM_CODEC));

    // Crafting tables
    public static final Supplier<Block> COMPRESSED_CRAFTING_TABLE = block("compressed_crafting_table", 4.0F, BlockSoundSets.WOOD);
    public static final Supplier<Block> DOUBLE_COMPRESSED_CRAFTING_TABLE = block("double_compressed_crafting_table", 8.0F, BlockSoundSets.WOOD);
    public static final Supplier<Block> EXTREME_CRAFTING_TABLE = blockWithItem("extreme_crafting_table",
            ExtremeTableBlock::new, BlockBehaviour.Properties.of().strength(20.0F, 1200.0F).sound(BlockSoundSets.GLASS));

    // Machines
    public static final Supplier<Block> NEUTRON_COLLECTOR = blockWithItem("neutron_collector",
            properties -> new MachineBlock(properties, () -> Reforge.NEUTRON_COLLECTOR_ENTITY.get()), BlockBehaviour.Properties.of().strength(20.0F, 1200.0F).sound(BlockSoundSets.METAL));
    public static final Supplier<Block> COMPRESSOR = blockWithItem("neutronium_compressor",
            properties -> new MachineBlock(properties, () -> Reforge.COMPRESSOR_ENTITY.get()), BlockBehaviour.Properties.of().strength(20.0F, 1200.0F).sound(BlockSoundSets.METAL));

    // Material blocks
    public static final Supplier<Block> CRYSTAL_MATRIX = block("crystal_matrix", 20.0F, BlockSoundSets.GLASS);
    public static final Supplier<Block> NEUTRONIUM_BLOCK = block("neutronium_block", 40.0F, BlockSoundSets.METAL);
    public static final Supplier<Block> INFINITY_BLOCK = block("infinity_block", 60.0F, BlockSoundSets.METAL);

    // Materials
    public static final Supplier<Item> DIAMOND_LATTICE = material("diamond_lattice", Rarity.UNCOMMON);
    public static final Supplier<Item> CRYSTAL_MATRIX_INGOT = material("crystal_matrix_ingot", Rarity.RARE);
    public static final Supplier<Item> NEUTRON_PILE = glowing("neutron_pile", Rarity.UNCOMMON);
    public static final Supplier<Item> NEUTRONIUM_NUGGET = glowing("neutronium_nugget", Rarity.UNCOMMON);
    public static final Supplier<Item> NEUTRONIUM_INGOT = glowing("neutronium_ingot", Rarity.RARE);
    public static final Supplier<Item> RECORD_FRAGMENT = material("record_fragment", Rarity.COMMON);
    public static final Supplier<Item> INFINITY_CATALYST = glowing("infinity_catalyst", Rarity.EPIC);
    public static final Supplier<Item> INFINITY_INGOT = ITEMS.registerItem("infinity_ingot", CosmicItem::new, () -> infinity());

    public static final Map<String, Supplier<Item>> SINGULARITIES = singularities("iron", "copper", "golden", "lapis", "redstone",
            "nether_quartz", "amethyst", "diamond", "emerald", "netherite");

    // Food and the pearl
    public static final Supplier<Item> ULTIMATE_STEW = food("ultimate_stew", MobEffects.REGENERATION);
    public static final Supplier<Item> COSMIC_MEATBALLS = food("cosmic_meatballs", MobEffects.STRENGTH);
    public static final Supplier<Item> ENDEST_PEARL = ITEMS.registerItem("endest_pearl", EndestPearlItem::new, () -> new Item.Properties().rarity(Rarity.RARE));

    /** Our own idea, not from Avaritia. */
    public static final Supplier<Item> PET_BLACK_HOLE = ITEMS.registerItem("pet_black_hole", PetBlackHoleItem::new, () -> new Item.Properties().rarity(Rarity.EPIC).stacksTo(1).fireResistant());

    // Armor
    public static final Supplier<Item> INFINITY_HELMET = ITEMS.registerItem("infinity_helmet", properties -> new InfinityArmorItem(ArmorType.HELMET, properties), () -> infinity());
    public static final Supplier<Item> INFINITY_BREASTPLATE = ITEMS.registerItem("infinity_breastplate", properties -> new InfinityArmorItem(ArmorType.CHESTPLATE, properties), () -> infinity());
    public static final Supplier<Item> INFINITY_LEGGINGS = ITEMS.registerItem("infinity_leggings", properties -> new InfinityArmorItem(ArmorType.LEGGINGS, properties), () -> infinity());
    public static final Supplier<Item> INFINITY_BOOTS = ITEMS.registerItem("infinity_boots", properties -> new InfinityArmorItem(ArmorType.BOOTS, properties), () -> infinity());

    // Tools
    public static final Supplier<Item> SKULLFIRE_SWORD = ITEMS.registerItem("skullfire_sword", SkullfireSwordItem::new, () -> new Item.Properties().rarity(Rarity.EPIC));
    public static final Supplier<Item> INFINITY_SWORD = ITEMS.registerItem("infinity_sword", InfinitySwordItem::new, () -> infinity());
    public static final Supplier<Item> INFINITY_BOW = ITEMS.registerItem("infinity_bow", InfinityBowItem::new, () -> infinity().stacksTo(1));
    public static final Supplier<Item> INFINITY_PICKAXE = ITEMS.registerItem("infinity_pickaxe", InfinityPickaxeItem::new, () -> infinity());
    public static final Supplier<Item> INFINITY_SHOVEL = ITEMS.registerItem("infinity_shovel", InfinityShovelItem::new, () -> infinity());
    public static final Supplier<Item> INFINITY_AXE = ITEMS.registerItem("infinity_axe", InfinityAxeItem::new, () -> infinity());
    public static final Supplier<Item> INFINITY_HOE = ITEMS.registerItem("infinity_hoe", InfinityHoeItem::new, () -> infinity());
    public static final Supplier<Item> MATTER_CLUSTER = ITEMS.registerItem("matter_cluster", MatterClusterItem::new, () -> new Item.Properties().stacksTo(1).fireResistant());

    public static final Supplier<EntityType<HeavenArrow>> HEAVEN_ARROW = entity("heaven_arrow",
            EntityType.Builder.<HeavenArrow>of(HeavenArrow::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(1));
    public static final Supplier<EntityType<EndestPearl>> ENDEST_PEARL_ENTITY = entity("endest_pearl",
            EntityType.Builder.<EndestPearl>of(EndestPearl::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10));
    public static final Supplier<EntityType<GapingVoid>> GAPING_VOID = entity("gaping_void",
            EntityType.Builder.<GapingVoid>of(GapingVoid::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).fireImmune().clientTrackingRange(16).updateInterval(1));
    public static final Supplier<EntityType<PetBlackHole>> PET_BLACK_HOLE_ENTITY = entity("pet_black_hole",
            EntityType.Builder.<PetBlackHole>of(PetBlackHole::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F).fireImmune().clientTrackingRange(8).updateInterval(1));

    public static final Supplier<SoundEvent> GAPING_VOID_SOUND = SOUNDS.register("gaping_void",
            () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(MOD_ID, "gaping_void")));

    public static final Supplier<BlockEntityType<ExtremeTableBlockEntity>> EXTREME_TABLE_ENTITY = BLOCK_ENTITIES.register("extreme_crafting_table",
            () -> new BlockEntityType<>(ExtremeTableBlockEntity::new, EXTREME_CRAFTING_TABLE.get()));
    public static final Supplier<MenuType<ExtremeTableMenu>> EXTREME_TABLE_MENU = MENUS.register("extreme_crafting_table",
            () -> IMenuTypeExtension.create((id, inventory, data) -> new ExtremeTableMenu(id, inventory)));

    public static final Supplier<BlockEntityType<NeutronCollectorBlockEntity>> NEUTRON_COLLECTOR_ENTITY = BLOCK_ENTITIES.register("neutron_collector",
            () -> new BlockEntityType<>(NeutronCollectorBlockEntity::new, NEUTRON_COLLECTOR.get()));
    public static final Supplier<BlockEntityType<CompressorBlockEntity>> COMPRESSOR_ENTITY = BLOCK_ENTITIES.register("neutronium_compressor",
            () -> new BlockEntityType<>(CompressorBlockEntity::new, COMPRESSOR.get()));
    public static final Supplier<MenuType<MachineMenu>> NEUTRON_COLLECTOR_MENU = MENUS.register("neutron_collector",
            () -> IMenuTypeExtension.create((id, inventory, data) -> MachineMenu.onClient(Reforge.NEUTRON_COLLECTOR_MENU.get(), id, inventory, 1)));
    public static final Supplier<MenuType<MachineMenu>> COMPRESSOR_MENU = MENUS.register("neutronium_compressor",
            () -> IMenuTypeExtension.create((id, inventory, data) -> MachineMenu.onClient(Reforge.COMPRESSOR_MENU.get(), id, inventory, 2)));

    public static final Supplier<RecipeType<CompressorRecipe>> COMPRESSING = RECIPE_TYPES.register("compressing",
            () -> RecipeType.simple(Identifier.fromNamespaceAndPath(MOD_ID, "compressing")));
    public static final Supplier<RecipeSerializer<CompressorRecipe>> COMPRESSING_SERIALIZER = RECIPE_SERIALIZERS.register("compressing", () -> CompressorRecipe.SERIALIZER);

    public static final Supplier<CreativeModeTab> TAB = CREATIVE_TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.avaritia"))
            .icon(() -> INFINITY_CATALYST.get().getDefaultInstance())
            .displayItems((parameters, output) -> ITEMS.getEntries().stream()
                    .filter(item -> item != MATTER_CLUSTER)
                    .forEach(item -> output.accept(item == INFINITY_PICKAXE ? InfinityPickaxeItem.lucky(parameters.holders()) : item.get().getDefaultInstance())))
            .build());

    public Reforge(IEventBus modEventBus, ModContainer container) {
        // Lets ordinary shaped recipes be up to 9x9. The big ones only fit in the Extreme Crafting Table.
        ShapedRecipePattern.setCraftingSize(ExtremeTableMenu.GRID_SIZE, ExtremeTableMenu.GRID_SIZE);
        // Keeps the name the file has on every other Minecraft version, so that the setting survives an update.
        container.registerConfig(ModConfig.Type.LOCAL, Grind.CONFIG, MOD_ID + "-common.toml");
        LOOT_MODIFIERS.register("world_breaker_luck", () -> WorldBreakerLuck.CODEC);
        CONDITIONS.register("grind", () -> Grind.Condition.CODEC);
        List.of(BLOCKS, ITEMS, ENTITY_TYPES, SOUNDS, BLOCK_ENTITIES, MENUS, RECIPE_TYPES, RECIPE_SERIALIZERS, CREATIVE_TABS, LOOT_MODIFIERS, CONDITIONS,
                COMPONENTS).forEach(register -> register.register(modEventBus));
        modEventBus.addListener(Reforge::registerCapabilities);
    }

    /** Lets hoppers and pipes use the machines. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Item.BLOCK, NEUTRON_COLLECTOR_ENTITY.get(), (machine, side) -> machine.automation);
        event.registerBlockEntity(Capabilities.Item.BLOCK, COMPRESSOR_ENTITY.get(), (machine, side) -> machine.automation);
    }

    private static Item.Properties infinity() {
        return new Item.Properties().rarity(CosmicRarity.PROXY.getValue()).fireResistant();
    }

    private static Supplier<Item> material(String name, Rarity rarity) {
        return ITEMS.registerItem(name, Item::new, () -> new Item.Properties().rarity(rarity));
    }

    private static Supplier<Item> glowing(String name, Rarity rarity) {
        return ITEMS.registerItem(name, CosmicItem::new, () -> new Item.Properties().rarity(rarity));
    }

    private static Supplier<Item> food(String name, Holder<MobEffect> effect) {
        return ITEMS.registerItem(name, Item::new, () -> new Item.Properties().rarity(Rarity.RARE).food(new FoodProperties.Builder()
                .nutrition(20).saturationModifier(20.0F).build(),
                Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(effect, 300, 1))).build()));
    }

    private static <T extends Entity> Supplier<EntityType<T>> entity(String name, EntityType.Builder<T> builder) {
        return ENTITY_TYPES.register(name, id -> builder.build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
    }

    private static Map<String, Supplier<Item>> singularities(String... materials) {
        Map<String, Supplier<Item>> singularities = new LinkedHashMap<>();
        for (String material : materials) {
            singularities.put(material, ITEMS.registerItem(material + "_singularity", CosmicItem::new, () -> new Item.Properties().rarity(Rarity.UNCOMMON)));
        }
        return singularities;
    }

    private static Supplier<Block> block(String name, float hardness, ResourceKey<BlockSoundSet> sound) {
        return blockWithItem(name, Block::new, BlockBehaviour.Properties.of().strength(hardness, hardness * 20.0F).sound(sound));
    }

    private static Supplier<Block> blockWithItem(String name, Function<BlockBehaviour.Properties, Block> constructor, BlockBehaviour.Properties properties) {
        Supplier<Block> block = BLOCKS.registerBlock(name, constructor, () -> properties);
        ITEMS.registerSimpleBlockItem(name, block);
        return block;
    }
}
