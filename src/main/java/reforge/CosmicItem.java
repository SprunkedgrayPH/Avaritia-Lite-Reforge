package reforge;

import java.util.function.Consumer;

import net.minecraft.world.item.Item;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import reforge.client.CosmicRenderer;

/** A plain item drawn by {@link CosmicRenderer}, with the starfield, the halo or both. */
public class CosmicItem extends Item {
    public CosmicItem(Properties properties) {
        super(properties);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(CosmicRenderer.EXTENSIONS);
    }
}
