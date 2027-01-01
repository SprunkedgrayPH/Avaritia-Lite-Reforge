package reforge;

import com.mojang.serialization.Codec;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(Reforge.MOD_ID)
public class Reforge {
    public static final String MOD_ID = "avaritia";

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MOD_ID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, MOD_ID);
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    private static final DeferredRegister<Codec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, MOD_ID);

    public static final Rarity COSMIC = Rarity.create("COSMIC", ChatFormatting.RED);

    // Crafting tables
    public static final RegistryObject<Block> COMPRESSED_CRAFTING_TABLE = block("compressed_crafting_table", 4.0F, SoundType.WOOD);
    public static final RegistryObject<Block> DOUBLE_COMPRESSED_CRAFTING_TABLE = block("double_compressed_crafting_table", 8.0F, SoundType.WOOD);
    public static final RegistryObject<Block> EXTREME_CRAFTING_TABLE = blockWithItem("extreme_crafting_table",
            () -> new ExtremeTableBlock(BlockBehaviour.Properties.of().strength(20.0F, 1200.0F).sound(SoundType.GLASS)));

    // Machines
    public static final RegistryObject<Block> NEUTRON_COLLECTOR = blockWithItem("neutron_collector",
            () -> new MachineBlock(BlockBehaviour.Properties.of().strength(20.0F, 1200.0F).sound(SoundType.METAL), () -> Reforge.NEUTRON_COLLECTOR_ENTITY.get()));
    public static final RegistryObject<Block> COMPRESSOR = blockWithItem("neutronium_compressor",
            () -> new MachineBlock(BlockBehaviour.Properties.of().strength(20.0F, 1200.0F).sound(SoundType.METAL), () -> Reforge.COMPRESSOR_ENTITY.get()));

    // Material blocks
    public static final RegistryObject<Block> CRYSTAL_MATRIX = block("crystal_matrix", 20.0F, SoundType.GLASS);
    public static final RegistryObject<Block> NEUTRONIUM_BLOCK = block("neutronium_block", 40.0F, SoundType.METAL);
    public static final RegistryObject<Block> INFINITY_BLOCK = block("infinity_block", 60.0F, SoundType.METAL);

    // Materials
    public static final RegistryObject<Item> DIAMOND_LATTICE = material("diamond_lattice", Rarity.UNCOMMON);
    public static final RegistryObject<Item> CRYSTAL_MATRIX_INGOT = material("crystal_matrix_ingot", Rarity.RARE);
    public static final RegistryObject<Item> NEUTRON_PILE = glowing("neutron_pile", Rarity.UNCOMMON);
    public static final RegistryObject<Item> NEUTRONIUM_NUGGET = glowing("neutronium_nugget", Rarity.UNCOMMON);
    public static final RegistryObject<Item> NEUTRONIUM_INGOT = glowing("neutronium_ingot", Rarity.RARE);
    public static final RegistryObject<Item> RECORD_FRAGMENT = material("record_fragment", Rarity.COMMON);
    public static final RegistryObject<Item> INFINITY_CATALYST = glowing("infinity_catalyst", Rarity.EPIC);
    public static final RegistryObject<Item> INFINITY_INGOT = ITEMS.register("infinity_ingot", () -> new CosmicItem(infinity()));

    public static final Map<String, RegistryObject<Item>> SINGULARITIES = singularities("iron", "copper", "golden", "lapis", "redstone",
            "nether_quartz", "amethyst", "diamond", "emerald", "netherite");

    // Food and the pearl
    public static final RegistryObject<Item> ULTIMATE_STEW = food("ultimate_stew", MobEffects.REGENERATION);
    public static final RegistryObject<Item> COSMIC_MEATBALLS = food("cosmic_meatballs", MobEffects.DAMAGE_BOOST);
    public static final RegistryObject<Item> ENDEST_PEARL = ITEMS.register("endest_pearl", () -> new EndestPearlItem(new Item.Properties().rarity(Rarity.RARE)));

    /** Our own idea, not from Avaritia. */
    public static final RegistryObject<Item> PET_BLACK_HOLE = ITEMS.register("pet_black_hole", () -> new PetBlackHoleItem(new Item.Properties().rarity(Rarity.EPIC).stacksTo(1).fireResistant()));

    // Armor
    public static final RegistryObject<Item> INFINITY_HELMET = ITEMS.register("infinity_helmet", () -> new InfinityArmorItem(ArmorItem.Type.HELMET, infinity()));
    public static final RegistryObject<Item> INFINITY_BREASTPLATE = ITEMS.register("infinity_breastplate", () -> new InfinityArmorItem(ArmorItem.Type.CHESTPLATE, infinity()));
    public static final RegistryObject<Item> INFINITY_LEGGINGS = ITEMS.register("infinity_leggings", () -> new InfinityArmorItem(ArmorItem.Type.LEGGINGS, infinity()));
    public static final RegistryObject<Item> INFINITY_BOOTS = ITEMS.register("infinity_boots", () -> new InfinityArmorItem(ArmorItem.Type.BOOTS, infinity()));

    // Tools
    public static final RegistryObject<Item> SKULLFIRE_SWORD = ITEMS.register("skullfire_sword", () -> new SkullfireSwordItem(new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> INFINITY_SWORD = ITEMS.register("infinity_sword", () -> new InfinitySwordItem(infinity()));
    public static final RegistryObject<Item> INFINITY_BOW = ITEMS.register("infinity_bow", () -> new InfinityBowItem(infinity().stacksTo(1)));
    public static final RegistryObject<Item> INFINITY_PICKAXE = ITEMS.register("infinity_pickaxe", () -> new InfinityPickaxeItem(infinity()));
    public static final RegistryObject<Item> INFINITY_SHOVEL = ITEMS.register("infinity_shovel", () -> new InfinityShovelItem(infinity()));
    public static final RegistryObject<Item> INFINITY_AXE = ITEMS.register("infinity_axe", () -> new InfinityAxeItem(infinity()));
    public static final RegistryObject<Item> INFINITY_HOE = ITEMS.register("infinity_hoe", () -> new InfinityHoeItem(infinity()));
    public static final RegistryObject<Item> MATTER_CLUSTER = ITEMS.register("matter_cluster", () -> new MatterClusterItem(new Item.Properties().stacksTo(1).fireResistant()));

    public static final RegistryObject<EntityType<HeavenArrow>> HEAVEN_ARROW = ENTITY_TYPES.register("heaven_arrow",
            () -> EntityType.Builder.<HeavenArrow>of(HeavenArrow::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(1).build("heaven_arrow"));
    public static final RegistryObject<EntityType<EndestPearl>> ENDEST_PEARL_ENTITY = ENTITY_TYPES.register("endest_pearl",
            () -> EntityType.Builder.<EndestPearl>of(EndestPearl::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10).build("endest_pearl"));
    public static final RegistryObject<EntityType<GapingVoid>> GAPING_VOID = ENTITY_TYPES.register("gaping_void",
            () -> EntityType.Builder.<GapingVoid>of(GapingVoid::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).fireImmune().clientTrackingRange(16).updateInterval(1).build("gaping_void"));
    public static final RegistryObject<EntityType<PetBlackHole>> PET_BLACK_HOLE_ENTITY = ENTITY_TYPES.register("pet_black_hole",
            () -> EntityType.Builder.<PetBlackHole>of(PetBlackHole::new, MobCategory.MISC)
                    .sized(0.2F, 0.2F).fireImmune().clientTrackingRange(8).updateInterval(1).build("pet_black_hole"));

    public static final RegistryObject<SoundEvent> GAPING_VOID_SOUND = SOUNDS.register("gaping_void",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MOD_ID, "gaping_void")));

    public static final RegistryObject<BlockEntityType<ExtremeTableBlockEntity>> EXTREME_TABLE_ENTITY = BLOCK_ENTITIES.register("extreme_crafting_table",
            () -> BlockEntityType.Builder.of(ExtremeTableBlockEntity::new, EXTREME_CRAFTING_TABLE.get()).build(null));
    public static final RegistryObject<MenuType<ExtremeTableMenu>> EXTREME_TABLE_MENU = MENUS.register("extreme_crafting_table",
            () -> IForgeMenuType.create((id, inventory, data) -> new ExtremeTableMenu(id, inventory)));

    public static final RegistryObject<BlockEntityType<NeutronCollectorBlockEntity>> NEUTRON_COLLECTOR_ENTITY = BLOCK_ENTITIES.register("neutron_collector",
            () -> BlockEntityType.Builder.of(NeutronCollectorBlockEntity::new, NEUTRON_COLLECTOR.get()).build(null));
    public static final RegistryObject<BlockEntityType<CompressorBlockEntity>> COMPRESSOR_ENTITY = BLOCK_ENTITIES.register("neutronium_compressor",
            () -> BlockEntityType.Builder.of(CompressorBlockEntity::new, COMPRESSOR.get()).build(null));
    public static final RegistryObject<MenuType<MachineMenu>> NEUTRON_COLLECTOR_MENU = MENUS.register("neutron_collector",
            () -> IForgeMenuType.create((id, inventory, data) -> MachineMenu.onClient(Reforge.NEUTRON_COLLECTOR_MENU.get(), id, inventory, 1)));
    public static final RegistryObject<MenuType<MachineMenu>> COMPRESSOR_MENU = MENUS.register("neutronium_compressor",
            () -> IForgeMenuType.create((id, inventory, data) -> MachineMenu.onClient(Reforge.COMPRESSOR_MENU.get(), id, inventory, 2)));

    public static final RegistryObject<RecipeType<CompressorRecipe>> COMPRESSING = RECIPE_TYPES.register("compressing",
            () -> RecipeType.simple(new ResourceLocation(MOD_ID, "compressing")));
    public static final RegistryObject<RecipeSerializer<CompressorRecipe>> COMPRESSING_SERIALIZER = RECIPE_SERIALIZERS.register("compressing", CompressorRecipe.Serializer::new);

    public static final RegistryObject<CreativeModeTab> TAB = CREATIVE_TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.avaritia"))
            .icon(() -> INFINITY_CATALYST.get().getDefaultInstance())
            .displayItems((parameters, output) -> ITEMS.getEntries().stream()
                    .filter(item -> item != MATTER_CLUSTER)
                    .forEach(item -> output.accept(item.get().getDefaultInstance())))
            .build());

    public Reforge(FMLJavaModLoadingContext context) {
        // Lets ordinary shaped recipes be up to 9x9. The big ones only fit in the Extreme Crafting Table.
        ShapedRecipe.setCraftingSize(ExtremeTableMenu.GRID_SIZE, ExtremeTableMenu.GRID_SIZE);
        CraftingHelper.register(new Grind.Condition.Serializer());
        context.registerConfig(ModConfig.Type.COMMON, Grind.CONFIG);
        LOOT_MODIFIERS.register("world_breaker_luck", () -> WorldBreakerLuck.CODEC);
        IEventBus modEventBus = context.getModEventBus();
        List.of(BLOCKS, ITEMS, ENTITY_TYPES, SOUNDS, BLOCK_ENTITIES, MENUS, RECIPE_TYPES, RECIPE_SERIALIZERS, CREATIVE_TABS, LOOT_MODIFIERS).forEach(register -> register.register(modEventBus));
        OldWorlds.register(modEventBus);
    }

    private static Item.Properties infinity() {
        return new Item.Properties().rarity(COSMIC).fireResistant();
    }

    private static RegistryObject<Item> material(String name, Rarity rarity) {
        return ITEMS.register(name, () -> new Item(new Item.Properties().rarity(rarity)));
    }

    private static RegistryObject<Item> glowing(String name, Rarity rarity) {
        return ITEMS.register(name, () -> new CosmicItem(new Item.Properties().rarity(rarity)));
    }

    private static RegistryObject<Item> food(String name, MobEffect effect) {
        return ITEMS.register(name, () -> new Item(new Item.Properties().rarity(Rarity.RARE).food(new FoodProperties.Builder()
                .nutrition(20).saturationMod(20.0F).effect(() -> new MobEffectInstance(effect, 300, 1), 1.0F).build())));
    }

    private static Map<String, RegistryObject<Item>> singularities(String... materials) {
        Map<String, RegistryObject<Item>> singularities = new LinkedHashMap<>();
        for (String material : materials) {
            singularities.put(material, ITEMS.register(material + "_singularity", () -> new CosmicItem(new Item.Properties().rarity(Rarity.UNCOMMON))));
        }
        return singularities;
    }

    private static RegistryObject<Block> block(String name, float hardness, SoundType sound) {
        return blockWithItem(name, () -> new Block(BlockBehaviour.Properties.of().strength(hardness, hardness * 20.0F).sound(sound)));
    }

    private static RegistryObject<Block> blockWithItem(String name, Supplier<Block> supplier) {
        RegistryObject<Block> block = BLOCKS.register(name, supplier);
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }
}
