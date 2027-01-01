package reforge;

import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.TriState;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.core.HolderLookup;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;


import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/** Holds everything a tool's area mode dug up. Right-click moves it into the inventory. */
@EventBusSubscriber(modid = Reforge.MOD_ID)
public class MatterClusterItem extends CosmicItem {
    private static final int MAX_KINDS = 64;
    private static final int MAX_BYTES = 64 * 1024;
    private static final int TOOLTIP_LINES = 8;
    /** From this many items on, the picture shows a full cluster. */
    public static final int FULL_LOOK = 64 * 64;

    /** Amounts are kept apart from the stack because a stack's count only goes up to 99. */
    public record Entry(ItemStack stack, int amount) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ItemStack.SINGLE_ITEM_CODEC.fieldOf("stack").forGetter(Entry::stack),
                ExtraCodecs.POSITIVE_INT.fieldOf("amount").forGetter(Entry::amount)).apply(instance, Entry::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                ItemStack.STREAM_CODEC, Entry::stack, ByteBufCodecs.VAR_INT, Entry::amount, Entry::new);

        /** Stacks don't compare by what they hold, but the game wants to know when a cluster changed. */
        @Override
        public boolean equals(Object other) {
            return other instanceof Entry entry && amount == entry.amount && ItemStack.matches(stack, entry.stack);
        }

        @Override
        public int hashCode() {
            return 31 * ItemStack.hashItemAndComponents(stack) + amount;
        }

        int bytes(HolderLookup.Provider registries) {
            return ItemStack.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), stack).getOrThrow().sizeInBytes();
        }
    }

    public MatterClusterItem(Properties properties) {
        super(properties);
    }

    /**
     * Packs drops into as few Matter Clusters as the size limits allow. Items that hold other items (shulker boxes,
     * Matter Clusters) are returned loose, because nesting them could grow one item past what the game can send.
     */
    public static List<ItemStack> bundle(List<ItemStack> drops, HolderLookup.Provider registries) {
        List<ItemStack> result = new ArrayList<>();
        List<Entry> merged = new ArrayList<>();
        for (ItemStack drop : drops) {
            if (drop.isEmpty()) {
                continue;
            }
            if (drop.getItem().canFitInsideContainerItems()) {
                merge(merged, drop);
            } else {
                result.add(drop);
            }
        }
        List<Entry> current = new ArrayList<>();
        int currentBytes = 0;
        for (Entry entry : merged) {
            int entryBytes = entry.bytes(registries);
            if (!current.isEmpty() && (current.size() == MAX_KINDS || currentBytes + entryBytes > MAX_BYTES)) {
                result.add(clusterOf(current));
                current.clear();
                currentBytes = 0;
            }
            current.add(entry);
            currentBytes += entryBytes;
        }
        if (!current.isEmpty()) {
            result.add(clusterOf(current));
        }
        return result;
    }

    private static ItemStack clusterOf(List<Entry> entries) {
        ItemStack cluster = new ItemStack(Reforge.MATTER_CLUSTER.get());
        write(cluster, entries);
        return cluster;
    }

    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    private static void merge(List<Entry> merged, ItemStack drop) {
        for (int index = 0; index < merged.size(); index++) {
            Entry entry = merged.get(index);
            if (ItemStack.isSameItemSameComponents(entry.stack(), drop)) {
                merged.set(index, new Entry(entry.stack(), entry.amount() + drop.getCount()));
                return;
            }
        }
        merged.add(new Entry(drop.copyWithCount(1), drop.getCount()));
    }

    /** Picked-up clusters top up the ones already carried. */
    @SubscribeEvent
    public static void onPickup(ItemEntityPickupEvent.Pre event) {
        ItemStack donor = event.getItemEntity().getItem();
        if (!(donor.getItem() instanceof MatterClusterItem) || read(donor).isEmpty()) {
            return;
        }
        for (ItemStack carried : event.getPlayer().getInventory().getNonEquipmentItems()) {
            if (carried.getItem() instanceof MatterClusterItem && !read(carried).isEmpty() && pour(donor, carried, event.getPlayer().registryAccess())) {
                event.getPlayer().take(event.getItemEntity(), 1);
                event.getItemEntity().discard();
                event.setCanPickup(TriState.FALSE);
                return;
            }
        }
    }

    /** Moves what fits from one cluster to another, and tells whether that was everything. */
    public static boolean pour(ItemStack donor, ItemStack recipient, HolderLookup.Provider registries) {
        int room = FULL_LOOK - countItems(recipient);
        List<Entry> filled = new ArrayList<>(read(recipient));
        List<Entry> leftover = new ArrayList<>();
        int bytes = filled.stream().mapToInt(entry -> entry.bytes(registries)).sum();
        for (Entry entry : read(donor)) {
            int known = -1;
            for (int index = 0; index < filled.size(); index++) {
                if (ItemStack.isSameItemSameComponents(filled.get(index).stack(), entry.stack())) {
                    known = index;
                }
            }
            int entryBytes = known >= 0 ? 0 : entry.bytes(registries);
            boolean fits = known >= 0 || filled.size() < MAX_KINDS && bytes + entryBytes <= MAX_BYTES;
            int moving = fits ? Math.max(0, Math.min(room, entry.amount())) : 0;
            if (moving > 0) {
                room -= moving;
                bytes += entryBytes;
                if (known >= 0) {
                    filled.set(known, new Entry(entry.stack(), filled.get(known).amount() + moving));
                } else {
                    filled.add(new Entry(entry.stack(), moving));
                }
            }
            if (moving < entry.amount()) {
                leftover.add(new Entry(entry.stack(), entry.amount() - moving));
            }
        }
        write(recipient, filled);
        write(donor, leftover);
        return leftover.isEmpty();
    }

    @Override
    public Component getName(ItemStack stack) {
        return countItems(stack) >= FULL_LOOK ? Component.translatable("item.avaritia.matter_cluster.critical") : super.getName(stack);
    }

    public static int countItems(ItemStack cluster) {
        return read(cluster).stream().mapToInt(Entry::amount).sum();
    }

    public static List<Entry> read(ItemStack cluster) {
        return cluster.getOrDefault(Reforge.CLUSTER_CONTENTS.get(), List.of());
    }

    private static void write(ItemStack cluster, List<Entry> entries) {
        cluster.set(Reforge.CLUSTER_CONTENTS.get(), List.copyOf(entries));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack cluster = player.getItemInHand(hand);
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        List<Entry> leftover = new ArrayList<>();
        for (Entry entry : read(cluster)) {
            int remaining = entry.amount();
            // Checking for room first matters in creative, where adding to a full inventory deletes the item.
            while (remaining > 0 && hasRoomFor(player.getInventory(), entry.stack())) {
                int batch = Math.min(remaining, entry.stack().getMaxStackSize());
                ItemStack moving = entry.stack().copyWithCount(batch);
                player.getInventory().add(moving);
                remaining -= batch - moving.getCount();
            }
            if (remaining > 0) {
                leftover.add(new Entry(entry.stack(), remaining));
            }
        }
        if (leftover.isEmpty()) {
            return InteractionResult.CONSUME.heldItemTransformedTo(ItemStack.EMPTY);
        }
        write(cluster, leftover);
        player.displayClientMessage(Component.translatable("item.avaritia.matter_cluster.full"), true);
        return InteractionResult.CONSUME;
    }

    private static boolean hasRoomFor(Inventory inventory, ItemStack stack) {
        return inventory.getFreeSlot() != -1 || inventory.getSlotWithRemainingSpace(stack) != -1;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        List<Entry> entries = read(stack);
        for (Entry entry : entries.subList(0, Math.min(TOOLTIP_LINES, entries.size()))) {
            tooltip.accept(Component.literal(entry.amount() + "x ").append(entry.stack().getHoverName()).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (entries.size() > TOOLTIP_LINES) {
            tooltip.accept(Component.translatable("item.avaritia.matter_cluster.more", entries.size() - TOOLTIP_LINES).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
