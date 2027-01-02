package reforge.client;

import java.util.function.Predicate;

import com.mojang.serialization.MapCodec;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import reforge.AreaMode;
import reforge.MatterClusterItem;

/** What an item definition can ask about one of our items to choose between two pictures. */
enum ItemLook implements ConditionalItemModelProperty {
    AREA_MODE(AreaMode::isOn),
    FULL_CLUSTER(cluster -> MatterClusterItem.countItems(cluster) >= MatterClusterItem.FULL_LOOK);

    private final Predicate<ItemStack> test;
    private final MapCodec<ItemLook> codec = MapCodec.unit(this);

    ItemLook(Predicate<ItemStack> test) {
        this.test = test;
    }

    @Override
    public boolean get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity holder, int seed, ItemDisplayContext context) {
        return test.test(stack);
    }

    @Override
    public MapCodec<ItemLook> type() {
        return codec;
    }
}
