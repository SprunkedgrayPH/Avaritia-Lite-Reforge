package reforge;

import java.util.function.Consumer;

import net.minecraft.world.item.Item;
import net.minecraftforge.client.IItemRenderProperties;
import reforge.client.CosmicRenderer;

/** A plain item drawn by {@link CosmicRenderer}. */
public class CosmicItem extends Item {
    public CosmicItem(Properties properties) {
        super(properties);
    }

    @Override
    public void initializeClient(Consumer<IItemRenderProperties> consumer) {
        consumer.accept(CosmicRenderer.EXTENSIONS);
    }
}
