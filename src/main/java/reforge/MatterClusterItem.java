package reforge;

import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.util.Constants;
import net.minecraft.world.item.Item;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraftforge.items.ItemHandlerHelper;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Holds everything a tool's area mode dug up. Right-click moves it into the inventory. */
@Mod.EventBusSubscriber(modid = Reforge.MOD_ID)
public class MatterClusterItem extends Item {
    private static final String CONTENTS = "Contents";
    private static final String STACK = "Stack";
    private static final String AMOUNT = "Amount";
    private static final int MAX_KINDS = 64;
    private static final int MAX_BYTES = 64 * 1024;
    private static final int TOOLTIP_LINES = 8;
    /** From this many items on, the picture shows a full cluster. */
    public static final int FULL_LOOK = 64 * 64;

    /** Amounts are kept apart from the stack because a saved stack's count only goes up to 127. */
    public static class Entry {
        private final ItemStack stack;
        private final int amount;

        public Entry(ItemStack stack, int amount) {
            this.stack = stack;
            this.amount = amount;
        }

        public ItemStack stack() {
            return stack;
        }

        public int amount() {
            return amount;
        }
    }

    public MatterClusterItem(Properties properties) {
        super(properties);
    }

    /**
     * Packs drops into as few Matter Clusters as the size limits allow. Items that hold other items (shulker boxes,
     * Matter Clusters) are returned loose, because nesting them could grow one item past what the game can send.
     */
    public static List<ItemStack> bundle(List<ItemStack> drops) {
        List<ItemStack> result = new ArrayList<>();
        List<Entry> merged = new ArrayList<>();
        for (ItemStack drop : drops) {
            if (drop.isEmpty()) {
                continue;
            }
            if (holdsNoItems(drop)) {
                merge(merged, drop);
            } else {
                result.add(drop);
            }
        }
        List<Entry> current = new ArrayList<>();
        int currentBytes = 0;
        for (Entry entry : merged) {
            int entryBytes = TagSize.of(entry.stack().save(new CompoundTag()));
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

    private static boolean holdsNoItems(ItemStack stack) {
        return !(stack.getItem() instanceof MatterClusterItem) && !(Block.byItem(stack.getItem()) instanceof ShulkerBoxBlock);
    }

    private static void merge(List<Entry> merged, ItemStack drop) {
        for (int index = 0; index < merged.size(); index++) {
            Entry entry = merged.get(index);
            if (ItemHandlerHelper.canItemStacksStack(entry.stack(), drop)) {
                merged.set(index, new Entry(entry.stack(), entry.amount() + drop.getCount()));
                return;
            }
        }
        merged.add(new Entry(ItemHandlerHelper.copyStackWithSize(drop, 1), drop.getCount()));
    }

    /** Picked-up clusters top up the ones already carried. */
    @SubscribeEvent
    public static void onPickup(EntityItemPickupEvent event) {
        ItemStack donor = event.getItem().getItem();
        if (!(donor.getItem() instanceof MatterClusterItem) || read(donor).isEmpty()) {
            return;
        }
        for (ItemStack carried : event.getPlayer().inventory.items) {
            if (carried.getItem() instanceof MatterClusterItem && !read(carried).isEmpty() && pour(donor, carried)) {
                donor.setCount(0);
                event.setResult(Event.Result.ALLOW);
                return;
            }
        }
    }

    /** Moves what fits from one cluster to another, and tells whether that was everything. */
    public static boolean pour(ItemStack donor, ItemStack recipient) {
        int room = FULL_LOOK - countItems(recipient);
        List<Entry> filled = new ArrayList<>(read(recipient));
        List<Entry> leftover = new ArrayList<>();
        int bytes = TagSize.of(recipient.getTag());
        for (Entry entry : read(donor)) {
            int known = -1;
            for (int index = 0; index < filled.size(); index++) {
                if (ItemHandlerHelper.canItemStacksStack(filled.get(index).stack(), entry.stack())) {
                    known = index;
                }
            }
            int entryBytes = known >= 0 ? 0 : TagSize.of(entry.stack().save(new CompoundTag()));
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
        return countItems(stack) >= FULL_LOOK ? new TranslatableComponent("item.avaritia.matter_cluster.critical") : super.getName(stack);
    }

    public static int countItems(ItemStack cluster) {
        return read(cluster).stream().mapToInt(Entry::amount).sum();
    }

    public static List<Entry> read(ItemStack cluster) {
        List<Entry> entries = new ArrayList<>();
        if (cluster.hasTag()) {
            for (Tag tag : cluster.getTag().getList(CONTENTS, Constants.NBT.TAG_COMPOUND)) {
                CompoundTag entryTag = (CompoundTag) tag;
                entries.add(new Entry(ItemStack.of(entryTag.getCompound(STACK)), entryTag.getInt(AMOUNT)));
            }
        }
        return entries;
    }

    private static void write(ItemStack cluster, List<Entry> entries) {
        ListTag contents = new ListTag();
        for (Entry entry : entries) {
            CompoundTag entryTag = new CompoundTag();
            entryTag.put(STACK, entry.stack().save(new CompoundTag()));
            entryTag.putInt(AMOUNT, entry.amount());
            contents.add(entryTag);
        }
        cluster.getOrCreateTag().put(CONTENTS, contents);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack cluster = player.getItemInHand(hand);
        if (level.isClientSide) {
            return new InteractionResultHolder<>(InteractionResult.SUCCESS, cluster);
        }
        List<Entry> leftover = new ArrayList<>();
        for (Entry entry : read(cluster)) {
            int remaining = entry.amount();
            // Checking for room first matters in creative, where adding to a full inventory deletes the item.
            while (remaining > 0 && hasRoomFor(player.inventory, entry.stack())) {
                int batch = Math.min(remaining, entry.stack().getMaxStackSize());
                ItemStack moving = ItemHandlerHelper.copyStackWithSize(entry.stack(), batch);
                player.inventory.add(moving);
                remaining -= batch - moving.getCount();
            }
            if (remaining > 0) {
                leftover.add(new Entry(entry.stack(), remaining));
            }
        }
        if (leftover.isEmpty()) {
            return new InteractionResultHolder<>(InteractionResult.SUCCESS, ItemStack.EMPTY);
        }
        write(cluster, leftover);
        player.displayClientMessage(new TranslatableComponent("item.avaritia.matter_cluster.full"), true);
        return new InteractionResultHolder<>(InteractionResult.SUCCESS, cluster);
    }

    private static boolean hasRoomFor(Inventory inventory, ItemStack stack) {
        return inventory.getFreeSlot() != -1 || inventory.getSlotWithRemainingSpace(stack) != -1;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        List<Entry> entries = read(stack);
        for (Entry entry : entries.subList(0, Math.min(TOOLTIP_LINES, entries.size()))) {
            tooltip.add(new TextComponent(entry.amount() + "x ").append(entry.stack().getHoverName()).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (entries.size() > TOOLTIP_LINES) {
            tooltip.add(new TranslatableComponent("item.avaritia.matter_cluster.more", entries.size() - TOOLTIP_LINES).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
