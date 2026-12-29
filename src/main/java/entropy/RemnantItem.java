package entropy;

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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Holds everything the Unmaker's area mode dug up. Right-click moves it into the inventory. */
public class RemnantItem extends Item {
    private static final String CONTENTS = "Contents";
    private static final String STACK = "Stack";
    private static final String AMOUNT = "Amount";
    private static final int MAX_KINDS = 64;
    private static final int TOOLTIP_LINES = 8;

    /** Amounts are kept apart from the stack because a saved stack's count only goes up to 127. */
    public record Entry(ItemStack stack, int amount) {
    }

    public RemnantItem(Properties properties) {
        super(properties);
    }

    public static List<ItemStack> bundle(List<ItemStack> drops) {
        List<Entry> merged = new ArrayList<>();
        for (ItemStack drop : drops) {
            if (!drop.isEmpty()) {
                merge(merged, drop);
            }
        }
        List<ItemStack> remnants = new ArrayList<>();
        for (int start = 0; start < merged.size(); start += MAX_KINDS) {
            ItemStack remnant = new ItemStack(Entropy.REMNANT.get());
            write(remnant, merged.subList(start, Math.min(start + MAX_KINDS, merged.size())));
            remnants.add(remnant);
        }
        return remnants;
    }

    private static void merge(List<Entry> merged, ItemStack drop) {
        for (int index = 0; index < merged.size(); index++) {
            Entry entry = merged.get(index);
            if (ItemStack.isSameItemSameTags(entry.stack(), drop)) {
                merged.set(index, new Entry(entry.stack(), entry.amount() + drop.getCount()));
                return;
            }
        }
        merged.add(new Entry(drop.copyWithCount(1), drop.getCount()));
    }

    public static List<Entry> read(ItemStack remnant) {
        List<Entry> entries = new ArrayList<>();
        if (remnant.hasTag()) {
            for (Tag tag : remnant.getTag().getList(CONTENTS, Tag.TAG_COMPOUND)) {
                CompoundTag entryTag = (CompoundTag) tag;
                entries.add(new Entry(ItemStack.of(entryTag.getCompound(STACK)), entryTag.getInt(AMOUNT)));
            }
        }
        return entries;
    }

    private static void write(ItemStack remnant, List<Entry> entries) {
        ListTag contents = new ListTag();
        for (Entry entry : entries) {
            CompoundTag entryTag = new CompoundTag();
            entryTag.put(STACK, entry.stack().save(new CompoundTag()));
            entryTag.putInt(AMOUNT, entry.amount());
            contents.add(entryTag);
        }
        remnant.getOrCreateTag().put(CONTENTS, contents);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack remnant = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(remnant);
        }
        List<Entry> leftover = new ArrayList<>();
        for (Entry entry : read(remnant)) {
            int remaining = entry.amount();
            while (remaining > 0) {
                int batch = Math.min(remaining, entry.stack().getMaxStackSize());
                ItemStack moving = entry.stack().copyWithCount(batch);
                player.getInventory().add(moving);
                int moved = batch - moving.getCount();
                remaining -= moved;
                if (moved < batch) {
                    break;
                }
            }
            if (remaining > 0) {
                leftover.add(new Entry(entry.stack(), remaining));
            }
        }
        if (leftover.isEmpty()) {
            return InteractionResultHolder.consume(ItemStack.EMPTY);
        }
        write(remnant, leftover);
        player.displayClientMessage(Component.translatable("item.entropy.remnant.full"), true);
        return InteractionResultHolder.consume(remnant);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.entropy.remnant.tooltip").withStyle(ChatFormatting.GRAY));
        List<Entry> entries = read(stack);
        for (Entry entry : entries.subList(0, Math.min(TOOLTIP_LINES, entries.size()))) {
            tooltip.add(Component.literal(entry.amount() + "x ").append(entry.stack().getHoverName()).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (entries.size() > TOOLTIP_LINES) {
            tooltip.add(Component.translatable("item.entropy.remnant.more", entries.size() - TOOLTIP_LINES).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
