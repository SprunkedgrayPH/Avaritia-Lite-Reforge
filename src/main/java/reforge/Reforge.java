package reforge;

import reforge.client.CosmicRenderer;
import java.util.Arrays;
import net.minecraftforge.fml.ModLoadingContext;
import com.google.common.base.Suppliers;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.potion.Effect;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EntityClassification;
import net.minecraft.item.Food;
import net.minecraft.inventory.container.ContainerType;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.Rarity;
import net.minecraft.item.crafting.IRecipeSerializer;
import net.minecraft.item.crafting.IRecipeType;
import net.minecraft.item.crafting.ShapedRecipe;
import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.material.Material;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.extensions.IForgeContainerType;
import net.minecraftforge.common.loot.GlobalLootModifierSerializer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemGroup;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.fml.RegistryObject;

@Mod(Reforge.MOD_ID)
public class Reforge {
    public static final String MOD_ID = "avaritia";

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITIES, MOD_ID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, MOD_ID);
    public static final DeferredRegister<TileEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.TILE_ENTITIES, MOD_ID);
    public static final DeferredRegister<ContainerType<?>> MENUS = DeferredRegister.create(ForgeRegistries.CONTAINERS, MOD_ID);
    public static final DeferredRegister<IRecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, MOD_ID);

    private static final DeferredRegister<GlobalLootModifierSerializer<?>> LOOT_MODIFIERS =
            DeferredRegister.create(ForgeRegistries.LOOT_MODIFIER_SERIALIZERS, MOD_ID);

    private static final ItemGroup TAB = new ItemGroup(MOD_ID) {
        @Override
        public ItemStack makeIcon() {
            return INFINITY_CATALYST.get().getDefaultInstance();
        }
    };

    public static final Rarity COSMIC = Rarity.create("COSMIC", TextFormatting.RED);

    // Crafting tables
    public static final RegistryObject<Block> COMPRESSED_CRAFTING_TABLE = block("compressed_crafting_table", Material.WOOD, 4.0F, SoundType.WOOD);
    public static final RegistryObject<Block> DOUBLE_COMPRESSED_CRAFTING_TABLE = block("double_compressed_crafting_table", Material.WOOD, 8.0F, SoundType.WOOD);
    public static final RegistryObject<Block> EXTREME_CRAFTING_TABLE = blockWithItem("extreme_crafting_table",
            () -> new ExtremeTableBlock(AbstractBlock.Properties.of(Material.METAL).strength(20.0F, 1200.0F).sound(SoundType.GLASS)));

    // Machines
    public static final RegistryObject<Block> NEUTRON_COLLECTOR = blockWithItem("neutron_collector",
            () -> new MachineBlock(AbstractBlock.Properties.of(Material.METAL).strength(20.0F, 1200.0F).sound(SoundType.METAL), () -> Reforge.NEUTRON_COLLECTOR_ENTITY.get()));
    public static final RegistryObject<Block> COMPRESSOR = blockWithItem("neutronium_compressor",
            () -> new MachineBlock(AbstractBlock.Properties.of(Material.METAL).strength(20.0F, 1200.0F).sound(SoundType.METAL), () -> Reforge.COMPRESSOR_ENTITY.get()));

    // Material blocks
    public static final RegistryObject<Block> CRYSTAL_MATRIX = block("crystal_matrix", Material.METAL, 20.0F, SoundType.GLASS);
    public static final RegistryObject<Block> NEUTRONIUM_BLOCK = block("neutronium_block", Material.METAL, 40.0F, SoundType.METAL);
    public static final RegistryObject<Block> INFINITY_BLOCK = block("infinity_block", Material.METAL, 60.0F, SoundType.METAL);

    // Materials
    public static final RegistryObject<Item> DIAMOND_LATTICE = material("diamond_lattice", Rarity.UNCOMMON);
    public static final RegistryObject<Item> CRYSTAL_MATRIX_INGOT = material("crystal_matrix_ingot", Rarity.RARE);
    public static final RegistryObject<Item> NEUTRON_PILE = glowing("neutron_pile", Rarity.UNCOMMON);
    public static final RegistryObject<Item> NEUTRONIUM_NUGGET = glowing("neutronium_nugget", Rarity.UNCOMMON);
    public static final RegistryObject<Item> NEUTRONIUM_INGOT = glowing("neutronium_ingot", Rarity.RARE);
    public static final RegistryObject<Item> RECORD_FRAGMENT = material("record_fragment", Rarity.COMMON);
    public static final RegistryObject<Item> INFINITY_CATALYST = glowing("infinity_catalyst", Rarity.EPIC);
    public static final RegistryObject<Item> INFINITY_INGOT = ITEMS.register("infinity_ingot", () -> new Item(infinity()));

    public static final Map<String, RegistryObject<Item>> SINGULARITIES = singularities("iron", "golden", "lapis", "redstone", "nether_quartz",
            "diamond", "emerald", "netherite");

    // Food and the pearl
    public static final RegistryObject<Item> ULTIMATE_STEW = food("ultimate_stew", Effects.REGENERATION);
    public static final RegistryObject<Item> COSMIC_MEATBALLS = food("cosmic_meatballs", Effects.DAMAGE_BOOST);
    public static final RegistryObject<Item> ENDEST_PEARL = ITEMS.register("endest_pearl", () -> new EndestPearlItem(cosmic(properties().rarity(Rarity.RARE))));

    /** Our own idea, not from Avaritia. */
    public static final RegistryObject<Item> PET_BLACK_HOLE = ITEMS.register("pet_black_hole", () -> new PetBlackHoleItem(properties().rarity(Rarity.EPIC).stacksTo(1).fireResistant()));

    // Armor
    public static final RegistryObject<Item> INFINITY_HELMET = ITEMS.register("infinity_helmet", () -> new InfinityArmorItem(EquipmentSlotType.HEAD, infinity()));
    public static final RegistryObject<Item> INFINITY_BREASTPLATE = ITEMS.register("infinity_breastplate", () -> new InfinityArmorItem(EquipmentSlotType.CHEST, infinity()));
    public static final RegistryObject<Item> INFINITY_LEGGINGS = ITEMS.register("infinity_leggings", () -> new InfinityArmorItem(EquipmentSlotType.LEGS, infinity()));
    public static final RegistryObject<Item> INFINITY_BOOTS = ITEMS.register("infinity_boots", () -> new InfinityArmorItem(EquipmentSlotType.FEET, infinity()));

    // Tools
    public static final RegistryObject<Item> SKULLFIRE_SWORD = ITEMS.register("skullfire_sword", () -> new SkullfireSwordItem(properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> INFINITY_SWORD = ITEMS.register("infinity_sword", () -> new InfinitySwordItem(infinity()));
    public static final RegistryObject<Item> INFINITY_BOW = ITEMS.register("infinity_bow", () -> new InfinityBowItem(infinity().stacksTo(1)));
    public static final RegistryObject<Item> INFINITY_PICKAXE = ITEMS.register("infinity_pickaxe", () -> new InfinityPickaxeItem(infinity()));
    public static final RegistryObject<Item> INFINITY_SHOVEL = ITEMS.register("infinity_shovel", () -> new InfinityShovelItem(infinity()));
    public static final RegistryObject<Item> INFINITY_AXE = ITEMS.register("infinity_axe", () -> new InfinityAxeItem(infinity()));
    public static final RegistryObject<Item> INFINITY_HOE = ITEMS.register("infinity_hoe", () -> new InfinityHoeItem(infinity()));
    public static final RegistryObject<Item> MATTER_CLUSTER = ITEMS.register("matter_cluster", () -> new MatterClusterItem(cosmic(new Item.Properties().stacksTo(1).fireResistant())));

    public static final RegistryObject<EntityType<HeavenArrow>> HEAVEN_ARROW = ENTITY_TYPES.register("heaven_arrow",
            () -> EntityType.Builder.<HeavenArrow>of(HeavenArrow::new, EntityClassification.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(1).build("heaven_arrow"));
    public static final RegistryObject<EntityType<EndestPearl>> ENDEST_PEARL_ENTITY = ENTITY_TYPES.register("endest_pearl",
            () -> EntityType.Builder.<EndestPearl>of(EndestPearl::new, EntityClassification.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10).build("endest_pearl"));
    public static final RegistryObject<EntityType<GapingVoid>> GAPING_VOID = ENTITY_TYPES.register("gaping_void",
            () -> EntityType.Builder.<GapingVoid>of(GapingVoid::new, EntityClassification.MISC)
                    .sized(0.1F, 0.1F).fireImmune().clientTrackingRange(16).updateInterval(1).build("gaping_void"));
    public static final RegistryObject<EntityType<PetBlackHole>> PET_BLACK_HOLE_ENTITY = ENTITY_TYPES.register("pet_black_hole",
            () -> EntityType.Builder.<PetBlackHole>of(PetBlackHole::new, EntityClassification.MISC)
                    .sized(0.2F, 0.2F).fireImmune().clientTrackingRange(8).updateInterval(1).build("pet_black_hole"));

    public static final RegistryObject<SoundEvent> GAPING_VOID_SOUND = SOUNDS.register("gaping_void",
            () -> new SoundEvent(new ResourceLocation(MOD_ID, "gaping_void")));

    public static final RegistryObject<TileEntityType<ExtremeTableBlockEntity>> EXTREME_TABLE_ENTITY = BLOCK_ENTITIES.register("extreme_crafting_table",
            () -> TileEntityType.Builder.of(ExtremeTableBlockEntity::new, EXTREME_CRAFTING_TABLE.get()).build(null));
    public static final RegistryObject<ContainerType<ExtremeTableMenu>> EXTREME_TABLE_MENU = MENUS.register("extreme_crafting_table",
            () -> IForgeContainerType.create((id, inventory, data) -> new ExtremeTableMenu(id, inventory)));

    public static final RegistryObject<TileEntityType<NeutronCollectorBlockEntity>> NEUTRON_COLLECTOR_ENTITY = BLOCK_ENTITIES.register("neutron_collector",
            () -> TileEntityType.Builder.of(NeutronCollectorBlockEntity::new, NEUTRON_COLLECTOR.get()).build(null));
    public static final RegistryObject<TileEntityType<CompressorBlockEntity>> COMPRESSOR_ENTITY = BLOCK_ENTITIES.register("neutronium_compressor",
            () -> TileEntityType.Builder.of(CompressorBlockEntity::new, COMPRESSOR.get()).build(null));
    public static final RegistryObject<ContainerType<MachineMenu>> NEUTRON_COLLECTOR_MENU = MENUS.register("neutron_collector",
            () -> IForgeContainerType.create((id, inventory, data) -> MachineMenu.onClient(Reforge.NEUTRON_COLLECTOR_MENU.get(), id, inventory, 1)));
    public static final RegistryObject<ContainerType<MachineMenu>> COMPRESSOR_MENU = MENUS.register("neutronium_compressor",
            () -> IForgeContainerType.create((id, inventory, data) -> MachineMenu.onClient(Reforge.COMPRESSOR_MENU.get(), id, inventory, 2)));

    public static final Supplier<IRecipeType<CompressorRecipe>> COMPRESSING = Suppliers.memoize(() -> IRecipeType.register(MOD_ID + ":compressing"));
    public static final RegistryObject<IRecipeSerializer<CompressorRecipe>> COMPRESSING_SERIALIZER = RECIPE_SERIALIZERS.register("compressing", () -> {
        // Recipe types have no registration of their own in this version, so this one goes along with its serializer.
        COMPRESSING.get();
        return new CompressorRecipe.Serializer();
    });

    public Reforge() {
        // Lets ordinary shaped recipes be up to 9x9. The big ones only fit in the Extreme Crafting Table.
        ShapedRecipe.setCraftingSize(ExtremeTableMenu.GRID_SIZE, ExtremeTableMenu.GRID_SIZE);
        CraftingHelper.register(new Grind.Condition.Serializer());
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Grind.CONFIG);
        LOOT_MODIFIERS.register("world_breaker_luck", WorldBreakerLuck.Serializer::new);
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        Arrays.asList(BLOCKS, ITEMS, ENTITY_TYPES, SOUNDS, BLOCK_ENTITIES, MENUS, RECIPE_SERIALIZERS, LOOT_MODIFIERS).forEach(register -> register.register(modEventBus));
    }

    private static Item.Properties properties() {
        return new Item.Properties().tab(TAB);
    }

    private static Item.Properties infinity() {
        return cosmic(properties().rarity(COSMIC).fireResistant());
    }

    /** Lets {@link CosmicRenderer} draw the item, if its model asks for that. */
    private static Item.Properties cosmic(Item.Properties properties) {
        return properties.setISTER(() -> CosmicRenderer::instance);
    }

    private static RegistryObject<Item> material(String name, Rarity rarity) {
        return ITEMS.register(name, () -> new Item(properties().rarity(rarity)));
    }

    private static RegistryObject<Item> glowing(String name, Rarity rarity) {
        return ITEMS.register(name, () -> new Item(cosmic(properties().rarity(rarity))));
    }

    private static RegistryObject<Item> food(String name, Effect effect) {
        return ITEMS.register(name, () -> new Item(properties().rarity(Rarity.RARE).food(new Food.Builder()
                .nutrition(20).saturationMod(20.0F).effect(() -> new EffectInstance(effect, 300, 1), 1.0F).build())));
    }

    private static Map<String, RegistryObject<Item>> singularities(String... materials) {
        Map<String, RegistryObject<Item>> singularities = new LinkedHashMap<>();
        for (String material : materials) {
            singularities.put(material, ITEMS.register(material + "_singularity", () -> new Item(cosmic(properties().rarity(Rarity.UNCOMMON)))));
        }
        return singularities;
    }

    private static RegistryObject<Block> block(String name, Material material, float hardness, SoundType sound) {
        return blockWithItem(name, () -> new Block(AbstractBlock.Properties.of(material).strength(hardness, hardness * 20.0F).sound(sound)));
    }

    private static RegistryObject<Block> blockWithItem(String name, Supplier<Block> supplier) {
        RegistryObject<Block> block = BLOCKS.register(name, supplier);
        ITEMS.register(name, () -> new BlockItem(block.get(), properties()));
        return block;
    }
}
