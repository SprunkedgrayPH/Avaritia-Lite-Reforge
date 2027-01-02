package reforge;

import net.minecraft.nbt.ByteArrayNBT;
import net.minecraft.nbt.ByteNBT;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.IntArrayNBT;
import net.minecraft.nbt.LongArrayNBT;
import net.minecraft.nbt.LongNBT;
import net.minecraft.nbt.DoubleNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.nbt.ShortNBT;
import net.minecraft.nbt.StringNBT;
import net.minecraft.nbt.INBT;

/** How much of the game's limit on item data a tag uses up. Later versions can tell you themselves. */
final class TagSize {
    private TagSize() {
    }

    static int of(INBT tag) {
        if (tag instanceof CompoundNBT) {
            CompoundNBT compound = (CompoundNBT) tag;
            return 48 + compound.getAllKeys().stream().mapToInt(key -> 64 + 2 * key.length() + of(compound.get(key))).sum();
        } else if (tag instanceof ListNBT) {
            ListNBT list = (ListNBT) tag;
            return 37 + 4 * list.size() + list.stream().mapToInt(TagSize::of).sum();
        } else if (tag instanceof StringNBT) {
            StringNBT string = (StringNBT) tag;
            return 36 + 2 * string.getAsString().length();
        } else if (tag instanceof ByteArrayNBT) {
            ByteArrayNBT bytes = (ByteArrayNBT) tag;
            return 24 + bytes.size();
        } else if (tag instanceof IntArrayNBT) {
            IntArrayNBT ints = (IntArrayNBT) tag;
            return 24 + 4 * ints.size();
        } else if (tag instanceof LongArrayNBT) {
            LongArrayNBT longs = (LongArrayNBT) tag;
            return 24 + 8 * longs.size();
        } else if (tag instanceof LongNBT || tag instanceof DoubleNBT) {
            return 16;
        }
        return tag instanceof ByteNBT ? 9 : tag instanceof ShortNBT ? 10 : 12;
    }
}
