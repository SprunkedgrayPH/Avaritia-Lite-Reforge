package reforge;

import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.ShortTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

/** How much of the game's limit on item data a tag uses up. Later versions can tell you themselves. */
final class TagSize {
    private TagSize() {
    }

    static int of(Tag tag) {
        if (tag instanceof CompoundTag) {
            CompoundTag compound = (CompoundTag) tag;
            return 48 + compound.getAllKeys().stream().mapToInt(key -> 64 + 2 * key.length() + of(compound.get(key))).sum();
        } else if (tag instanceof ListTag) {
            ListTag list = (ListTag) tag;
            return 37 + 4 * list.size() + list.stream().mapToInt(TagSize::of).sum();
        } else if (tag instanceof StringTag) {
            StringTag string = (StringTag) tag;
            return 36 + 2 * string.getAsString().length();
        } else if (tag instanceof ByteArrayTag) {
            ByteArrayTag bytes = (ByteArrayTag) tag;
            return 24 + bytes.size();
        } else if (tag instanceof IntArrayTag) {
            IntArrayTag ints = (IntArrayTag) tag;
            return 24 + 4 * ints.size();
        } else if (tag instanceof LongArrayTag) {
            LongArrayTag longs = (LongArrayTag) tag;
            return 24 + 8 * longs.size();
        } else if (tag instanceof LongTag || tag instanceof DoubleTag) {
            return 16;
        }
        return tag instanceof ByteTag ? 9 : tag instanceof ShortTag ? 10 : 12;
    }
}
