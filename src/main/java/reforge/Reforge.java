package reforge;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

import com.mojang.serialization.Codec;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class Reforge implements ModInitializer {
    public static final String MOD_ID = "avaritia";

    public static final Registrar<Block> BLOCKS = new Registrar<>(BuiltInRegistries.BLOCK);
    public static final Registrar<Item> ITEMS = new Registrar<>(BuiltInRegistries.ITEM);
    public static final Registrar<EntityType<?>> ENTITY_TYPES = new Registrar<>(BuiltInRegistries.ENTITY_TYPE);
    public static final Registrar<SoundEvent> SOUNDS = new Registrar<>(BuiltInRegistries.SOUND_EVENT);
    public static final Registrar<BlockEntityType<?>> BLOCK_ENTITIES = new Registrar<>(BuiltInRegistries.BLOCK_ENTITY_TYPE);
    public static final Registrar<MenuType<?>> MENUS = new Registrar<>(BuiltInRegistries.MENU);
    public static final Registrar<RecipeType<?>> RECIPE_TYPES = new Registrar<>(BuiltInRegistries.RECIPE_TYPE);
    public static final Registrar<RecipeSerializer<?>> RECIPE_SERIALIZERS = new Registrar<>(BuiltInRegistries.RECIPE_SERIALIZER);
    public static final Registrar<CreativeModeTab> CREATIVE_TABS = new Registrar<>(BuiltInRegistries.CREATIVE_MODE_TAB);

    private static final Registrar<DataComponentType<?>> COMPONENTS = new Registrar<>(BuiltInRegistries.DATA_COMPONENT_TYPE);

    /** Items whose names are red, which none of the game's own rarities are. */
    private static final Set<Item> COSMIC = new HashSet<>();

    // What our items remember
    public static final Supplier<DataComponentType<Boolean>> AREA_MODE = COMPONENTS.register("area_mode",
            () -> DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());
    public static final Supplier<DataComponentType<List<MatterClusterItem.Entry>>> CLUSTER_CONTENTS = COMPONENTS.register("cluster_contents",
            () -> DataComponentType.<List<MatterClusterItem.Entry>>builder().persistent(MatterClusterItem.Entry.CODEC.listOf()).networkSynchronized(MatterClusterItem.Entry.STREAM_CODEC.apply(ByteBufCodecs.list())).build());
    public static final Supplier<DataComponentType<CustomData>> PET = COMPONENTS.register("pet",
            () -> DataComponentType.<CustomData>builder().persistent(CustomData.CODEC).networkSynchronized(CustomData.STREAM_CODEC).build());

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
    public static final Supplier<Item> INFINITY_INGOT = cosmic("infinity_ingot", Item::new);

    public static final Map<String, Supplier<Item>> SINGULARITIES = singularities("iron", "copper", "golden", "lapis", "redstone",
            "nether_quartz", "amethyst", "diamond", "emerald", "netherite");

    // Food and the pearl
    public static final Supplier<Item> ULTIMATE_STEW = food("ultimate_stew", MobEffects.REGENERATION);
    public static final Supplier<Item> COSMIC_MEATBALLS = food("cosmic_meatballs", MobEffects.STRENGTH);
    public static final Supplier<Item> ENDEST_PEARL = item("endest_pearl", EndestPearlItem::new, new Item.Properties().rarity(Rarity.RARE));

    /** Our own idea, not from Avaritia. */
    public static final Supplier<Item> PET_BLACK_HOLE = item("pet_black_hole", PetBlackHoleItem::new, new Item.Properties().rarity(Rarity.EPIC).stacksTo(1).fireResistant());

    // Armor
    public static final Supplier<Item> INFINITY_HELMET = cosmic("infinity_helmet", properties -> new InfinityArmorItem(ArmorType.HELMET, properties));
    public static final Supplier<Item> INFINITY_BREASTPLATE = cosmic("infinity_breastplate", properties -> new InfinityArmorItem(ArmorType.CHESTPLATE, properties));
    public static final Supplier<Item> INFINITY_LEGGINGS = cosmic("infinity_leggings", properties -> new InfinityArmorItem(ArmorType.LEGGINGS, properties));
    public static final Supplier<Item> INFINITY_BOOTS = cosmic("infinity_boots", properties -> new InfinityArmorItem(ArmorType.BOOTS, properties));

    // Tools
    public static final Supplier<Item> SKULLFIRE_SWORD = item("skullfire_sword", SkullfireSwordItem::new, new Item.Properties().rarity(Rarity.EPIC));
    public static final Supplier<Item> INFINITY_SWORD = cosmic("infinity_sword", InfinitySwordItem::new);
    public static final Supplier<Item> INFINITY_BOW = cosmic("infinity_bow", properties -> new InfinityBowItem(properties.stacksTo(1)));
    public static final Supplier<Item> INFINITY_PICKAXE = cosmic("infinity_pickaxe", InfinityPickaxeItem::new);
    public static final Supplier<Item> INFINITY_SHOVEL = cosmic("infinity_shovel", InfinityShovelItem::new);
    public static final Supplier<Item> INFINITY_AXE = cosmic("infinity_axe", InfinityAxeItem::new);
    public static final Supplier<Item> INFINITY_HOE = cosmic("infinity_hoe", InfinityHoeItem::new);
    public static final Supplier<Item> MATTER_CLUSTER = item("matter_cluster", MatterClusterItem::new, new Item.Properties().stacksTo(1).fireResistant());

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
            () -> FabricBlockEntityTypeBuilder.create(ExtremeTableBlockEntity::new, EXTREME_CRAFTING_TABLE.get()).build());
    public static final Supplier<MenuType<ExtremeTableMenu>> EXTREME_TABLE_MENU = MENUS.register("extreme_crafting_table",
            () -> new MenuType<>(ExtremeTableMenu::new, FeatureFlags.VANILLA_SET));

    public static final Supplier<BlockEntityType<NeutronCollectorBlockEntity>> NEUTRON_COLLECTOR_ENTITY = BLOCK_ENTITIES.register("neutron_collector",
            () -> FabricBlockEntityTypeBuilder.create(NeutronCollectorBlockEntity::new, NEUTRON_COLLECTOR.get()).build());
    public static final Supplier<BlockEntityType<CompressorBlockEntity>> COMPRESSOR_ENTITY = BLOCK_ENTITIES.register("neutronium_compressor",
            () -> FabricBlockEntityTypeBuilder.create(CompressorBlockEntity::new, COMPRESSOR.get()).build());
    public static final Supplier<MenuType<MachineMenu>> NEUTRON_COLLECTOR_MENU = MENUS.register("neutron_collector",
            () -> new MenuType<>((id, inventory) -> MachineMenu.onClient(Reforge.NEUTRON_COLLECTOR_MENU.get(), id, inventory, 1), FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<MachineMenu>> COMPRESSOR_MENU = MENUS.register("neutronium_compressor",
            () -> new MenuType<>((id, inventory) -> MachineMenu.onClient(Reforge.COMPRESSOR_MENU.get(), id, inventory, 2), FeatureFlags.VANILLA_SET));

    public static final Supplier<RecipeType<CompressorRecipe>> COMPRESSING = RECIPE_TYPES.register("compressing",
            () -> new RecipeType<>() { });
    public static final Supplier<RecipeSerializer<CompressorRecipe>> COMPRESSING_SERIALIZER = RECIPE_SERIALIZERS.register("compressing", () -> CompressorRecipe.SERIALIZER);

    public static final Supplier<CreativeModeTab> TAB = CREATIVE_TABS.register("main", () -> FabricCreativeModeTab.builder()
            .title(Component.translatable("itemGroup.avaritia"))
            .icon(() -> INFINITY_CATALYST.get().getDefaultInstance())
            .displayItems((parameters, output) -> ITEMS.getEntries().stream()
                    .filter(item -> item != MATTER_CLUSTER)
                    .forEach(item -> output.accept(item == INFINITY_PICKAXE ? InfinityPickaxeItem.lucky(parameters.holders()) : item.get().getDefaultInstance())))
            .build());

    @Override
    public void onInitialize() {
        List.of(COMPONENTS, BLOCKS, ITEMS, ENTITY_TYPES, SOUNDS, BLOCK_ENTITIES, MENUS, RECIPE_TYPES, RECIPE_SERIALIZERS, CREATIVE_TABS).forEach(Registrar::registerAll);
        ResourceConditions.register(Grind.Condition.TYPE);
        PayloadTypeRegistry.clientboundPlay().register(CompressorRecipe.Sync.TYPE, CompressorRecipe.Sync.CODEC);

        PlayerBlockBreakEvents.BEFORE.register(AreaMining::beforeBreak);
        PlayerBlockBreakEvents.AFTER.register(Advancements::onBreak);
        AttackBlockCallback.EVENT.register(InfinityPickaxeItem::onLeftClickBlock);
        AttackEntityCallback.EVENT.register(InfinitySwordItem::onAttack);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(InfinitySwordItem::allowDamage);
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(InfinityArmorItem::allowDamage);
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register(CompressorRecipe::sendToClient);
        ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register(PetBlackHole::onChangedDimension);
    }

    public static boolean isCosmic(ItemStack stack) {
        return COSMIC.contains(stack.getItem());
    }

    private static Supplier<Item> item(String name, Function<Item.Properties, Item> constructor, Item.Properties properties) {
        return ITEMS.register(name, key -> constructor.apply(properties.setId(key)));
    }

    private static Supplier<Item> cosmic(String name, Function<Item.Properties, Item> constructor) {
        return item(name, properties -> {
            Item item = constructor.apply(properties);
            COSMIC.add(item);
            return item;
        }, new Item.Properties().rarity(Rarity.EPIC).fireResistant());
    }

    private static Supplier<Item> material(String name, Rarity rarity) {
        return item(name, Item::new, new Item.Properties().rarity(rarity));
    }

    private static Supplier<Item> glowing(String name, Rarity rarity) {
        return item(name, Item::new, new Item.Properties().rarity(rarity));
    }

    private static Supplier<Item> food(String name, Holder<MobEffect> effect) {
        return item(name, Item::new, new Item.Properties().rarity(Rarity.RARE).food(new FoodProperties.Builder()
                .nutrition(20).saturationModifier(20.0F).build(),
                Consumables.defaultFood().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(effect, 300, 1))).build()));
    }

    private static <T extends Entity> Supplier<EntityType<T>> entity(String name, EntityType.Builder<T> builder) {
        return ENTITY_TYPES.register(name, key -> builder.build(key));
    }

    private static Map<String, Supplier<Item>> singularities(String... materials) {
        Map<String, Supplier<Item>> singularities = new LinkedHashMap<>();
        for (String material : materials) {
            singularities.put(material, item(material + "_singularity", Item::new, new Item.Properties().rarity(Rarity.UNCOMMON)));
        }
        return singularities;
    }

    private static Supplier<Block> block(String name, float hardness, ResourceKey<BlockSoundSet> sound) {
        return blockWithItem(name, Block::new, BlockBehaviour.Properties.of().strength(hardness, hardness * 20.0F).sound(sound));
    }

    private static Supplier<Block> blockWithItem(String name, Function<BlockBehaviour.Properties, Block> constructor, BlockBehaviour.Properties properties) {
        Supplier<Block> block = BLOCKS.register(name, key -> constructor.apply(properties.setId(key)));
        item(name, itemProperties -> new BlockItem(block.get(), itemProperties), new Item.Properties().useBlockDescriptionPrefix());
        return block;
    }
}
